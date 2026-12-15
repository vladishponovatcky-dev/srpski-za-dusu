package rs.dusa.srpski.ai

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ModelState {
    data object NotDownloaded : ModelState
    data class Downloading(val done: Long, val total: Long) : ModelState {
        val fraction: Float get() = if (total > 0) done.toFloat() / total else 0f
    }
    data object Downloaded : ModelState
    data object Loading : ModelState
    data class Ready(val backend: String) : ModelState
    data class Failed(val message: String) : ModelState
}

/**
 * Офлайн-модель Gemma 4 E4B (LiteRT-LM). Файл ~3,7 ГБ скачивается один раз
 * в папку приложения, дальше всё работает без интернета.
 */
class ModelManager(private val context: Context, private val useGpu: () -> Boolean) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("model", Context.MODE_PRIVATE)
    private val dm = context.getSystemService(DownloadManager::class.java)

    private val _state = MutableStateFlow<ModelState>(ModelState.NotDownloaded)
    val state: StateFlow<ModelState> = _state

    private var engine: Engine? = null
    private val engineLock = Mutex()
    private val useLock = Mutex()
    private var pollJob: Job? = null

    val file: File get() = File(context.getExternalFilesDir(null), MODEL_FILE)

    init {
        val id = prefs.getLong(KEY_ID, -1)
        when {
            id >= 0 -> poll(id)
            isComplete() -> _state.value = ModelState.Downloaded
        }
    }

    private fun isComplete() = file.exists() && file.length() >= MIN_BYTES

    fun startDownload() {
        if (isComplete()) { _state.value = ModelState.Downloaded; return }
        file.delete()
        val req = DownloadManager.Request(Uri.parse(MODEL_URL))
            .setTitle("Сербский для души: ИИ-модель")
            .setDescription("Gemma 4 E4B, ~3,7 ГБ")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(context, null, MODEL_FILE)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val id = dm.enqueue(req)
        prefs.edit().putLong(KEY_ID, id).apply()
        poll(id)
    }

    fun cancelDownload() {
        val id = prefs.getLong(KEY_ID, -1)
        if (id >= 0) dm.remove(id)
        prefs.edit().remove(KEY_ID).apply()
        pollJob?.cancel()
        file.delete()
        _state.value = ModelState.NotDownloaded
    }

    fun deleteModel() {
        scope.launch {
            engineLock.withLock { engine?.close(); engine = null }
            file.delete()
            _state.value = ModelState.NotDownloaded
        }
    }

    private fun poll(id: Long) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                val c = dm.query(DownloadManager.Query().setFilterById(id))
                if (c == null || !c.moveToFirst()) {
                    c?.close()
                    prefs.edit().remove(KEY_ID).apply()
                    _state.value = if (isComplete()) ModelState.Downloaded else ModelState.NotDownloaded
                    return@launch
                }
                val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                c.close()
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        prefs.edit().remove(KEY_ID).apply()
                        _state.value = if (isComplete()) ModelState.Downloaded
                        else ModelState.Failed("Файл скачался не полностью. Попробуй ещё раз.")
                        return@launch
                    }
                    DownloadManager.STATUS_FAILED -> {
                        prefs.edit().remove(KEY_ID).apply()
                        dm.remove(id)
                        _state.value = ModelState.Failed("Загрузка прервалась (код $reason). Проверь интернет и место на телефоне.")
                        return@launch
                    }
                    else -> _state.value = ModelState.Downloading(done, if (total > 0) total else APPROX_BYTES)
                }
                delay(1000)
            }
        }
    }

    /** Загружает модель в память (≈10–30 с при первом запуске). */
    suspend fun ensureLoaded(): Boolean = engineLock.withLock {
        if (engine != null) return@withLock true
        if (!isComplete()) return@withLock false
        _state.value = ModelState.Loading
        withContext(Dispatchers.Default) {
            val attempts = if (useGpu()) listOf("GPU", "CPU") else listOf("CPU")
            var lastError: Throwable? = null
            for (b in attempts) {
                try {
                    val cfg = EngineConfig(
                        modelPath = file.absolutePath,
                        backend = if (b == "GPU") Backend.GPU() else Backend.CPU(),
                        audioBackend = Backend.CPU(),
                        cacheDir = context.cacheDir.path,
                    )
                    val e = Engine(cfg)
                    e.initialize()
                    engine = e
                    _state.value = ModelState.Ready(b)
                    return@withContext true
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            _state.value = ModelState.Failed("Не удалось запустить модель: ${lastError?.message ?: "неизвестная ошибка"}")
            false
        }
    }

    fun isReady() = engine != null

    private fun conversation(system: String, temperature: Double): Conversation {
        val e = engine ?: error("Модель не загружена")
        return e.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(system),
                samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = temperature),
            )
        )
    }

    /** Один вопрос — один ответ (переводчик и т.п.). */
    suspend fun complete(system: String, user: String, temperature: Double = 0.3): String {
        if (!ensureLoaded()) error("Модель не готова")
        return useLock.withLock {
            withContext(Dispatchers.Default) {
                conversation(system, temperature).use { it.sendMessage(user).toString() }
            }
        }
    }

    /** Один вопрос — ответ по мере генерации (переводчик показывает результат сразу). */
    fun stream(system: String, user: String, temperature: Double = 0.2): Flow<String> = flow {
        if (!ensureLoaded()) error("Модель не готова")
        useLock.withLock {
            conversation(system, temperature).use { c ->
                val sb = StringBuilder()
                c.sendMessageAsync(user).collect { m ->
                    sb.append(m.toString())
                    emit(sb.toString())
                }
            }
        }
    }.flowOn(Dispatchers.Default)

    /** Загружаем модель заранее и «прогреваем» видеоускоритель коротким запросом. */
    fun warmUp() {
        if (!isComplete()) return
        scope.launch {
            if (ensureLoaded()) runCatching { complete("Reply with one word.", "Hi", 0.1) }
        }
    }

    val backendName: String get() = (state.value as? ModelState.Ready)?.backend ?: ""

    /** Живой диалог: держит историю внутри себя. */
    inner class Chat(private val system: String) {
        private var conv: Conversation? = null

        fun send(text: String): Flow<String> = flow {
            if (!ensureLoaded()) error("Модель не готова")
            useLock.withLock {
                val c = conv ?: conversation(system, 0.7).also { conv = it }
                val sb = StringBuilder()
                c.sendMessageAsync(text).collect { m ->
                    sb.append(m.toString())
                    emit(sb.toString())
                }
            }
        }.flowOn(Dispatchers.Default)

        fun close() { runCatching { conv?.close() }; conv = null }
    }

    /** Распознаёт сербскую речь из WAV. Цель фразы модели не показываем, чтобы она не «подгоняла». */
    suspend fun transcribe(wav: ByteArray, russian: Boolean = false): String {
        if (!ensureLoaded()) error("Модель не готова")
        return useLock.withLock {
            withContext(Dispatchers.Default) {
                conversation(Prompts.ASR_SYSTEM, 0.1).use { c ->
                    c.sendMessage(
                        Contents.of(
                            Content.AudioBytes(wav),
                            Content.Text(if (russian) Prompts.ASR_USER_RU else Prompts.ASR_USER),
                        )
                    ).toString().trim()
                }
            }
        }
    }

    companion object {
        const val MODEL_FILE = "gemma-4-E4B-it.litertlm"
        const val MODEL_URL = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm"
        const val APPROX_BYTES = 3_660_000_000L
        const val MIN_BYTES = 3_000_000_000L
        private const val KEY_ID = "download_id"
    }
}
