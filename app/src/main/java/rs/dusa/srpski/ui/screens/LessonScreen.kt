package rs.dusa.srpski.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import rs.dusa.srpski.app
import rs.dusa.srpski.data.Lesson
import rs.dusa.srpski.data.Motivation
import rs.dusa.srpski.data.Phrase
import rs.dusa.srpski.data.ProgressStore
import rs.dusa.srpski.ui.components.Panel
import rs.dusa.srpski.ui.components.PrimaryButton
import rs.dusa.srpski.ui.components.SecondaryButton
import rs.dusa.srpski.ui.components.StepTopBar
import rs.dusa.srpski.ui.components.TrackStudyTime
import rs.dusa.srpski.ui.components.UnitIcon
import rs.dusa.srpski.ui.theme.C
import kotlin.random.Random

object StepBuilder {
    /**
     * Слова для «Собери фразу»: без знаков препинания и без заглавной буквы в начале
     * предложения, чтобы порядок нельзя было угадать по оформлению.
     */
    fun pieces(p: Phrase): List<String> {
        val words = p.latin.split(" ").filter { it.isNotBlank() }
        return words.mapIndexed { i, w ->
            val core = w.trim { !it.isLetterOrDigit() }
            val sentenceStart = i == 0 || words[i - 1].trimEnd().lastOrNull()?.let { it in ".!?" } == true
            if (sentenceStart) core.lowercase() else core
        }.filter { it.isNotEmpty() }.shuffled()
    }

    private fun ruOptions(p: Phrase, pool: List<Phrase>): List<String> =
        (pool.filter { it.id != p.id && it.ru != p.ru }.shuffled().take(3).map { it.ru } + p.ru).shuffled()

    private fun srOptions(p: Phrase, pool: List<Phrase>): List<Phrase> =
        (pool.filter { it.id != p.id && it.latin != p.latin }.shuffled().take(3) + p).shuffled()

    /** Упражнение для одной фразы — для повторения и итоговой проверки урока. */
    fun practice(p: Phrase, pool: List<Phrase>, allowSpeak: Boolean, rnd: Random = Random): Step {
        val kinds = buildList {
            add(0); add(1); add(2); add(3)
            if (allowSpeak) add(4)
        }
        return when (kinds.random(rnd)) {
            0 -> Step.ListenChoose(p, ruOptions(p, pool))
            1 -> Step.ChooseSr(p, srOptions(p, pool))
            2 -> if (p.latin.split(" ").size in 2..9) Step.Build(p, pieces(p)) else Step.Type(p)
            3 -> Step.Type(p)
            else -> Step.Speak(p)
        }
    }

    fun lesson(lesson: Lesson, unitPool: List<Phrase>): List<Step> {
        val pool = (unitPool + lesson.phrases).distinctBy { it.id }
        val steps = ArrayList<Step>()
        lesson.phrases.chunked(3).forEach { chunk ->
            chunk.forEach { steps += Step.Intro(it) }
            chunk.forEachIndexed { i, p ->
                steps += if (i % 2 == 0) Step.ListenChoose(p, ruOptions(p, pool))
                else if (p.latin.split(" ").size in 2..9) Step.Build(p, pieces(p)) else Step.ChooseSr(p, srOptions(p, pool))
            }
        }
        if (lesson.grammar.isNotBlank()) steps += Step.Grammar(lesson.grammarTitle, lesson.grammar, lesson.refId)
        lesson.drills.forEach { steps += Step.Gap(it.copy(options = it.options.shuffled())) }
        lesson.reading?.let { steps += Step.Read(it) }
        // Итоговая проверка: каждая фраза ещё раз, но в другом виде.
        lesson.phrases.shuffled().take(8).forEachIndexed { i, p ->
            steps += when (i % 4) {
                0 -> Step.Type(p)
                1 -> Step.ChooseSr(p, srOptions(p, pool))
                2 -> Step.Speak(p)
                else -> if (p.latin.split(" ").size in 2..9) Step.Build(p, pieces(p)) else Step.Type(p)
            }
        }
        return steps
    }
}

/** Общий «плеер» шагов: используется уроком и повторением. */
class StepRunner(initial: List<Step>) {
    val steps = mutableStateListOf<Step>().apply { addAll(initial) }
    var index by mutableIntStateOf(0)
    var firstTryRight by mutableIntStateOf(0)
    var firstTryTotal by mutableIntStateOf(0)
    /** Каждое задание повторяем после ошибки только один раз. */
    private val retried = HashSet<Step>()
    private var originalCount = initial.size

    val finished get() = index >= steps.size
    val score get() = if (firstTryTotal == 0) 100 else firstTryRight * 100 / firstTryTotal

    fun answer(result: Boolean?, store: ProgressStore, onPhrase: ((String, Boolean) -> Unit)? = null) {
        val step = steps[index]
        if (result != null) {
            val firstTime = index < originalCount
            if (firstTime) {
                firstTryTotal++
                if (result) firstTryRight++
                store.record(step.tag, result)
                step.phraseId?.let { id -> onPhrase?.invoke(id, result) }
            }
            // Ошибку повторяем один раз в конце — без наказания, просто ещё попытка.
            if (!result && step !in retried) {
                retried += step
                steps += step
            }
        }
        index++
    }

