package rs.dusa.srpski.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import rs.dusa.srpski.data.Translit
import java.util.Locale

enum class TtsStatus { INIT, READY, NO_VOICE, ERROR }

/**
 * Озвучка сербских фраз системным синтезатором речи (на большинстве телефонов —
 * нейросетевые голоса Google, работают офлайн после скачивания языкового пакета).
 */
class Tts(private val context: Context) {
    private val _status = MutableStateFlow(TtsStatus.INIT)
    val status: StateFlow<TtsStatus> = _status

    private val _speaking = MutableStateFlow<String?>(null)
    val speaking: StateFlow<String?> = _speaking

    var engineName: String = ""
        private set

    private var tts: TextToSpeech? = null
    var normalRate = 0.95f
    var slowRate = 0.6f

    init {
        create(GOOGLE_ENGINE)
    }

    private fun create(engine: String?) {
        val listener = TextToSpeech.OnInitListener { code ->
            if (code != TextToSpeech.SUCCESS) {
                if (engine != null) { tts?.shutdown(); create(null) } else _status.value = TtsStatus.ERROR
                return@OnInitListener
            }
            configure()
        }
        tts = if (engine != null && isInstalled(engine)) TextToSpeech(context, listener, engine)
        else TextToSpeech(context, listener)
    }

    private fun isInstalled(pkg: String) = runCatching {
        context.packageManager.getPackageInfo(pkg, 0); true
    }.getOrDefault(false)

    private fun configure() {
        val t = tts ?: return
        engineName = t.defaultEngine ?: ""
        val candidates = listOf(Locale.forLanguageTag("sr-RS"), Locale.forLanguageTag("sr"), Locale.forLanguageTag("sr-Latn-RS"))
        var ok = false
        for (loc in candidates) {
            val r = t.isLanguageAvailable(loc)
            if (r >= TextToSpeech.LANG_AVAILABLE) {
                t.language = loc
                ok = true
                break
            }
        }
        if (!ok) {
            // Иногда язык есть только как отдельный голос.
            val voice = runCatching { t.voices }.getOrNull()?.firstOrNull {
                it.locale.language == "sr" && !it.isNetworkConnectionRequired
            } ?: runCatching { t.voices }.getOrNull()?.firstOrNull { it.locale.language == "sr" }
            if (voice != null) { t.voice = voice; ok = true }
        }
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { _speaking.value = utteranceId }
            override fun onDone(utteranceId: String?) { _speaking.value = null }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { _speaking.value = null }
        })
        _status.value = if (ok) TtsStatus.READY else TtsStatus.NO_VOICE
    }

    /** [sr] — латиница (можно с пометками ударения). Читаем по кириллице: так голос точнее. */
    fun speak(sr: String, slow: Boolean = false, id: String = sr) {
        val t = tts ?: return
        val text = Translit.toCyrillic(sr).replace("́", "")
        t.setSpeechRate(if (slow) slowRate else normalRate)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stop() { tts?.stop() }

    fun installVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun settingsIntent(): Intent =
        Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun retry() {
        tts?.shutdown()
        _status.value = TtsStatus.INIT
        create(GOOGLE_ENGINE)
    }

    companion object {
        const val GOOGLE_ENGINE = "com.google.android.tts"
    }
}
