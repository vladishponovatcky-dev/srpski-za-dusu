package rs.dusa.srpski.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import rs.dusa.srpski.ai.ModelState
import rs.dusa.srpski.app
import rs.dusa.srpski.data.CheckResult
import rs.dusa.srpski.data.Checker
import rs.dusa.srpski.data.Translit
import rs.dusa.srpski.data.WordMark
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.CyrFont

/** Большая кнопка микрофона с «дыханием» по громкости. */
@Composable
fun MicButton(recording: Boolean, busy: Boolean, onClick: () -> Unit, size: Int = 88) {
    val level by app().recorder.level.collectAsState()
    val scale by animateFloatAsState(if (recording) 1f + level * 0.25f else 1f, label = "mic")
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier.size((size + 20).dp).scale(scale).clip(CircleShape)
                .background(if (recording) C.TerraSoft else Color.Transparent)
        )
        IconButton(
            onClick = onClick,
            enabled = !busy,
            modifier = Modifier.size(size.dp).clip(CircleShape).background(if (recording) C.TerraLight else C.Terra),
        ) {
            if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            else Icon(if (recording) Icons.Filled.Stop else Icons.Filled.Mic, if (recording) "Остановить запись" else "Сказать вслух", tint = Color.White, modifier = Modifier.size((size / 2.4).dp))
        }
    }
}

/** Состояние записи и распознавания — переиспользуется в уроке, переводчике и собеседнике. */
class Listener {
    var recording by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

/**
 * Запуск распознавания: моделью Gemma (если скачана и выбрана), иначе распознавателем телефона.
 * Возвращает распознанный текст латиницей.
 */
@Composable
fun rememberSpeechInput(russian: Boolean = false, onText: (String) -> Unit): Pair<Listener, () -> Unit> {
    val a = app()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listener = remember { Listener() }
    val modelState by a.model.state.collectAsState()
    val settings by a.progress.state.collectAsState()

    fun start() {
        val useAi = settings.settings.asr == "ai" && (modelState is ModelState.Downloaded || modelState is ModelState.Ready)
        if (listener.recording) { a.recorder.stop(); return }
        listener.error = null
        scope.launch {
            try {
                val text: String? = if (useAi) {
                    listener.recording = true
                    val wav = a.recorder.record()
                    listener.recording = false
                    if (wav == null) null else {
                        listener.busy = true
                        a.model.transcribe(wav, russian)
                    }
                } else {
                    listener.recording = true
                    val t = a.stt.listen(if (russian) "ru-RU" else "sr-RS")
                    listener.recording = false
                    t
                }
                if (text.isNullOrBlank() || text == "-") listener.error = "Не расслышал. Попробуй ещё раз, чуть громче и ближе к телефону."
                else onText(if (russian) text else Translit.cyrToLat(text))
            } catch (t: Throwable) {
                listener.error = "Распознавание не сработало: ${t.message ?: "ошибка"}"
            } finally {
                listener.recording = false
                listener.busy = false
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else listener.error = "Нужен доступ к микрофону — разреши его, чтобы тренировать произношение."
    }
    val trigger = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
        else launcher.launch(Manifest.permission.RECORD_AUDIO)
    }
    return listener to trigger
}

/** Проверка произношения одной фразы. [onChecked] получает результат. */
@Composable
fun SpeakPanel(target: String, onChecked: (CheckResult) -> Unit = {}) {
    var result by remember(target) { mutableStateOf<CheckResult?>(null) }
    var heard by remember(target) { mutableStateOf("") }
    val (listener, trigger) = rememberSpeechInput { text ->
        heard = text
        val r = Checker.check(target, text, strictness = 2)
        result = r
        onChecked(r)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        result?.let { PronunciationResult(it, heard, target) }
        MicButton(listener.recording, listener.busy, trigger)
        Text(
            when {
                listener.recording -> "Говори… нажми ещё раз, когда закончишь"
                listener.busy -> "Слушаю, что получилось…"
                result != null -> "Нажми и скажи ещё раз"
                else -> "Нажми и скажи фразу вслух"
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        listener.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = C.TerraText)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PronunciationResult(r: CheckResult, heard: String, target: String) {
    val good = r.words.count { it.mark == WordMark.OK || it.mark == WordMark.DIACRITIC || it.mark == WordMark.TYPO }
    Panel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    r.score >= 90 -> "Отлично! Звучит чисто"
                    r.score >= 60 -> "Хорошо! $good из ${r.words.size} слов — чисто"
                    else -> "Почти. Давай ещё раз — у тебя получится"
                },
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
            )
            Text(
                "${r.score}%",
                style = MaterialTheme.typography.labelLarge.copy(color = C.SageText),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(C.Tint).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            r.words.forEach { w ->
                val ok = w.mark != WordMark.WRONG && w.mark != WordMark.MISSING
                Text(
                    w.expected,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ok) C.SageLight else C.TerraLight,
                    textDecoration = if (ok) null else TextDecoration.Underline,
                )
            }
        }
        Text("Я услышал: «$heard»", style = MaterialTheme.typography.bodyMedium)
        val wrong = r.words.filter { it.mark == WordMark.WRONG || it.mark == WordMark.MISSING }
        if (wrong.isNotEmpty()) {
            val stressed = wrong.joinToString(", ") { w ->
                val marked = target.split(Regex("[^\\p{L}']+")).firstOrNull { Translit.plain(it).equals(w.expected, ignoreCase = true) } ?: w.expected
                Translit.toCyrillic(marked.lowercase())
            }
            Text(
                "Послушай образец и обрати внимание: $stressed",
                fontFamily = CyrFont, fontSize = 15.sp, color = C.TerraText,
            )
        }
    }
}
