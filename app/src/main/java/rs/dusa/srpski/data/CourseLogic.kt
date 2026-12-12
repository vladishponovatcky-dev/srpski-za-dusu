package rs.dusa.srpski.data

/**
 * Порядок прохождения: основа идёт по порядку (следующая тема открывается после
 * предыдущей), направления открываются после первой темы основы и проходятся в любом порядке.
 * Внутри темы уроки идут по порядку.
 */
class CourseLogic(private val course: Course, private val progress: ProgressData) {
    private val base = course.units.filter { it.kind == "base" }

    fun unitDone(u: CourseUnit) = u.lessons.all { it.id in progress.completedLessons }

    fun unitUnlocked(u: CourseUnit): Boolean {
        if (u.kind == "track") return base.firstOrNull()?.let { unitDone(it) } ?: true
        val i = base.indexOf(u)
        return i <= 0 || unitDone(base[i - 1])
    }

    fun lessonUnlocked(u: CourseUnit, l: Lesson): Boolean {
        if (!unitUnlocked(u)) return false
        val i = u.lessons.indexOf(l)
        return i <= 0 || u.lessons[i - 1].id in progress.completedLessons
    }

    fun unitFraction(u: CourseUnit) =
        if (u.lessons.isEmpty()) 0f else u.lessons.count { it.id in progress.completedLessons }.toFloat() / u.lessons.size

    fun totalFraction(): Float {
        val all = course.units.flatMap { it.lessons }
        return if (all.isEmpty()) 0f else all.count { it.id in progress.completedLessons }.toFloat() / all.size
    }

    /** Следующий урок: продолжаем тему, в которой были, иначе первый доступный непройденный. */
    fun nextLesson(): Pair<CourseUnit, Lesson>? {
        val lastUnit = course.units.firstOrNull { u -> u.lessons.any { it.id == progress.lastLessonId } }
        if (lastUnit != null && !unitDone(lastUnit)) {
            lastUnit.lessons.firstOrNull { it.id !in progress.completedLessons && lessonUnlocked(lastUnit, it) }
                ?.let { return lastUnit to it }
        }
        for (u in base + course.units.filter { it.kind == "track" }) {
            if (!unitUnlocked(u)) continue
            u.lessons.firstOrNull { it.id !in progress.completedLessons && lessonUnlocked(u, it) }?.let { return u to it }
        }
        return null
    }

    /** Сколько разных слов человек уже встречал в фразах, которые учит. */
    fun knownWords(content: ContentRepository): Int =
        (progress.cards.keys + progress.known).mapNotNull { content.phrase(it) }
            .flatMap { Checker.tokens(it.sr) }
            .map { Translit.fold(it) }
            .toSet().size
}
