package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import rs.dusa.srpski.ai.ModelState
import rs.dusa.srpski.app
import rs.dusa.srpski.audio.TtsStatus
import rs.dusa.srpski.data.Article
import rs.dusa.srpski.data.CourseLogic
import rs.dusa.srpski.data.Motivation
import rs.dusa.srpski.data.Translit
import rs.dusa.srpski.ui.components.Chip
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.PrimaryButton
import rs.dusa.srpski.ui.components.ScreenHeader
import rs.dusa.srpski.ui.components.SecondaryButton
import rs.dusa.srpski.ui.components.SectionLabel
import rs.dusa.srpski.ui.components.Track
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.CyrFont
import java.time.LocalDate

// ------------------------- Прогресс -------------------------

@Composable
fun ProgressScreen(onBack: () -> Unit, openWeak: () -> Unit) {
    val a = app()
    val data by a.progress.state.collectAsState()
    val logic = CourseLogic(a.content.course, data)
    val learned = a.progress.learnedCount()
    val inWork = a.progress.inProgressCount()
    val words = remember(data.cards.size) { logic.knownWords(a.content) }
    val weak = data.stats.filter { it.value.total >= 3 }.entries.sortedBy { it.value.percent }.take(4)
    val today = LocalDate.now()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Твой прогресс", onBack)
        Panel(Modifier.fillMaxWidth(), color = C.Moss) {
            Text(
                if (data.completedLessons.isEmpty()) "Здесь будет видно, как ты растёшь. Начни первый урок — я рядом."
                else "Я тобой горжусь: пройдено уроков — ${data.completedLessons.size}. Каждый из них — разговор, который ты теперь можешь поддержать.",
                style = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("$learned", "фраз выучено", "закреплены повторениями", C.TerraLight, Modifier.weight(1f))
            StatTile("$words", "слов знакомо", "из фраз курса", C.SageLight, Modifier.weight(1f))
        }
        StatTile("$inWork", "фраз в процессе", "вернутся в повторении в нужный день", C.Ink, Modifier.fillMaxWidth())
        Panel(Modifier.fillMaxWidth()) {
            Text("Цель дня на этой неделе", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEachIndexed { i, d ->
                    val day = monday.plusDays(i.toLong())
                    val met = a.progress.goalMetOn(day)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(
                                when {
                                    met -> C.Sage
                                    day == today -> C.TerraSoft
                                    else -> C.Line
                                }
                            )
                        )
                        Text(d, style = MaterialTheme.typography.labelSmall.copy(color = if (day == today) C.TerraLight else C.Muted))
                    }
                }
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Над чем поработать", style = MaterialTheme.typography.titleMedium)
            if (weak.isEmpty()) Text("Пока мало данных — пройди пару уроков, и я покажу слабые места.", style = MaterialTheme.typography.bodyMedium)
            weak.forEach { (tag, st) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row { Text(skillNames[tag] ?: tag, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), modifier = Modifier.weight(1f)); Text("${st.percent}%", style = MaterialTheme.typography.bodyMedium) }
                    Track(st.percent / 100f, Modifier.fillMaxWidth(), color = C.Terra)
                }
            }
        }
        PrimaryButton("Потренировать слабые места", openWeak, Modifier.fillMaxWidth(), enabled = data.cards.isNotEmpty())
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatTile(value: String, title: String, sub: String, color: Color, modifier: Modifier) {
    Panel(modifier) {
        Text(value, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, color = color))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
        Text(sub, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
    }
}

