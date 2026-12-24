package rs.dusa.srpski.data

/**
 * Работа с письмом.
 *
 * В контенте фраза хранится латиницей, а ударный слог помечен апострофом сразу
 * после ударной гласной (или слогового r): "Mo'že je'dna ka'fa, mo'lim vas?".
 * Отсюда получаем:
 *  - латиницу без пометок для показа;
 *  - кириллицу с одной чёрточкой (U+0301) над ударной гласной.
 */
object Translit {
    const val MARK = '\''
    private const val ACUTE = '́'

    private val single = mapOf(
        'a' to "а", 'b' to "б", 'c' to "ц", 'č' to "ч", 'ć' to "ћ", 'd' to "д", 'đ' to "ђ",
        'e' to "е", 'f' to "ф", 'g' to "г", 'h' to "х", 'i' to "и", 'j' to "ј", 'k' to "к",
        'l' to "л", 'm' to "м", 'n' to "н", 'o' to "о", 'p' to "п", 'r' to "р", 's' to "с",
        'š' to "ш", 't' to "т", 'u' to "у", 'v' to "в", 'z' to "з", 'ž' to "ж",
        // Латинские буквы, которых нет в сербском (имена, бренды) — по звучанию.
        'q' to "к", 'w' to "в", 'x' to "кс", 'y' to "ј"
    )

    /** Слова, где lj / nj / dž — это две отдельные буквы, а не одна. */
    private val splitDigraphs = listOf("injekc", "konjunk", "konjug", "nadživ", "odžal", "podžanr", "tanjug")

    private const val VOWELS = "aeiouAEIOU"

    /** Латиница с чёрточкой над ударной гласной: Mo'že → Móže. */
    fun latinAccented(marked: String): String = marked.replace(MARK, ACUTE)

    /**
     * Приводит ударения из ответа модели к нашему виду: апостроф после ударной гласной.
     * Понимает и á/é/…, и комбинируемые знаки. Лишнее убирает: не больше одной метки на слово,
     * только после гласной или r, без меток в односложных словах.
     */
    fun normalizeStress(text: String): String {
        val accented = mapOf('á' to "a'", 'à' to "a'", 'é' to "e'", 'è' to "e'", 'í' to "i'", 'ì' to "i'",
            'ó' to "o'", 'ò' to "o'", 'ú' to "u'", 'ù' to "u'", 'ŕ' to "r'",
            'Á' to "A'", 'À' to "A'", 'É' to "E'", 'È' to "E'", 'Í' to "I'", 'Ì' to "I'",
            'Ó' to "O'", 'Ò' to "O'", 'Ú' to "U'", 'Ù' to "U'")
        val sb = StringBuilder()
        for (ch in text) {
            when {
                ch in accented -> sb.append(accented[ch])
                ch == '\u0301' || ch == '\u0300' || ch == '\u030F' || ch == '\u0311' || ch == '’' || ch == '`' || ch == '´' -> sb.append(MARK)
                ch == '\u0304' -> {}
                else -> sb.append(ch)
            }
        }
        // Чистим по словам.
        return Regex("[\\p{L}']+").replace(sb.toString()) { m -> cleanWord(m.value) }
    }

    private fun cleanWord(w: String): String {
        val plainWord = w.replace(MARK.toString(), "")
        val syllables = plainWord.count { it in VOWELS }
        if (syllables <= 1 && !Regex("(?i)^[^aeiou]*r[^aeiou]").containsMatchIn(plainWord)) return plainWord
        // Слог держит гласная или r без гласных рядом (Srbija, brzo). В kartu ударение на r невозможно.
        fun nucleus(i: Int): Boolean = plainWord[i] in VOWELS || (plainWord[i] in "rR" &&
            plainWord.getOrNull(i - 1)?.let { it in VOWELS } != true && plainWord.getOrNull(i + 1)?.let { it in VOWELS } != true)
        var at = 0
        for (c in w) {
            if (c != MARK) { at++; continue }
            // Модель иногда ставит метку после согласной (kar'tu) — относим её к гласной того же слога.
            val i = (at - 1 downTo 0).firstOrNull { nucleus(it) } ?: continue
            // На последнем слоге сербского ударения не бывает: лучше без метки, чем с неверной.
            if ((i + 1 until plainWord.length).none { nucleus(it) }) continue
            return plainWord.substring(0, i + 1) + MARK + plainWord.substring(i + 1)
        }
        return plainWord
    }

    /** Латиница без пометок ударения. */
    fun plain(marked: String): String = marked.replace(MARK.toString(), "")

