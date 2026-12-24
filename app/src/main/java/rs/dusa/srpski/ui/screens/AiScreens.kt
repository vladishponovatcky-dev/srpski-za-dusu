package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import rs.dusa.srpski.SrpskiApp
import rs.dusa.srpski.ai.ModelState
import rs.dusa.srpski.ai.Prompts
import rs.dusa.srpski.app
import rs.dusa.srpski.data.Scenario
import rs.dusa.srpski.data.Translit
import rs.dusa.srpski.ui.components.Chip
import rs.dusa.srpski.ui.components.MicButton
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.PrimaryButton
import rs.dusa.srpski.ui.components.RoundIconButton
import rs.dusa.srpski.ui.components.ScreenHeader
import rs.dusa.srpski.ui.components.SecondaryButton
import rs.dusa.srpski.ui.components.SectionLabel
import rs.dusa.srpski.ui.components.SpeakPanel
import rs.dusa.srpski.ui.components.TrackStudyTime
import rs.dusa.srpski.ui.components.UnitIcon
import rs.dusa.srpski.ui.components.rememberSpeechInput
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.CyrFont

/** Плашка «модель не готова» с кнопкой. */
@Composable
fun ModelGate(openSettings: () -> Unit, content: @Composable () -> Unit) {
    val a = app()
    val state by a.model.state.collectAsState()
    val scope = rememberCoroutineScope()
    when (state) {
        is ModelState.Ready -> content()
        ModelState.Downloaded -> {
            LaunchedEffect(Unit) { a.model.ensureLoaded() }
            Loading("Загружаю ИИ-модель в память… Первый раз это 10–30 секунд.")
        }
        ModelState.Loading -> Loading("Загружаю ИИ-модель в память… Первый раз это 10–30 секунд.")
        else -> Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Panel(Modifier.fillMaxWidth()) {
                Text("Нужна ИИ-модель", style = MaterialTheme.typography.titleLarge)
                Text(
                    when (val s = state) {
                        is ModelState.Downloading -> "Модель скачивается: ${(s.fraction * 100).toInt()}%. Когда загрузка закончится, здесь можно будет разговаривать."
                        is ModelState.Failed -> s.message
                        is ModelState.Incomplete -> "Файл модели скачан не до конца. В настройках можно докачать недостающее — заново качать не нужно."
                        is ModelState.Importing -> "Копирую файл модели…"
                        is ModelState.Checking -> "Сверяю файл модели с официальным. Это несколько секунд."
                        else -> "Собеседник и переводчик работают на модели Gemma 4 прямо в телефоне. Её нужно один раз скачать (около 3,5 ГБ)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (state is ModelState.Failed && a.model.file.exists() && a.model.file.length() > 3_000_000_000L) {
                    PrimaryButton("Попробовать снова", { scope.launch { a.model.ensureLoaded() } }, Modifier.fillMaxWidth())
                }
                PrimaryButton("Открыть настройки модели", openSettings, Modifier.fillMaxWidth(), color = C.Moss)
            }
        }
    }
}

@Composable
private fun Loading(text: String) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CircularProgressIndicator(color = C.Sage)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

// ------------------------- Список ситуаций -------------------------

@Composable
fun ScenarioListScreen(openScenario: (String) -> Unit) {
    val a = app()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Разговор")
        Text("Выбери ситуацию. Собеседник отвечает по-сербски, поправляет ошибки и подсказывает, что сказать.", style = MaterialTheme.typography.bodyMedium)
        a.content.scenarios.scenarios.forEach { s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Surface).clickable { openScenario(s.id) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(C.Surface2), contentAlignment = Alignment.Center) { UnitIcon(s.icon, 40) }
                Column(Modifier.weight(1f)) {
                    Text(s.title, style = MaterialTheme.typography.titleMedium)
                    Text(s.subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.TerraLight)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ------------------------- Диалог -------------------------

private data class Msg(
    val user: Boolean,
    val sr: String,
    val ru: String = "",
    val fix: String = "",
    val why: String = "",
    val pending: Boolean = false,
)

@Composable
fun ChatScreen(scenarioId: String, onBack: () -> Unit, openSettings: () -> Unit) {
    val a = app()
    val scenario = remember(scenarioId) { a.content.scenario(scenarioId) }
    if (scenario == null) { LaunchedEffect(Unit) { onBack() }; return }
    TrackStudyTime()
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().background(C.Surface).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack, color = C.Surface2)
            UnitIcon(scenario.icon, 40)
            Column(Modifier.weight(1f)) {
                Text(scenario.roleRu, style = MaterialTheme.typography.titleMedium)
                Text(scenario.goalRu, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
            }
        }
        ModelGate(openSettings) { ChatBody(scenario, a) }
    }
}

