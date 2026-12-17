package rs.dusa.srpski.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Фраза курса. [sr] — латиница с пометками ударения ('). */
@Serializable
data class Phrase(
    val id: String,
    val sr: String,
    val ru: String,
    val lit: String = "",
    val note: String = "",
) {
    val latin: String get() = Translit.plain(sr)
    val cyrillic: String get() = Translit.toCyrillic(sr)
}

/** Упражнение «вставь форму»: ___ в [q] заменяется ответом. */
@Serializable
data class Drill(
    val q: String,
    val options: List<String>,
    val answer: String,
    val ru: String,
    val tag: String = "",
    val why: String = "",
)

@Serializable
data class Question(val q: String, val options: List<String>, val answer: Int)

@Serializable
data class Reading(
    val title: String,
    val sr: String,
    val ru: String,
    val questions: List<Question> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String,
    val title: String,
    val grammarTitle: String = "",
    val grammar: String = "",
    val refId: String = "",
    val phrases: List<Phrase>,
    val drills: List<Drill> = emptyList(),
    val reading: Reading? = null,
)

@Serializable
data class CourseUnit(
    val id: String,
    val title: String,
    val subtitle: String,
    /** "base" — основа по порядку, "track" — направление в любом порядке. */
    val kind: String,
    val icon: String,
    val lessons: List<Lesson>,
)

@Serializable
data class Course(val units: List<CourseUnit>)

@Serializable
data class RefBlock(
    /** p — абзац, h — подзаголовок, ex — пример (sr с пометками + ru), table — таблица. */
    val t: String,
    val text: String = "",
    val ru: String = "",
    val rows: List<List<String>> = emptyList(),
)

@Serializable
data class Article(val id: String, val title: String, val section: String, val blocks: List<RefBlock>)

@Serializable
data class Reference(val articles: List<Article>)

@Serializable
data class Scenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    /** Роль собеседника для модели (по-английски, для точности). */
    val role: String,
    val roleRu: String,
    val goalRu: String,
    val opening: String,
    val openingRu: String,
    val hints: List<Phrase> = emptyList(),
)

@Serializable
data class Scenarios(val scenarios: List<Scenario>)

/** Набор для тренировки произношения. */
@Serializable
data class PronSet(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val explain: String,
    val items: List<Phrase>,
)

@Serializable
data class PronData(val sets: List<PronSet>)

@Serializable
data class LibraryItem(val title: String, val desc: String, val url: String, val kind: String)

@Serializable
data class LibrarySection(val title: String, val subtitle: String, val items: List<LibraryItem>)

@Serializable
data class Library(val sections: List<LibrarySection>)

class ContentRepository(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val course: Course = json.decodeFromString(read(context, "content/course.json"))
    val reference: Reference = json.decodeFromString(read(context, "content/reference.json"))
    val scenarios: Scenarios = json.decodeFromString(read(context, "content/scenarios.json"))
    val pronunciation: PronData = json.decodeFromString(read(context, "content/pronunciation.json"))
    val library: Library = json.decodeFromString(read(context, "content/library.json"))

    val allPhrases: List<Phrase> = course.units.flatMap { u -> u.lessons.flatMap { it.phrases } }
    private val phraseById = allPhrases.associateBy { it.id }
    private val lessonById = course.units.flatMap { it.lessons }.associateBy { it.id }
    private val unitByLesson = course.units.flatMap { u -> u.lessons.map { it.id to u } }.toMap()

    val stress = StressDictionary(
        allPhrases.map { it.sr } +
            scenarios.scenarios.flatMap { s -> listOf(s.opening) + s.hints.map { it.sr } } +
            reference.articles.flatMap { a -> a.blocks.filter { it.t == "ex" }.map { it.text } } +
            pronunciation.sets.flatMap { s -> s.items.map { it.sr } }
    )

    fun phrase(id: String) = phraseById[id]

    private fun normRu(s: String) = s.lowercase().replace('ё', 'е')
        .replace(Regex("\\([^)]*\\)"), " ").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

    /** Мгновенный ответ без модели: фраза из курса с проверенным ударением. */
    fun findByRu(text: String): Phrase? {
        val t = normRu(text)
        if (t.isEmpty()) return null
        return allPhrases.firstOrNull { p -> p.ru.split("/").any { normRu(it) == t } }
    }

    fun findBySr(text: String): Phrase? {
        val t = Checker.tokens(text).joinToString(" ") { Translit.fold(it) }
        if (t.isEmpty()) return null
        return allPhrases.firstOrNull { p -> Checker.tokens(p.sr).joinToString(" ") { Translit.fold(it) } == t }
    }
    fun lesson(id: String) = lessonById[id]
    fun unitOf(lessonId: String) = unitByLesson[lessonId]
    fun article(id: String) = reference.articles.firstOrNull { it.id == id }
    fun scenario(id: String) = scenarios.scenarios.firstOrNull { it.id == id }

    private fun read(context: Context, path: String) =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
}