    /** Кириллица с чёрточкой над ударной гласной. */
    fun toCyrillic(marked: String): String {
        val sb = StringBuilder()
        val lower = marked.lowercase()
        var i = 0
        while (i < marked.length) {
            val ch = marked[i]
            if (ch == MARK) {
                sb.append(ACUTE); i++; continue
            }
            val two = if (i + 1 < marked.length) lower.substring(i, i + 2) else ""
            val upper = ch.isUpperCase()
            val nextUpper = i + 1 < marked.length && marked[i + 1].isUpperCase()
            val digraph = when (two) {
                "lj" -> "љ"
                "nj" -> "њ"
                "dž" -> "џ"
                else -> null
            }
            if (digraph != null && !isSplit(lower, i)) {
                sb.append(if (upper && nextUpper) digraph.uppercase() else if (upper) digraph.uppercase() else digraph)
                i += 2
                continue
            }
            val lc = ch.lowercaseChar()
            val mapped = single[lc]
            if (mapped == null) {
                sb.append(ch)
            } else {
                sb.append(if (upper) mapped.replaceFirstChar { it.uppercaseChar() } else mapped)
            }
            i++
        }
        return sb.toString()
    }

    private fun isSplit(lower: String, pos: Int): Boolean {
        // Ищем начало слова и проверяем, не из списка ли исключений.
        var start = pos
        while (start > 0 && lower[start - 1].isLetter()) start--
        val word = lower.substring(start).takeWhile { it.isLetter() }
        return splitDigraphs.any { word.startsWith(it) && pos - start == it.indexOfAny(charArrayOf('j', 'ž')) - 1 }
    }

    /** Кириллица → латиница (для ввода кириллицей и для текста от модели). */
    fun cyrToLat(text: String): String {
        val map = mapOf(
            'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'ђ' to "đ", 'е' to "e", 'ж' to "ž",
            'з' to "z", 'и' to "i", 'ј' to "j", 'к' to "k", 'л' to "l", 'љ' to "lj", 'м' to "m", 'н' to "n",
            'њ' to "nj", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'ћ' to "ć", 'у' to "u",
            'ф' to "f", 'х' to "h", 'ц' to "c", 'ч' to "č", 'џ' to "dž", 'ш' to "š",
            // русские буквы, если человек набрал с русской раскладки
            'й' to "j", 'ы' to "i", 'э' to "e", 'ю' to "ju", 'я' to "ja", 'ё' to "jo", 'щ' to "šč", 'ь' to "", 'ъ' to ""
        )
        val sb = StringBuilder()
        for (ch in text) {
            if (ch == ACUTE) continue
            val m = map[ch.lowercaseChar()]
            if (m == null) sb.append(ch)
            else sb.append(if (ch.isUpperCase()) m.replaceFirstChar { it.uppercaseChar() } else m)
        }
        return sb.toString()
    }

    /** Сравнение без учёта диакритики: č/ć→c, š→s, ž→z, đ→dj. */
    fun fold(s: String): String {
        val sb = StringBuilder()
        for (ch in s.lowercase()) {
            when (ch) {
                'č', 'ć' -> sb.append('c')
                'š' -> sb.append('s')
                'ž' -> sb.append('z')
                'đ' -> sb.append("dj")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}

/**
 * Словарь ударений, собранный из фраз курса. Нужен, чтобы ставить чёрточку
 * в ответах ИИ и переводчика только там, где ударение известно наверняка.
 */
class StressDictionary(markedPhrases: List<String>) {
    private val map = HashMap<String, String>()

    init {
        for (p in markedPhrases) {
            for (raw in p.split(Regex("[^\\p{L}']+"))) {
                if (raw.isBlank() || !raw.contains(Translit.MARK)) continue
                val key = Translit.plain(raw).lowercase()
                map.putIfAbsent(key, raw.lowercase())
            }
        }
    }

    /** Возвращает латиницу с пометками там, где слово известно. */
    fun mark(plainText: String): String {
        val out = StringBuilder()
        val word = StringBuilder()
        fun flush() {
            if (word.isEmpty()) return
            val w = word.toString()
            val known = map[w.lowercase()]
            if (known == null) out.append(w) else out.append(restoreCase(w, known))
            word.clear()
        }
        for (ch in plainText) {
            if (ch.isLetter()) word.append(ch) else { flush(); out.append(ch) }
        }
        flush()
        return out.toString()
    }

    private fun restoreCase(original: String, markedLower: String): String {
        if (original.isNotEmpty() && original[0].isUpperCase()) {
            return markedLower.replaceFirstChar { it.uppercaseChar() }
        }
        return markedLower
    }

    fun cyrillic(plainText: String): String = Translit.toCyrillic(mark(plainText))

    /** Слово известно курсу (ударение проверено)? */
    fun knows(word: String) = map.containsKey(Translit.plain(word).lowercase())

    /**
     * Объединяет ударения: где слово есть в курсе — берём проверенное ударение,
     * где нет — оставляем то, что поставила модель. Возвращает текст и признак «всё проверено».
     */
    fun merge(modelMarked: String): Pair<String, Boolean> {
        val norm = Translit.normalizeStress(modelMarked)
        var allKnown = true
        val out = Regex("[\\p{L}']+").replace(norm) { m ->
            val w = m.value
            val plain = Translit.plain(w)
            val known = map[plain.lowercase()]
            when {
                known != null -> restoreCase(plain, known)
                else -> {
                    if (plain.count { it in "aeiouAEIOU" } >= 2) allKnown = false
                    w
                }
            }
        }
        return out to allKnown
    }
}