@Composable
private fun ChatBody(scenario: Scenario, a: SrpskiApp) {
    val scope = rememberCoroutineScope()
    val chat = remember(scenario.id) { a.model.Chat(Prompts.chatSystem(scenario.role, Translit.plain(scenario.opening))) }
    DisposableEffect(scenario.id) { onDispose { chat.close() } }
    val messages = remember(scenario.id) { mutableStateListOf(Msg(false, Translit.plain(scenario.opening), scenario.openingRu)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showCyr by remember { mutableStateOf(true) }
    var showRu by remember { mutableStateOf(true) }
    var showHints by remember { mutableStateOf(false) }
    var autoSpeak by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val (listener, trigger) = rememberSpeechInput { text -> input = text }

    LaunchedEffect(Unit) { if (autoSpeak) a.tts.speak(scenario.opening) }
    LaunchedEffect(messages.size, messages.lastOrNull()?.sr) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        input = ""
        busy = true
        messages += Msg(true, text)
        messages += Msg(false, "", pending = true)
        scope.launch {
            var final = ""
            chat.send(text)
                .catch { e -> final = "SR: -\nRU: Ошибка модели: ${e.message}" }
                .collect { partial ->
                    final = partial
                    val f = Prompts.parse(partial, listOf("SR", "RU", "FIX", "WHY"))
                    messages[messages.size - 1] = Msg(false, f["SR"] ?: "", pending = true)
                }
            val f = Prompts.parse(final, listOf("SR", "RU", "FIX", "WHY"))
            val sr = (f["SR"] ?: "").ifBlank { final.lines().firstOrNull { it.isNotBlank() } ?: "" }
            messages[messages.size - 1] = Msg(false, sr, f["RU"] ?: "")
            // Исправление прикрепляем к сообщению человека.
            val fix = f["FIX"] ?: ""
            if (fix.isNotBlank() && Translit.fold(fix.trim('.', '!', '?', ' ')) != Translit.fold(text.trim('.', '!', '?', ' '))) {
                messages[messages.size - 2] = messages[messages.size - 2].copy(fix = fix, why = f["WHY"] ?: "")
            }
            if (autoSpeak && sr.isNotBlank()) a.tts.speak(sr)
            busy = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), state = listState, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(6.dp)) }
            items(messages) { m -> Bubble(m, showCyr, showRu, a) }
            item { Spacer(Modifier.height(6.dp)) }
        }
        if (showHints && scenario.hints.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                scenario.hints.forEach { h ->
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(C.TerraSoft).border(1.5.dp, C.Terra, RoundedCornerShape(14.dp))
                            .clickable { input = h.latin }.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 240.dp)
                    ) {
                        Text(h.latin, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
                        Text(h.ru, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(C.Surface).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (showCyr) "Кириллица: вкл" else "Кириллица: выкл", showCyr) { showCyr = !showCyr }
                Chip(if (showRu) "Перевод: вкл" else "Перевод: выкл", showRu) { showRu = !showRu }
                Chip("Подсказки", showHints) { showHints = !showHints }
                Chip(if (autoSpeak) "Озвучка: вкл" else "Озвучка: выкл", autoSpeak) { autoSpeak = !autoSpeak }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it.take(Prompts.MAX_INPUT) },
                    placeholder = { Text("Ответь по-сербски…") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Sage, unfocusedBorderColor = C.Line, cursorColor = C.Sage, focusedLabelColor = C.Ink, unfocusedLabelColor = C.Muted, focusedPlaceholderColor = C.Muted, unfocusedPlaceholderColor = C.Muted, focusedTextColor = C.Ink, unfocusedTextColor = C.Ink),
                )
                if (input.isNotBlank()) {
                    IconButton(onClick = { send() }, enabled = !busy, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(C.Moss)) {
                        if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                        else Icon(Icons.AutoMirrored.Filled.Send, "Отправить", tint = Color.White)
                    }
                } else {
                    MicButton(listener.recording, listener.busy || busy, trigger, size = 56)
                }
            }
            listener.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = C.TerraText, fontSize = 12.sp)) }
        }
    }
}