    /** «Уже знаю»: убираем все следующие шаги с этой фразой и идём дальше. */
    fun skipPhrase(id: String) {
        val cur = index
        var removedBeforeOriginalEnd = 0
        val keep = ArrayList<Step>()
        steps.forEachIndexed { i, s ->
            if (i > cur && s.anyPhraseId == id) {
                if (i < originalCount) removedBeforeOriginalEnd++
            } else keep += s
        }
        originalCount -= removedBeforeOriginalEnd
        steps.clear(); steps.addAll(keep)
        index = cur + 1
    }
}

@Composable
fun LessonScreen(lessonId: String, onClose: () -> Unit, openReference: (String) -> Unit) {
    val a = app()
    val lesson = remember(lessonId) { a.content.lesson(lessonId) }
    if (lesson == null) { LaunchedEffect(Unit) { onClose() }; return }
    val unit = remember(lessonId) { a.content.unitOf(lessonId) }
    val pool = remember(lessonId) { unit?.lessons?.flatMap { it.phrases } ?: lesson.phrases }
    val runner = remember(lessonId) {
        val known = a.progress.data.known
        val fresh = lesson.phrases.filter { it.id !in known }.ifEmpty { lesson.phrases }
        StepRunner(StepBuilder.lesson(lesson.copy(phrases = fresh), pool))
    }
    LaunchedEffect(lessonId) { a.progress.setLastLesson(lessonId) }
    TrackStudyTime()

    if (runner.finished) {
        var saved by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!saved) { a.progress.completeLesson(lesson.id, runner.score, lesson.phrases.map { it.id }); saved = true }
        }
        FinishView(
            title = "Урок пройден",
            subtitle = lesson.title,
            score = runner.score,
            text = Motivation.pick(Motivation.lessonDone),
            icon = unit?.icon ?: "",
            onClose = onClose,
        )
        return
    }

    val scroll = rememberScrollState()
    LaunchedEffect(runner.index) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StepTopBar(runner.index.toFloat() / runner.steps.size, "${runner.index + 1} / ${runner.steps.size}", onClose)
        // key: у каждого шага своё состояние, даже если то же задание пришло повторно.
        key(runner.index) {
            StepView(runner.steps[runner.index], { r -> runner.answer(r, a.progress) }, openReference,
                onKnown = { id -> a.progress.markKnown(id); runner.skipPhrase(id) })
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun FinishView(title: String, subtitle: String, score: Int, text: String, icon: String, onClose: () -> Unit, secondary: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        UnitIcon(icon.ifBlank { "wave" }, size = 120)
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.titleMedium.copy(color = C.Muted), textAlign = TextAlign.Center)
        Panel(Modifier.fillMaxWidth(), color = C.Tint) {
            Text("С первой попытки: $score%", style = MaterialTheme.typography.titleLarge.copy(color = C.SageText))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
        PrimaryButton("Готово", onClose, Modifier.fillMaxWidth())
        secondary?.invoke()
    }
}

@Composable
fun ReviewScreen(mode: String, onClose: () -> Unit, openReference: (String) -> Unit) {
    val a = app()
    val runner = remember(mode) {
        val store = a.progress
        val ids = when (mode) {
            "weak" -> store.data.cards.entries.sortedByDescending { it.value.lapses * 10 - it.value.stage }.take(12).map { it.key }
            else -> store.dueIds().take(20)
        }
        val phrases = ids.mapNotNull { a.content.phrase(it) }
        val pool = a.content.allPhrases
        StepRunner(phrases.map { StepBuilder.practice(it, pool, allowSpeak = true) })
    }
    TrackStudyTime()
    if (runner.steps.isEmpty()) {
        FinishView("На сегодня всё повторено", "Новые фразы появятся в повторении после уроков", 100,
            "Отличная работа! Память любит паузы: завтра фразы вернутся в нужный момент.", "clock", onClose)
        return
    }
    if (runner.finished) {
        FinishView("Повторение готово", "${runner.firstTryTotal} фраз", runner.score,
            Motivation.pick(Motivation.lessonDone), "clock", onClose)
        return
    }
    val scroll = rememberScrollState()
    LaunchedEffect(runner.index) { scroll.scrollTo(0) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StepTopBar(runner.index.toFloat() / runner.steps.size, "${runner.index + 1} / ${runner.steps.size}", onClose)
        key(runner.index) {
            StepView(runner.steps[runner.index], { r ->
                runner.answer(r, a.progress) { id, ok -> if (mode != "weak" || !ok) a.progress.review(id, ok) }
            }, openReference)
        }
        val current = runner.steps.getOrNull(runner.index)
        current?.anyPhraseId?.let { id ->
            SecondaryButton("Уже знаю — убрать из повторения", { a.progress.markKnown(id); runner.skipPhrase(id) }, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(24.dp))
    }
}
