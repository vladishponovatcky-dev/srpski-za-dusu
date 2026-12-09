package rs.dusa.srpski.data

/** Результат сравнения слова ответа с правильным словом. */
enum class WordMark { OK, DIACRITIC, TYPO, WRONG, MISSING }

data class WordResult(val expected: String, val got: String, val mark: WordMark)

data class CheckResult(
    val accepted: Boolean,
    val perfect: Boolean,
    val words: List<WordResult>,
    /** Подсказки вида «c → č». */
    val letterHints: List<String>,
) {
    val score: Int
        get() = if (words.isEmpty()) 0 else words.count { it.mark != WordMark.WRONG && it.mark != WordMark.MISSING } * 100 / words.size
}

/**
 * Мягкая проверка ответа: похожие буквы (c вместо č, s вместо š) засчитываются,
 * мелкая опечатка в длинном слове — тоже, но всё это показывается человеку.
 */
object Checker {
    fun tokens(s: String): List<String> =
        Translit.cyrToLat(Translit.plain(s)).lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s-]"), " ")
            .split(Regex("\\s+")).filter { it.isNotBlank() }

    fun check(expectedMarked: String, answer: String, strictness: Int = 1): CheckResult {
        val exp = tokens(expectedMarked)
        val got = tokens(answer)
        val aligned = align(exp, got)
        val hints = LinkedHashSet<String>()
        val words = aligned.map { (e, g) ->
            when {
                g == null -> WordResult(e, "", WordMark.MISSING)
                e == g -> WordResult(e, g, WordMark.OK)
                Translit.fold(e) == Translit.fold(g) -> {
                    letterHints(e, g, hints)
                    WordResult(e, g, WordMark.DIACRITIC)
                }
                e.length >= 5 && lev(Translit.fold(e), Translit.fold(g)) <= strictness -> WordResult(e, g, WordMark.TYPO)
                else -> WordResult(e, g, WordMark.WRONG)
            }
        }
        val extra = (got.size - exp.size).coerceAtLeast(0)
        val bad = words.count { it.mark == WordMark.WRONG || it.mark == WordMark.MISSING } + extra
        val perfect = bad == 0 && words.all { it.mark == WordMark.OK }
        return CheckResult(accepted = bad == 0, perfect = perfect, words = words, letterHints = hints.toList())
    }

    private fun letterHints(e: String, g: String, out: MutableSet<String>) {
        // Проходим по буквам параллельно (fold сохраняет длину, кроме đ).
        var i = 0; var j = 0
        while (i < e.length && j < g.length) {
            val a = e[i]; val b = g[j]
            if (a == 'đ' && g.startsWith("dj", j)) { out += "dj → đ"; i++; j += 2; continue }
            if (a != b) out += "$b → $a"
            i++; j++
        }
    }

    /** Выравнивание слов ответа со словами эталона (по минимальному числу правок). */
    private fun align(exp: List<String>, got: List<String>): List<Pair<String, String?>> {
        val n = exp.size; val m = got.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) for (j in 1..m) {
            val cost = if (similar(exp[i - 1], got[j - 1])) 0 else 1
            dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
        }
        val out = ArrayList<Pair<String, String?>>()
        var i = n; var j = m
        while (i > 0) {
            if (j > 0 && dp[i][j] == dp[i - 1][j - 1] + (if (similar(exp[i - 1], got[j - 1])) 0 else 1)) {
                out += exp[i - 1] to got[j - 1]; i--; j--
            } else if (dp[i][j] == dp[i - 1][j] + 1) {
                out += exp[i - 1] to null; i--
            } else {
                j--
            }
        }
        return out.reversed()
    }

    private fun similar(a: String, b: String): Boolean {
        val fa = Translit.fold(a); val fb = Translit.fold(b)
        return fa == fb || (fa.length >= 5 && lev(fa, fb) <= 1)
    }

    fun lev(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            System.arraycopy(cur, 0, prev, 0, cur.size)
        }
        return prev[b.length]
    }
}