@Composable
private fun Bubble(m: Msg, showCyr: Boolean, showRu: Boolean, a: SrpskiApp) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.user) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 310.dp)
                .clip(RoundedCornerShape(topStart = if (m.user) 20.dp else 6.dp, topEnd = if (m.user) 6.dp else 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(if (m.user) C.Moss else C.Surface)
                .clickable(enabled = m.sr.isNotBlank()) { a.tts.speak(m.sr) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (m.pending && m.sr.isBlank()) {
                Text("печатает…", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(m.sr, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, color = if (m.user) Color.White else C.Ink))
                if (showCyr && m.sr.isNotBlank()) Text(a.content.stress.cyrillic(m.sr), fontFamily = CyrFont, fontSize = 15.sp, color = if (m.user) Color(0xFFE3E8DB) else C.SageLight)
                if (showRu && m.ru.isNotBlank()) Text(m.ru, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
            }
            if (m.fix.isNotBlank()) {
                Column(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(C.TerraSoft).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Лучше сказать так:", style = MaterialTheme.typography.labelMedium.copy(color = C.TerraText))
                    Text(m.fix, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = C.Ink))
                    if (m.why.isNotBlank()) Text(m.why, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = C.Ink))
                }
            }
        }
    }
}

// ------------------------- Переводчик -------------------------

/**
 * Результат перевода. [sr] — сербский с пометками ударения ('), [lit] — дословно по-русски,
 * [ru] — обычный русский перевод (для направления SR → RU).
 */
private data class TrResult(
    val sr: String,
    val lit: String,
    val ru: String,
    val fromRu: Boolean,
    val fromCourse: Boolean = false,
    val allStressChecked: Boolean = true,
    val seconds: Double = 0.0,
    val done: Boolean = true,
)

