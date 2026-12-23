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
    /** Файл есть, но скачан не до конца — можно докачать с того же места. */
    data class Incomplete(val have: Long, val expected: Long) : ModelState
    /** Копируем файл модели, выбранный на телефоне. */
    data class Importing(val done: Long, val total: Long) : ModelState
    /** Сверяем файл с официальным перед первым запуском. */
    data class Checking(val done: Long, val total: Long) : ModelState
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
            isComplete() && prefs.getBoolean(KEY_CHECK, false) -> {
                _state.value = ModelState.Checking(0, file.length())
                pollJob = scope.launch { check() }
            }
            isComplete() -> _state.value = ModelState.Downloaded
            file.exists() && file.length() > 0 -> _state.value = ModelState.Incomplete(file.length(), expectedBytes())
        }
    }

    /** Точный размер файла, если он известен (запоминаем после скачивания или узнаём у сервера). */
    private fun expectedBytes(): Long = prefs.getLong(KEY_SIZE, 0L)

    /**
     * Файл целый? Если точный размер известен — сравниваем байт в байт,
     * иначе хотя бы проверяем, что он не меньше 3 ГБ.
     */
    private fun isComplete(): Boolean {
        if (!file.exists()) return false
        val exp = expectedBytes()
        return if (exp > 0) file.length() == exp else file.length() >= MIN_BYTES
    }

    /** Кэш LiteRT держим в своей папке: системная очистка кэша его не испортит. */
    private val litertCache: File get() = File(context.filesDir, "litert_cache").apply { mkdirs() }

    private fun clearLitertCache() {
        runCatching { File(context.filesDir, "litert_cache").deleteRecursively() }
        // Старый кэш прошлых версий лежал в системном cacheDir.
        runCatching { context.cacheDir.listFiles()?.filter { it.name.contains("litertlm") || it.name.contains("xnnpack") || it.name.contains("gemma") }?.forEach { it.deleteRecursively() } }
    }

    /** Узнаём точный размер файла на сервере (нужен интернет). */
    private suspend fun fetchExpectedBytes(): Long = withContext(Dispatchers.IO) {
        runCatching {
            val c = (java.net.URL(MODEL_URL).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "HEAD"; instanceFollowRedirects = true; connectTimeout = 10000; readTimeout = 10000
            }
            val len = c.getHeaderField("x-linked-size")?.toLongOrNull() ?: c.contentLengthLong
            c.disconnect()
            if (len > MIN_BYTES) { prefs.edit().putLong(KEY_SIZE, len).apply(); len } else 0L
        }.getOrDefault(0L)
    }

    /** Отпечаток официального файла. Сервер называет его в первом ответе, ещё до перехода к хранилищу. */
    private suspend fun fetchOfficialSha(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val c = (java.net.URL(MODEL_URL).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "HEAD"; instanceFollowRedirects = false; connectTimeout = 10000; readTimeout = 10000
            }
            try { Integrity.fromHeader(c.getHeaderField("X-Linked-ETag")) } finally { c.disconnect() }
        }.getOrNull()
    }

    /** Скачанный файл сверяем с официальным. Подменённый или битый удаляем и не запускаем. */
    private suspend fun check() {
        val total = file.length()
        _state.value = ModelState.Checking(0, total)
        val verdict = runCatching {
            var shown = 0L
            val sha = file.inputStream().use { input ->
                Integrity.sha256(input) { done -> if (done - shown > 32_000_000) { shown = done; _state.value = ModelState.Checking(done, total) } }
            }
            Integrity.verdict(sha, if (sha.equals(Integrity.KNOWN, ignoreCase = true)) null else fetchOfficialSha())
        }.getOrDefault(Integrity.Verdict.UNKNOWN)
        if (verdict == Integrity.Verdict.CHANGED) {
            file.delete()
            prefs.edit().remove(KEY_CHECK).remove(KEY_SIZE).apply()
            _state.value = ModelState.Failed("Файл модели отличается от официального: он повредился или его подменили. Файл удалён, скачай модель ещё раз.")
            return
        }
        // Сервер не назвал отпечаток: файл пришёл с него же по защищённому соединению, сверим при следующем запуске.
        if (verdict == Integrity.Verdict.OK) prefs.edit().remove(KEY_CHECK).apply()
        _state.value = ModelState.Downloaded
    }

    fun startDownload() {
        if (isComplete()) {
            if (prefs.getBoolean(KEY_CHECK, false)) { pollJob?.cancel(); pollJob = scope.launch { check() } } else _state.value = ModelState.Downloaded
            return
        }
        // Есть недокачанный файл — продолжаем с того же места, а не качаем заново.
        if (file.exists() && file.length() > 0) { resumeDownload(); return }
        file.delete()
        val req = DownloadManager.Request(Uri.parse(MODEL_URL))
            .setTitle("Сербский для души: ИИ-модель")
            .setDescription("Gemma 4 E4B, ~3,7 ГБ")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(context, null, MODEL_FILE)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
        val id = dm.enqueue(req)
        prefs.edit().putLong(KEY_ID, id).putBoolean(KEY_CHECK, true).apply()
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
                    if (!isComplete()) _state.value = ModelState.NotDownloaded
                    else if (prefs.getBoolean(KEY_CHECK, false)) check()
                    else _state.value = ModelState.Downloaded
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
                        if (total > MIN_BYTES) prefs.edit().putLong(KEY_SIZE, total).apply()
                        if (isComplete()) check()
                        else _state.value = ModelState.Failed("Файл скачался не полностью. Попробуй ещё раз.")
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

    /** Докачка с места обрыва (HTTP Range). Приложение должно оставаться открытым. */
    fun resumeDownload() {
        pollJob?.cancel()
        prefs.edit().putBoolean(KEY_CHECK, true).apply()
        pollJob = scope.launch {
            var expected = expectedBytes().takeIf { it > 0 } ?: fetchExpectedBytes()
            try {
                var have = if (file.exists()) file.length() else 0L
                val conn = (java.net.URL(MODEL_URL).openConnection() as java.net.HttpURLConnection).apply {
                    instanceFollowRedirects = true; connectTimeout = 15000; readTimeout = 30000
                    if (have > 0) setRequestProperty("Range", "bytes=$have-")
                }
                val code = conn.responseCode
                if (code == 200) have = 0L // сервер не поддержал докачку — пишем с нуля
                else if (code != 206) error("сервер ответил $code")
                if (expected <= 0) expected = have + conn.contentLengthLong
                java.io.RandomAccessFile(file, "rw").use { raf ->
                    raf.setLength(have); raf.seek(have)
                    conn.inputStream.use { input ->
                        val buf = ByteArray(1 shl 16)
                        var lastUi = 0L
                        while (isActive) {
                            val n = input.read(buf)
                            if (n < 0) break
                            raf.write(buf, 0, n); have += n
                            if (have - lastUi > 8_000_000) { lastUi = have; _state.value = ModelState.Downloading(have, expected) }
                        }
                    }
                }
                conn.disconnect()
                if (expected > 0) prefs.edit().putLong(KEY_SIZE, expected).apply()
                if (isComplete()) check() else _state.value = ModelState.Incomplete(file.length(), expected)
            } catch (t: Throwable) {
                _state.value = ModelState.Incomplete(file.length(), expected)
            }
        }
    }

    /**
     * Берём уже скачанный файл модели с телефона (например, из «Загрузок»).
     * Откуда он взялся, неизвестно, поэтому принимаем только точную копию официального.
     */
    fun importFrom(uri: Uri) {
        pollJob?.cancel()
        pollJob = scope.launch {
            val tmp = File(file.parentFile, "$MODEL_FILE.import")
            try {
                engineLock.withLock { engine?.close(); engine = null }
                val total = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                val digest = java.security.MessageDigest.getInstance("SHA-256")
                var done = 0L
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(1 shl 16)
                        var lastUi = 0L
                        while (true) {
                            val n = input.read(buf); if (n < 0) break
                            out.write(buf, 0, n); digest.update(buf, 0, n); done += n
                            if (done > MAX_BYTES) error("это не файл модели (слишком большой)")
                            if (done - lastUi > 16_000_000) { lastUi = done; _state.value = ModelState.Importing(done, total) }
                        }
                    }
                }
                if (done < MIN_BYTES) error("это не файл модели (слишком маленький)")
                val sha = Integrity.hex(digest)
                when (Integrity.verdict(sha, if (sha.equals(Integrity.KNOWN, ignoreCase = true)) null else fetchOfficialSha())) {
                    Integrity.Verdict.CHANGED -> error("он отличается от официального gemma-4-E4B-it.litertlm. Скачай модель кнопкой в приложении")
                    Integrity.Verdict.UNKNOWN -> error("эту версию файла нужно сверить с официальной. Включи интернет и выбери файл ещё раз")
                    Integrity.Verdict.OK -> Unit
                }
                file.delete(); tmp.renameTo(file)
                prefs.edit().putLong(KEY_SIZE, done).remove(KEY_CHECK).apply()
                clearLitertCache()
                _state.value = ModelState.Downloaded
            } catch (t: Throwable) {
                tmp.delete()
                _state.value = ModelState.Failed("Не удалось взять файл: ${t.message ?: "ошибка"}")
            }
        }
    }

    /** Загружает модель в память (≈10–30 с при первом запуске). */
    suspend fun ensureLoaded(): Boolean = engineLock.withLock {
        if (engine != null) return@withLock true
        // Пока файл не сверен с официальным, в память его не берём.
        if (_state.value is ModelState.Checking) return@withLock false
        if (!isComplete()) {
            if (file.exists() && file.length() > 0) _state.value = ModelState.Incomplete(file.length(), expectedBytes())
            return@withLock false
        }
        _state.value = ModelState.Loading
        withContext(Dispatchers.Default) {
            // Порядок попыток: как обычно → с очищенным кэшем → на процессоре.
            val gpu = useGpu()
            val attempts = buildList {
                add((if (gpu) "GPU" else "CPU") to false)
                add((if (gpu) "GPU" else "CPU") to true)
                if (gpu) add("CPU" to true)
            }
            var lastError: Throwable? = null
            for ((b, clean) in attempts) {
                try {
                    if (clean) clearLitertCache()
                    val cfg = EngineConfig(
                        modelPath = file.absolutePath,
                        backend = if (b == "GPU") Backend.GPU() else Backend.CPU(),
                        audioBackend = Backend.CPU(),
                        cacheDir = litertCache.path,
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
            // Может, файл обрезан? Сверяем размер с сервером (если есть интернет).
            val exp = expectedBytes().takeIf { it > 0 } ?: fetchExpectedBytes()
            _state.value = if (exp > 0 && file.length() < exp) ModelState.Incomplete(file.length(), exp)
            else ModelState.Failed("Не удалось запустить модель. Кэш очищен, процессор тоже не помог.\n" + (lastError?.message ?: "").take(300))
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
                conversation(system, temperature).use { it.sendMessage(Prompts.clean(user)).toString() }
            }
        }
    }

    /** Один вопрос — ответ по мере генерации (переводчик показывает результат сразу). */
    fun stream(system: String, user: String, temperature: Double = 0.2): Flow<String> = flow {
        if (!ensureLoaded()) error("Модель не готова")
        useLock.withLock {
            conversation(system, temperature).use { c ->
                val sb = StringBuilder()
                c.sendMessageAsync(Prompts.clean(user)).collect { m ->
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
                c.sendMessageAsync(Prompts.clean(text)).collect { m ->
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
        private const val MAX_BYTES = 6_000_000_000L
        private const val KEY_ID = "download_id"
        private const val KEY_SIZE = "model_bytes"
        private const val KEY_CHECK = "model_unchecked"
    }
}