// ------------------------- Справочник -------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceScreen(openArticle: (String) -> Unit) {
    val a = app()
    val sections = a.content.reference.articles.groupBy { it.section }
    var current by remember { mutableStateOf(sections.keys.firstOrNull() ?: "") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Справочник")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sections.keys.forEach { s -> Chip(s, s == current) { current = s } }
        }
        sections[current].orEmpty().forEach { art ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Surface).clickable { openArticle(art.id) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(art.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun ArticleScreen(id: String, onBack: () -> Unit) {
    val a = app()
    val art: Article? = remember(id) { a.content.article(id) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(art?.title ?: "Справочник", onBack)
        art?.blocks?.forEach { b ->
            when (b.t) {
                "h" -> Text(b.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                "p" -> RichText(b.text)
                "ex" -> Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface).clickable { a.tts.speak(b.text) }.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(Translit.plain(b.text), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = C.Ink)
                    Text(Translit.toCyrillic(b.text), fontFamily = CyrFont, fontSize = 16.sp, color = C.SageLight)
                    if (b.ru.isNotBlank()) Text(b.ru, style = MaterialTheme.typography.bodyMedium)
                }
                "table" -> RefTable(b.rows)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RefTable(rows: List<List<String>>) {
    if (rows.isEmpty()) return
    val cols = rows.maxOf { it.size }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface).horizontalScroll(rememberScrollState()).padding(6.dp)
    ) {
        rows.forEachIndexed { ri, r ->
            Row(Modifier.padding(vertical = 2.dp)) {
                for (ci in 0 until cols) {
                    val cell = r.getOrElse(ci) { "" }
                    Text(
                        if (ri == 0) cell else Translit.plain(cell),
                        modifier = Modifier.width(if (ci == 0) 120.dp else 110.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                        style = if (ri == 0) MaterialTheme.typography.labelMedium
                        else if (ci == 0) MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
                        else MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
            if (ri < rows.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
        }
    }
}

// ------------------------- Настройки и модель -------------------------

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val a = app()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val data by a.progress.state.collectAsState()
    val s = data.settings
    val model by a.model.state.collectAsState()
    val tts by a.tts.status.collectAsState()
    val pickModel = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) a.model.importFrom(uri) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Настройки", onBack)

        SectionLabel("ИИ-модель (собеседник, переводчик, произношение)")
        Panel(Modifier.fillMaxWidth()) {
            Text("Gemma 4 E4B · офлайн", style = MaterialTheme.typography.titleMedium)
            when (val m = model) {
                ModelState.NotDownloaded -> {
                    Text("Модель весит около 3,5 ГБ. Скачай её один раз по Wi‑Fi — после этого собеседник, переводчик и проверка произношения работают без интернета.", style = MaterialTheme.typography.bodyMedium)
                    PrimaryButton("Скачать модель", { a.model.startDownload() }, Modifier.fillMaxWidth())
                }
                is ModelState.Downloading -> {
                    Text("Скачивается: ${(m.done / 1_000_000)} из ${(m.total / 1_000_000)} МБ", style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { m.fraction }, modifier = Modifier.fillMaxWidth(), color = C.Sage, trackColor = C.Line)
                    Text("Можно закрыть приложение — загрузка продолжится.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                    SecondaryButton("Отменить", { a.model.cancelDownload() }, Modifier.fillMaxWidth())
                }
                ModelState.Downloaded -> {
                    Text("Скачана. Загрузится в память при первом разговоре (10–30 секунд).", style = MaterialTheme.typography.bodyMedium)
                    PrimaryButton("Загрузить сейчас", { scope.launch { a.model.ensureLoaded() } }, Modifier.fillMaxWidth(), color = C.Moss)
                }
                ModelState.Loading -> Text("Загружаю в память… Если что-то не так с кэшем, я сам его очищу и попробую ещё раз.", style = MaterialTheme.typography.bodyMedium)
                is ModelState.Incomplete -> {
                    val gb = { b: Long -> "%.2f".format(b / 1e9) }
                    Text(
                        if (m.expected > 0) "Файл модели скачан не до конца: ${gb(m.have)} из ${gb(m.expected)} ГБ. Докачаю только недостающее — заново качать не нужно."
                        else "Файл модели скачан не до конца (${gb(m.have)} ГБ). Докачаю только недостающее.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    PrimaryButton("Докачать", { a.model.resumeDownload() }, Modifier.fillMaxWidth())
                    Text("Пока идёт докачка, держи приложение открытым.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                }
                is ModelState.Importing -> {
                    Text("Копирую файл модели: ${m.done / 1_000_000} МБ" + (if (m.total > 0) " из ${m.total / 1_000_000} МБ" else ""), style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { if (m.total > 0) m.done.toFloat() / m.total else 0f }, modifier = Modifier.fillMaxWidth(), color = C.Sage, trackColor = C.Line)
                }
                is ModelState.Checking -> {
                    Text("Сверяю файл с официальным: ${if (m.total > 0) m.done * 100 / m.total else 0}%", style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress = { if (m.total > 0) m.done.toFloat() / m.total else 0f }, modifier = Modifier.fillMaxWidth(), color = C.Sage, trackColor = C.Line)
                }
                is ModelState.Ready -> Text("Готова к работе · ${if (m.backend == "GPU") "видеоускоритель" else "процессор"}", style = MaterialTheme.typography.bodyMedium.copy(color = C.SageText))
                is ModelState.Failed -> {
                    Text(m.message, style = MaterialTheme.typography.bodyMedium.copy(color = C.TerraText))
                    PrimaryButton("Попробовать снова", {
                        if (a.model.file.exists() && a.model.file.length() > 3_000_000_000L) scope.launch { a.model.ensureLoaded() } else a.model.startDownload()
                    }, Modifier.fillMaxWidth())
                }
            }
            if (model is ModelState.Downloaded || model is ModelState.Ready) {
                Text("Файл хранится в памяти приложения и не удаляется при обновлениях — качать его заново не нужно.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                SecondaryButton("Удалить модель (освободить 3,5 ГБ)", { a.model.deleteModel() }, Modifier.fillMaxWidth())
            }
            if (model is ModelState.NotDownloaded || model is ModelState.Failed || model is ModelState.Incomplete) {
                SecondaryButton("Взять файл модели с телефона", { pickModel.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
                Text("Если файл gemma-4-E4B-it.litertlm уже лежит на телефоне (например, в «Загрузках»), его можно подключить без интернета.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
            }
            ToggleRow("Использовать видеоускоритель (быстрее)", s.useGpu) { v -> a.progress.updateSettings { it.copy(useGpu = v) } }
        }

        SectionLabel("Голос")
        Panel(Modifier.fillMaxWidth()) {
            Text(
                when (tts) {
                    TtsStatus.READY -> "Сербский голос готов"
                    TtsStatus.NO_VOICE -> "Сербский голос не установлен"
                    TtsStatus.ERROR -> "Синтезатор речи недоступен"
                    TtsStatus.INIT -> "Проверяю голос…"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            if (tts != TtsStatus.READY) {
                Text("Открой «Синтез речи» → движок Google → «Установить голосовые данные» → Српски. После установки вернись и нажми «Проверить снова».", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Установить голос", { runCatching { context.startActivity(a.tts.installVoiceIntent()) } }, Modifier.weight(1f))
                    SecondaryButton("Проверить снова", { a.tts.retry() }, Modifier.weight(1f))
                }
            } else {
                SecondaryButton("Послушать пример", { a.tts.speak("Do'bar dan! Mo'že je'dna ka'fa, mo'lim vas?") }, Modifier.fillMaxWidth())
            }
            Text("Скорость обычная: ${"%.2f".format(s.speechRate)}", style = MaterialTheme.typography.bodyMedium)
            Slider(s.speechRate, { v -> a.progress.updateSettings { it.copy(speechRate = v) }; a.tts.normalRate = v }, valueRange = 0.6f..1.2f,
                colors = SliderDefaults.colors(thumbColor = C.Sage, activeTrackColor = C.Sage, inactiveTrackColor = C.Line))
            Text("Скорость «медленно»: ${"%.2f".format(s.slowRate)}", style = MaterialTheme.typography.bodyMedium)
            Slider(s.slowRate, { v -> a.progress.updateSettings { it.copy(slowRate = v) }; a.tts.slowRate = v }, valueRange = 0.3f..0.9f,
                colors = SliderDefaults.colors(thumbColor = C.Sage, activeTrackColor = C.Sage, inactiveTrackColor = C.Line))
            SecondaryButton("Настройки синтеза речи телефона", { runCatching { context.startActivity(a.tts.settingsIntent()) } }, Modifier.fillMaxWidth())
        }

        SectionLabel("Распознавание речи")
        Panel(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("ИИ-модель", s.asr == "ai") { a.progress.updateSettings { it.copy(asr = "ai") } }
                Chip("Распознаватель Google", s.asr == "system") { a.progress.updateSettings { it.copy(asr = "system") } }
            }
            Text(
                if (s.asr == "ai") "Слушает модель Gemma прямо на телефоне. Если модель не скачана, используется распознаватель телефона."
                else "Встроенный распознаватель телефона. Для работы без интернета скачай сербский пакет в настройках голосового ввода Google.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionLabel("Занятия")
        Panel(Modifier.fillMaxWidth()) {
            Text("Цель дня", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 20).forEach { m -> Chip("$m мин", s.goalMinutes == m) { a.progress.updateSettings { it.copy(goalMinutes = m) } } }
            }
            ToggleRow("Показывать кириллицу с ударением", s.showCyrillic) { v -> a.progress.updateSettings { it.copy(showCyrillic = v) } }
        }
        Text(Motivation.pick(Motivation.home), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ToggleRow(text: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = C.Moss, uncheckedTrackColor = C.Line))
    }
}
