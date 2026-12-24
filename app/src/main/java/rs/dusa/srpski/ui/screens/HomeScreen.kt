package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.dusa.srpski.ai.ModelState
import rs.dusa.srpski.app
import rs.dusa.srpski.data.CourseLogic
import rs.dusa.srpski.data.CourseUnit
import rs.dusa.srpski.data.Motivation
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.RoundIconButton
import rs.dusa.srpski.ui.components.ScreenHeader
import rs.dusa.srpski.ui.components.SectionLabel
import rs.dusa.srpski.ui.components.Track
import rs.dusa.srpski.ui.components.UnitIcon
import rs.dusa.srpski.ui.theme.C
import java.time.LocalTime

@Composable
fun HomeScreen(
    openLesson: (String) -> Unit,
    openReview: () -> Unit,
    openChat: () -> Unit,
    openTranslator: () -> Unit,
    openProgress: () -> Unit,
    openSettings: () -> Unit,
    openPronunciation: () -> Unit,
) {
    val a = app()
    val data by a.progress.state.collectAsState()
    val modelState by a.model.state.collectAsState()
    val logic = CourseLogic(a.content.course, data)
    val next = logic.nextLesson()
    val minutes = a.progress.todaySeconds() / 60
    val goal = data.settings.goalMinutes
    val due = a.progress.dueIds().size
    val seed = remember { (System.currentTimeMillis() / 3_600_000).toInt() }
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..11 -> "Dobro jutro · Доброе утро"
        in 12..17 -> "Dobar dan · Добрый день"
        else -> "Dobro veče · Добрый вечер"
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("Сербский для души", style = MaterialTheme.typography.headlineLarge)
            }
            RoundIconButton(Icons.Filled.BarChart, "Прогресс", openProgress, color = C.Tint, tint = C.SageLight)
            Spacer(Modifier.size(8.dp))
            RoundIconButton(Icons.Filled.Settings, "Настройки", openSettings, color = C.Surface, tint = C.Muted)
        }

        Panel(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GoalRing(minutes, goal)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (minutes >= goal) "Цель дня выполнена" else "Ещё ${goal - minutes} мин — и день засчитан",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        if (minutes >= goal) Motivation.pick(Motivation.goalDone, seed) else Motivation.pick(Motivation.home, seed),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        if (next != null) {
            val (unit, lesson) = next
            val num = unit.lessons.indexOf(lesson) + 1
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Terra)
                    .clickable { openLesson(lesson.id) }.padding(20.dp)
            ) {
                Box(Modifier.align(Alignment.BottomEnd)) { UnitIcon(unit.icon, size = 96) }
                Column(Modifier.padding(end = 90.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (data.completedLessons.isEmpty()) "НАЧАТЬ" else "ПРОДОЛЖИТЬ", style = MaterialTheme.typography.labelMedium.copy(color = C.OnTerra.copy(alpha = 0.85f)))
                    Text(unit.title, style = MaterialTheme.typography.headlineMedium.copy(color = C.OnTerra, fontSize = 21.sp))
                    Text("Урок $num из ${unit.lessons.size} · ${lesson.title}", style = MaterialTheme.typography.bodyMedium.copy(color = C.OnTerra.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Продолжить урок",
                        style = MaterialTheme.typography.labelLarge.copy(color = C.TerraLight),
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(C.Surface).padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        } else {
            Panel(Modifier.fillMaxWidth(), color = C.Tint) {
                Text("Все уроки пройдены!", style = MaterialTheme.typography.titleLarge)
                Text("Я тобой горжусь. Новые темы придут с обновлением, а пока — повторение и живые разговоры.", style = MaterialTheme.typography.bodyMedium.copy(color = C.SageText))
            }
        }

        ActionRow(Icons.Filled.Replay, "Повторение фраз",
            if (due > 0) "$due ${plural(due, "фраза ждёт", "фразы ждут", "фраз ждут")} сегодня · ~${(due * 20 / 60).coerceAtLeast(1)} мин" else "На сегодня всё повторено",
            onClick = openReview)

        ActionRow(Icons.Filled.Mic, "Тренировка произношения", "трудные звуки, ударение, твои фразы", onClick = openPronunciation, tint = C.TerraLight)

        if (modelState is ModelState.NotDownloaded || modelState is ModelState.Failed || modelState is ModelState.Downloading || modelState is ModelState.Incomplete) {
            val sub = when (val s = modelState) {
                is ModelState.Downloading -> "Загрузка: ${(s.fraction * 100).toInt()}%"
                is ModelState.Incomplete -> "Файл скачан не до конца — нажми, чтобы докачать"
                is ModelState.Failed -> "Модель не запустилась — нажми, посмотрим, в чём дело"
                else -> "Один раз скачать 3,5 ГБ по Wi‑Fi — потом всё работает без интернета"
            }
            ActionRow(Icons.Filled.CloudDownload, "ИИ-собеседник и переводчик", sub, onClick = openSettings, tint = C.TerraLight)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Filled.ChatBubbleOutline, "Поговорить", "Кафе, стройка, МУП — живой диалог", Modifier.weight(1f), C.TerraLight, openChat)
            Tile(Icons.Filled.Translate, "Перевести", "Скажи по-русски — получи по-сербски", Modifier.weight(1f), C.SageLight, openTranslator)
        }
        Spacer(Modifier.height(8.dp))
    }
}

