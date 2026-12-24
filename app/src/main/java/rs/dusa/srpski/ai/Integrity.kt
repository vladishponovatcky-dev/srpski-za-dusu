package rs.dusa.srpski.ai

import java.io.InputStream
import java.security.MessageDigest

/**
 * Сверка файла модели с официальным. Файл запускается внутри приложения,
 * поэтому подменённый или битый до запуска не доходит.
 */
object Integrity {
    /**
     * Файл, с которым проверен движок в app/build.gradle.kts (LiteRT-LM 0.20.1), и прошлая версия того же файла.
     * Авторы модели 14 декабря 2026 заменили файл по той же ссылке, старый движок 0.18.1 его не открывал.
     * Поэтому ссылка, размер, отпечаток и версия движка меняются только вместе, после «Проверка ИИ-модели» в Actions.
     */
    const val REVISION = "80a37bb066c198b9464c839124b8541c33d5463f"
    const val BYTES = 3_486_040_064L
    const val SHA = "5fe10535721076d52470ace26f54952b1648fbbaf5e56f707e5432a74dc5bd1d"

    const val OLD_BYTES = 3_659_530_240L
    const val OLD_SHA = "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0"

    /** Подходит ли файл по размеру: недокачанный или чужой отсеиваем сразу, без долгой сверки. */
    fun fullSize(length: Long): Boolean = length == BYTES || length == OLD_BYTES

    /** Официальный ли это файл. */
    fun official(sha: String): Boolean = sha.equals(SHA, ignoreCase = true) || sha.equals(OLD_SHA, ignoreCase = true)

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
