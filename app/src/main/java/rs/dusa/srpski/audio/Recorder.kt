package rs.dusa.srpski.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/** Запись голоса с микрофона в WAV 16 кГц моно — формат, который понимает модель. */
class Recorder {
    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level

    @Volatile private var stopRequested = false

    fun stop() { stopRequested = true }

    /** Пишет, пока не вызван [stop] или не прошло [maxSeconds]. Возвращает WAV или null. */
    @SuppressLint("MissingPermission")
    suspend fun record(maxSeconds: Int = 12): ByteArray? = withContext(Dispatchers.IO) {
        stopRequested = false
        val rate = 16000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, rate,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, rate)
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return@withContext null }
        val pcm = ByteArrayOutputStream()
        val buf = ShortArray(1600)
        rec.startRecording()
        try {
            val limit = rate * maxSeconds
            var total = 0
            while (isActive && !stopRequested && total < limit) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) continue
                total += n
                var sum = 0.0
                val bb = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until n) { val s = buf[i]; sum += s * s.toDouble(); bb.putShort(s) }
                pcm.write(bb.array())
                _level.value = (sqrt(sum / n) / 6000.0).coerceIn(0.0, 1.0).toFloat()
            }
        } finally {
            runCatching { rec.stop() }
            rec.release()
            _level.value = 0f
        }
        val data = pcm.toByteArray()
        if (data.size < rate / 2) null else wav(data, rate)
    }

    private fun wav(pcm: ByteArray, rate: Int): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray()); header.putInt(36 + pcm.size); header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray()); header.putInt(16); header.putShort(1); header.putShort(1)
        header.putInt(rate); header.putInt(rate * 2); header.putShort(2); header.putShort(16)
        header.put("data".toByteArray()); header.putInt(pcm.size)
        return header.array() + pcm
    }
}