@Composable
fun TranslatorScreen(openSettings: () -> Unit) {
    val a = app()
    val scope = rememberCoroutineScope()
    var fromRu by remember { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TrResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var practise by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }
    val cache = remember { HashMap<String, TrResult>() }
    val modelState by a.model.state.collectAsState()
    val (listener, trigger) = rememberSpeechInput(russian = fromRu) { text -> input = text }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    fun addHistory(text: String) {
        history.remove(text); history.add(0, text); if (history.size > 6) history.removeAt(history.size - 1)
    }

    fun build(raw: String, ru: Boolean, seconds: Double, done: Boolean, original: String): TrResult {
        val keys = if (ru) listOf("SR", "LIT") else listOf("SR", "LIT", "RU")
        val f = Prompts.parse(raw, keys)
        val srRaw = f["SR"] ?: if (ru) "" else Translit.cyrToLat(original)
        val (marked, checked) = a.content.stress.merge(srRaw)
        // Метки ударения нужны только в сербской строке, модель иногда ставит их и в русскую.
        fun russian(key: String) = f[key].orEmpty().replace(Regex("(?<=\\p{L})['’\u0301]"), "")
        return TrResult(marked, russian("LIT"), russian("RU"), ru, false, checked, seconds, done)
    }

    fun translate() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        focus.clearFocus(force = true)
        error = null; practise = false
        val cacheKey = (if (fromRu) "ru:" else "sr:") + text.lowercase()
        cache[cacheKey]?.let { result = it; addHistory(text); return }
        // 1. Фраза есть в курсе — отвечаем мгновенно, ударение проверено.
        val known = if (fromRu) a.content.findByRu(text) else a.content.findBySr(text)
        if (known != null) {
            val r = TrResult(known.sr, known.lit.ifBlank { known.ru }, known.ru, fromRu, fromCourse = true)
            result = r; cache[cacheKey] = r; addHistory(text)
            return
        }
        // 2. Иначе — модель, ответ показываем по мере генерации.
        busy = true
        val ru = fromRu
        scope.launch {
            val t0 = System.nanoTime()
            var last = ""
            try {
                a.model.stream(if (ru) Prompts.TRANSLATE_RU_SR else Prompts.TRANSLATE_SR_RU, text).collect { partial ->
                    last = partial
                    result = build(partial, ru, 0.0, false, text)
                }
                val r = build(last, ru, (System.nanoTime() - t0) / 1e9, true, text)
                result = r
                if (r.sr.isNotBlank()) cache[cacheKey] = r
                addHistory(text)
            } catch (t: Throwable) {
                error = "Не получилось перевести: ${t.message ?: "ошибка"}"
            } finally { busy = false }
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Перевод") {
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(C.Tint).clickable { fromRu = !fromRu; result = null }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(if (fromRu) "RU" else "SR", style = MaterialTheme.typography.labelLarge.copy(color = C.SageText))
                Icon(Icons.Filled.SwapHoriz, "Поменять направление", tint = C.SageText, modifier = Modifier.size(18.dp))
                Text(if (fromRu) "SR" else "RU", style = MaterialTheme.typography.labelLarge.copy(color = C.SageText))
            }
        }
        if (modelState !is ModelState.Ready && modelState !is ModelState.Downloaded && modelState !is ModelState.Loading) {
            ModelGate(openSettings) {}
            return@Column
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = input, onValueChange = { input = it.take(Prompts.MAX_INPUT) },
                placeholder = { Text(if (fromRu) "Напиши или скажи по-русски…" else "Napiši ili reci na srpskom…") },
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                shape = RoundedCornerShape(20.dp), minLines = 2, maxLines = 6,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Sage, unfocusedBorderColor = C.Line, cursorColor = C.Sage, focusedLabelColor = C.Ink, unfocusedLabelColor = C.Muted, focusedPlaceholderColor = C.Muted, unfocusedPlaceholderColor = C.Muted, focusedTextColor = C.Ink, unfocusedTextColor = C.Ink),
            )
            MicButton(listener.recording, listener.busy, trigger, size = 52)
        }
        listener.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = C.TerraText)) }
        PrimaryButton(if (busy) "Перевожу…" else "Перевести", { translate() }, Modifier.fillMaxWidth(), enabled = input.isNotBlank() && !busy)
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(color = C.TerraText)) }

        result?.let { r ->
            Panel(Modifier.fillMaxWidth()) {
                SectionLabel("1 · По-сербски, с ударением")
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        Translit.latinAccented(r.sr).ifBlank { "…" },
                        fontFamily = CyrFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp, color = C.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (r.done && r.sr.isNotBlank()) RoundIconButton(Icons.AutoMirrored.Filled.VolumeUp, "Прослушать", { a.tts.speak(r.sr) }, color = C.Moss, tint = Color.White)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
                SectionLabel("2 · Кириллица с ударением")
                Text(Translit.toCyrillic(r.sr).ifBlank { "…" }, fontFamily = CyrFont, fontSize = 20.sp, lineHeight = 28.sp, color = C.SageLight)
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
                SectionLabel("3 · Дословно по-русски")
                Text(r.lit.ifBlank { "…" }, style = MaterialTheme.typography.bodyLarge.copy(color = C.Muted))
                if (!r.fromRu && r.ru.isNotBlank()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
                    SectionLabel("Перевод")
                    Text(r.ru, style = MaterialTheme.typography.titleMedium)
                }
                if (r.done) {
                    Text(
                        when {
                            r.fromCourse -> "Фраза из курса — ударения проверены."
                            r.allStressChecked -> "Перевёл ИИ за ${"%.1f".format(r.seconds)} с. Ударения сверены со словарём курса."
                            else -> "Перевёл ИИ за ${"%.1f".format(r.seconds)} с. Ударения в новых словах ставит ИИ — они могут быть неточными."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    )
                }
            }
            if (r.done && r.sr.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Сказать самому", { practise = !practise }, Modifier.weight(1f), color = C.Moss)
                    SecondaryButton("Медленно", { a.tts.speak(r.sr, slow = true) }, Modifier.weight(1f))
                }
                if (practise) SpeakPanel(r.sr)
            }
        }
        if (history.isNotEmpty()) {
            Text("Недавние: " + history.joinToString(" · ") { "«$it»" }, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clickable { input = history.first() })
        }
        Spacer(Modifier.height(8.dp))
    }
}
