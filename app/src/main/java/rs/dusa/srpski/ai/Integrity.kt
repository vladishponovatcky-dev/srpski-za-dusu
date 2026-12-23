package rs.dusa.srpski.ai

import java.io.InputStream
import java.security.MessageDigest

/**
 * Сверка файла модели с официальным. Файл запускается внутри приложения,
 * поэтому подменённый или битый до запуска не доходит.
 */
object Integrity {
    /** SHA-256 официального gemma-4-E4B-it.litertlm (Hugging Face, litert-community, ноябрь 2026). Позволяет сверить файл без интернета. */
    const val KNOWN = "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0"

    enum class Verdict { OK, CHANGED, UNKNOWN }

    /** [official] — отпечаток, который назвал сам сервер Hugging Face, или null, если до него не достучались. */
    fun verdict(actual: String, official: String?): Verdict = when {
        actual.equals(KNOWN, ignoreCase = true) -> Verdict.OK
        official == null -> Verdict.UNKNOWN
        actual.equals(official, ignoreCase = true) -> Verdict.OK
        else -> Verdict.CHANGED
    }

    /** Достаёт SHA-256 из заголовка X-Linked-ETag. Всё, что не похоже на отпечаток, — null. */
    fun fromHeader(value: String?): String? =
        value?.trim()?.removePrefix("W/")?.trim('"')?.lowercase()?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }

    fun hex(d: MessageDigest): String = d.digest().joinToString("") { "%02x".format(it) }

    fun sha256(input: InputStream, onBytes: (Long) -> Unit = {}): String {
        val d = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(1 shl 18)
        var done = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) return hex(d)
            d.update(buf, 0, n)
            done += n
            onBytes(done)
        }
    }
}