fun plural(n: Int, one: String, few: String, many: String): String {
    val m10 = n % 10; val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> one
        m10 in 2..4 && m100 !in 12..14 -> few
        else -> many
    }
}

@Composable
private fun GoalRing(minutes: Int, goal: Int) {
    Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(88.dp)) {
            val stroke = 9.dp.toPx()
            val d = size.minDimension - stroke
            val tl = Offset(stroke / 2, stroke / 2)
            drawArc(C.Line, 0f, 360f, false, tl, Size(d, d), style = Stroke(stroke))
            drawArc(C.Sage, -90f, 360f * (minutes.toFloat() / goal).coerceIn(0f, 1f), false, tl, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$minutes", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp))
            Text("из $goal мин", style = MaterialTheme.typography.labelSmall.copy(color = C.Muted))
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit, tint: Color = C.SageLight) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Surface).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(C.Tint), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted)
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, sub: String, modifier: Modifier, tint: Color, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(C.Surface).clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(sub, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
    }
}

// ------------------------- Курс -------------------------

@Composable
fun CourseScreen(openLesson: (String) -> Unit) {
    val a = app()
    val data by a.progress.state.collectAsState()
    val logic = CourseLogic(a.content.course, data)
    var expanded by remember { mutableStateOf(logic.nextLesson()?.first?.id ?: "") }
    val base = a.content.course.units.filter { it.kind == "base" }
    val tracks = a.content.course.units.filter { it.kind == "track" }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Курс")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LevelBadge("A2", true)
            Track(logic.totalFraction(), Modifier.weight(1f))
            LevelBadge("B1", false)
        }
        SectionLabel("Основа — проходим по порядку")
        base.forEach { u -> UnitCard(u, logic, expanded == u.id, { expanded = if (expanded == u.id) "" else u.id }, openLesson, data.lessonScores) }
        SectionLabel("Направления — в любом порядке")
        tracks.forEach { u -> UnitCard(u, logic, expanded == u.id, { expanded = if (expanded == u.id) "" else u.id }, openLesson, data.lessonScores) }
        Panel(Modifier.fillMaxWidth(), color = C.Surface2) {
            Text("Скоро", style = MaterialTheme.typography.titleMedium)
            Text("Новые темы до уровня B1 будут приходить с обновлениями приложения.", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LevelBadge(text: String, filled: Boolean) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(color = if (filled) Color.White else C.Muted, fontSize = 13.sp),
        modifier = Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (filled) C.Moss else Color.Transparent)
            .border(1.5.dp, if (filled) C.Moss else C.Line, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun UnitCard(
    u: CourseUnit, logic: CourseLogic, expanded: Boolean, toggle: () -> Unit,
    openLesson: (String) -> Unit, scores: Map<String, Int>,
) {
    val unlocked = logic.unitUnlocked(u)
    val done = logic.unitDone(u)
    val frac = logic.unitFraction(u)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Surface)
            .border(2.dp, if (expanded && unlocked) C.Terra else Color.Transparent, RoundedCornerShape(20.dp))
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = unlocked, onClick = toggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(if (unlocked) C.Surface2 else C.Bg), contentAlignment = Alignment.Center) {
                if (unlocked) UnitIcon(u.icon, 40) else Icon(Icons.Filled.Lock, "Закрыто", tint = C.Muted2)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(u.title, style = MaterialTheme.typography.titleMedium.copy(color = if (unlocked) C.Ink else C.Muted))
                Text(
                    when {
                        !unlocked && u.kind == "track" -> "откроется после первой темы основы"
                        !unlocked -> "откроется после предыдущей темы"
                        done -> "пройдено · ${u.lessons.size} уроков"
                        else -> u.subtitle
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                )
                if (unlocked && !done) Track(frac, Modifier.fillMaxWidth(), color = C.Terra, height = 6)
            }
            if (done) Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(C.Moss), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, "Пройдено", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        if (expanded && unlocked) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                u.lessons.forEachIndexed { i, l ->
                    val open = logic.lessonUnlocked(u, l)
                    val score = scores[l.id]
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface2)
                            .clickable(enabled = open) { openLesson(l.id) }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleMedium.copy(color = if (open) C.TerraLight else C.Muted2), modifier = Modifier.size(22.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = if (open) C.Ink else C.Muted2))
                            Text("${l.phrases.size} фраз" + (if (l.grammarTitle.isNotBlank()) " · ${l.grammarTitle}" else ""), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        }
                        when {
                            score != null -> Text("$score%", style = MaterialTheme.typography.labelLarge.copy(color = C.SageText))
                            !open -> Icon(Icons.Filled.Lock, "Закрыто", tint = C.Muted2, modifier = Modifier.size(18.dp))
                            else -> Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.TerraLight)
                        }
                    }
                }
            }
        }
    }
}
