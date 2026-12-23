package rs.dusa.srpski.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/**
 * Карточка интервального повторения для одной фразы.
 * stage — сколько раз подряд фраза вспомнена вовремя.
 */
@Serializable
data class Card(
    val stage: Int = 0,
    val dueDay: Long = 0,
    val lapses: Int = 0,
    val reviews: Int = 0,
)

@Serializable
data class Stat(val right: Int = 0, val wrong: Int = 0) {
    val total get() = right + wrong
    val percent get() = if (total == 0) 100 else right * 100 / total
}

@Serializable
data class Settings(
    val goalMinutes: Int = 15,
    val showCyrillic: Boolean = true,
    val showTranslation: Boolean = true,
    val speechRate: Float = 0.95f,
    val slowRate: Float = 0.6f,
    val useGpu: Boolean = true,
    /** "ai" — распознавание речи моделью Gemma, "system" — распознаватель телефона. */
    val asr: String = "ai",
)

@Serializable
data class ProgressData(
    val completedLessons: Set<String> = emptySet(),
    val lessonScores: Map<String, Int> = emptyMap(),
    val cards: Map<String, Card> = emptyMap(),
    /** Секунды занятий по дням: "2026-12-09" → 540. */
    val daily: Map<String, Int> = emptyMap(),
    /** Статистика по темам грамматики и навыкам — для «слабых мест». */
    val stats: Map<String, Stat> = emptyMap(),
    val settings: Settings = Settings(),
    val lastLessonId: String = "",
    /** Фразы, отмеченные «Уже знаю»: их не учим и не повторяем. */
    val known: Set<String> = emptySet(),
)

/** Сохранённый файл мог повредиться или прийти из чужой копии: числа вне разумных границ возвращаем в них. */
fun ProgressData.checked(): ProgressData = copy(
    lessonScores = lessonScores.mapValues { it.value.coerceIn(0, 100) },
    cards = cards.mapValues { (_, c) ->
        c.copy(
            stage = c.stage.coerceIn(0, Srs.intervals.size),
            dueDay = c.dueDay.coerceIn(0L, Srs.today() + Srs.intervals.last()),
            lapses = c.lapses.coerceAtLeast(0), reviews = c.reviews.coerceAtLeast(0),
        )
    },
    daily = daily.mapValues { it.value.coerceIn(0, 86_400) },
    stats = stats.mapValues { (_, s) -> Stat(s.right.coerceIn(0, 1_000_000), s.wrong.coerceIn(0, 1_000_000)) },
    settings = settings.copy(
        goalMinutes = settings.goalMinutes.coerceIn(1, 600),
        speechRate = settings.speechRate.coerceIn(0.3f, 2f), slowRate = settings.slowRate.coerceIn(0.2f, 2f),
        asr = if (settings.asr == "system") "system" else "ai",
    ),
)

object Srs {
    /** Интервалы в днях после 1-го, 2-го, ... успешного повтора (схема в духе SM-2/Anki). */
    val intervals = intArrayOf(1, 3, 7, 16, 35, 80, 180, 365)

    /** Фраза считается выученной после 5 успешных повторов подряд — интервал уже больше месяца. */
    const val LEARNED_STAGE = 5

    fun today(): Long = LocalDate.now().toEpochDay()

    fun next(card: Card, correct: Boolean): Card {
        val t = today()
        return if (correct) {
            val stage = (card.stage + 1).coerceAtMost(intervals.size)
            card.copy(stage = stage, dueDay = t + intervals[stage - 1], reviews = card.reviews + 1)
        } else {
            // Забыл — откатываемся на начало, повтор уже завтра.
            card.copy(stage = 0, dueDay = t + 1, lapses = card.lapses + 1, reviews = card.reviews + 1)
        }
    }
}

@OptIn(FlowPreview::class)
class ProgressStore(context: Context) {
    private val file = File(context.filesDir, "progress.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<ProgressData> = _state

    init {
        scope.launch {
            _state.drop(1).debounce(400).collect { data ->
                runCatching {
                    val tmp = File(file.parentFile, "progress.tmp")
                    tmp.writeText(json.encodeToString(ProgressData.serializer(), data))
                    tmp.renameTo(file)
                }
            }
        }
    }

    private fun load(): ProgressData = runCatching {
        if (file.exists()) json.decodeFromString(ProgressData.serializer(), file.readText()).checked() else ProgressData()
    }.getOrDefault(ProgressData())

    val data: ProgressData get() = _state.value

    fun completeLesson(lessonId: String, score: Int, phraseIds: List<String>) = _state.update { d ->
        val t = Srs.today()
        val cards = d.cards.toMutableMap()
        for (id in phraseIds) if (id !in cards && id !in d.known) cards[id] = Card(stage = 0, dueDay = t + 1)
        val best = maxOf(score, d.lessonScores[lessonId] ?: 0)
        d.copy(
            completedLessons = d.completedLessons + lessonId,
            lessonScores = d.lessonScores + (lessonId to best),
            cards = cards,
            lastLessonId = lessonId,
        )
    }

    /** «Уже знаю эту фразу»: убираем из повторений и больше не показываем в уроках. */
    fun markKnown(phraseId: String) = _state.update { d ->
        d.copy(known = d.known + phraseId, cards = d.cards - phraseId)
    }

    fun setLastLesson(lessonId: String) = _state.update { it.copy(lastLessonId = lessonId) }

    fun review(phraseId: String, correct: Boolean) = _state.update { d ->
        val c = d.cards[phraseId] ?: Card()
        d.copy(cards = d.cards + (phraseId to Srs.next(c, correct)))
    }

    fun record(tag: String, correct: Boolean) {
        if (tag.isBlank()) return
        _state.update { d ->
            val s = d.stats[tag] ?: Stat()
            val n = if (correct) s.copy(right = s.right + 1) else s.copy(wrong = s.wrong + 1)
            d.copy(stats = d.stats + (tag to n))
        }
    }

    fun addStudySeconds(sec: Int) = _state.update { d ->
        val key = LocalDate.now().toString()
        d.copy(daily = d.daily + (key to ((d.daily[key] ?: 0) + sec).coerceIn(0, 86_400)))
    }

    fun updateSettings(f: (Settings) -> Settings) = _state.update { it.copy(settings = f(it.settings)) }

    // ---- Выборки для экранов ----

    fun dueIds(): List<String> {
        val t = Srs.today()
        return data.cards.filter { it.value.dueDay <= t }
            .entries.sortedBy { it.value.dueDay }.map { it.key }
    }

    fun todaySeconds(): Int = data.daily[LocalDate.now().toString()] ?: 0

    fun learnedCount(): Int = data.cards.count { it.value.stage >= Srs.LEARNED_STAGE } + data.known.size

    fun inProgressCount(): Int = data.cards.count { it.value.stage < Srs.LEARNED_STAGE }

    fun goalMetOn(day: LocalDate): Boolean =
        (data.daily[day.toString()] ?: 0) >= data.settings.goalMinutes * 60
}
