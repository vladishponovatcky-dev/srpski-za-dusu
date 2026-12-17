package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.dusa.srpski.app
import rs.dusa.srpski.data.Motivation
import rs.dusa.srpski.data.Phrase
import rs.dusa.srpski.ui.components.ListenRow
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.PhraseBlock
import rs.dusa.srpski.ui.components.PrimaryButton
import rs.dusa.srpski.ui.components.ScreenHeader
import rs.dusa.srpski.ui.components.SecondaryButton
import rs.dusa.srpski.ui.components.SectionLabel
import rs.dusa.srpski.ui.components.SpeakPanel
import rs.dusa.srpski.ui.components.StepTopBar
import rs.dusa.srpski.ui.components.TrackStudyTime
import rs.dusa.srpski.ui.components.UnitIcon
import rs.dusa.srpski.ui.theme.C

const val MY_PHRASES = "mine"

// ------------------------- Тренировка произношения: список -------------------------

@Composable
fun PronListScreen(onBack: () -> Unit, openSet: (String) -> Unit) {
    val a = app()
    val data by a.progress.state.collectAsState()
    val myCount = (data.cards.keys + data.known).size
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Произношение", onBack)
        Text(
            "Слушай образец, повторяй вслух — приложение покажет, какие слова прозвучали чисто, а какие стоит повторить.",
            style = MaterialTheme.typography.bodyMedium,
        )
        SetRow("wave", "Мои фразы", if (myCount > 0) "фразы из твоих уроков · $myCount" else "появятся после первого урока", myCount > 0) { openSet(MY_PHRASES) }
        SectionLabel("Трудные звуки и ударение")
        a.content.pronunciation.sets.forEach { s ->
            SetRow(s.icon, s.title, "${s.subtitle} · ${s.items.size}", true) { openSet(s.id) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SetRow(icon: String, title: String, sub: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Surface).clickable(enabled = enabled, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(C.Surface2), contentAlignment = Alignment.Center) { UnitIcon(icon, 40) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(color = if (enabled) C.Ink else C.Muted))
            Text(sub, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = if (enabled) C.TerraLight else C.Muted2)
    }
}

// ------------------------- Тренировка произношения: набор -------------------------

@Composable
fun PronPracticeScreen(setId: String, onClose: () -> Unit) {
    val a = app()
    val set = remember(setId) { a.content.pronunciation.sets.firstOrNull { it.id == setId } }
    val items: List<Phrase> = remember(setId) {
        if (setId == MY_PHRASES) {
            val d = a.progress.data
            // Сначала фразы, на которых чаще ошибался, потом остальные вперемешку.
            val ids = d.cards.entries.sortedByDescending { it.value.lapses }.map { it.key } + d.known
            ids.distinct().mapNotNull { a.content.phrase(it) }.take(15).shuffled()
        } else set?.items ?: emptyList()
    }
    if (items.isEmpty()) { LaunchedEffect(Unit) { onClose() }; return }
    TrackStudyTime()
    var index by remember(setId) { mutableIntStateOf(0) }
    val best = remember(setId) { mutableStateMapOf<Int, Int>() }

    if (index >= items.size) {
        val avg = if (best.isEmpty()) 0 else best.values.sum() / best.size
        FinishView(
            title = "Тренировка готова",
            subtitle = set?.title ?: "Мои фразы",
            score = avg,
            text = if (avg >= 80) "Звучит уверенно. Я тобой горжусь — местные это услышат."
            else Motivation.pick(Motivation.afterMistake) + " Повтори набор завтра — произношение растёт от повторений.",
            icon = set?.icon ?: "wave",
            onClose = onClose,
        )
        return
    }
    val p = items[index]
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StepTopBar(index.toFloat() / items.size, "${index + 1} / ${items.size}", onClose)
        if (index == 0 && set != null) {
            Panel(Modifier.fillMaxWidth(), color = C.Tint) {
                Text(set.title, style = MaterialTheme.typography.titleLarge)
                RichText(set.explain)
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            SectionLabel("Повтори за образцом")
            PhraseBlock(p.sr, p.ru)
            if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodyMedium.copy(color = C.SageText))
        }
        ListenRow(p.sr)
        key(index) {
            SpeakPanel(p.sr) { r ->
                best[index] = maxOf(best[index] ?: 0, r.score)
                a.progress.record("speak", r.score >= 60)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Назад", { if (index > 0) index-- }, Modifier.weight(1f), enabled = index > 0)
            PrimaryButton(if (index == items.size - 1) "Готово" else "Дальше", { index++ }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ------------------------- Библиотека видео -------------------------

@Composable
fun LibraryScreen(openPronunciation: () -> Unit) {
    val a = app()
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Видео")
        Text("Ролики, фильмы и каналы на сербском. Ссылки открываются в YouTube. Только официальные источники.", style = MaterialTheme.typography.bodyMedium)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Terra).clickable(onClick = openPronunciation).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Mic, null, tint = C.OnTerra)
            Column(Modifier.weight(1f)) {
                Text("Тренировка произношения", style = MaterialTheme.typography.titleMedium.copy(color = C.OnTerra))
                Text("Посмотрел — повтори вслух", style = MaterialTheme.typography.bodyMedium.copy(color = C.OnTerra.copy(alpha = 0.8f)))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.OnTerra)
        }
        a.content.library.sections.forEach { sec ->
            SectionLabel(sec.title)
            Text(sec.subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
            sec.items.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Surface)
                        .clickable { runCatching { uri.openUri(item.url) } }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(if (item.kind == "Сайт") Icons.AutoMirrored.Filled.OpenInNew else Icons.Filled.PlayCircle, null, tint = C.TerraLight, modifier = Modifier.size(30.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), modifier = Modifier.weight(1f, fill = false))
                            Text(
                                item.kind,
                                style = MaterialTheme.typography.labelSmall.copy(color = C.SageText),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(C.Tint).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(item.desc, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp))
                    }
                }
            }
        }
        Text("«Поиск» открывает свежие результаты YouTube по теме — так ссылка не устареет, даже если видео удалят.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
        Spacer(Modifier.height(8.dp))
    }
}
