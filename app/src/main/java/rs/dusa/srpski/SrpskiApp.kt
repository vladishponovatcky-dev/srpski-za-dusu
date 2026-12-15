package rs.dusa.srpski

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import rs.dusa.srpski.ai.ModelManager
import rs.dusa.srpski.audio.Recorder
import rs.dusa.srpski.audio.SystemStt
import rs.dusa.srpski.audio.Tts
import rs.dusa.srpski.data.ContentRepository
import rs.dusa.srpski.data.ProgressStore

class SrpskiApp : Application() {
    lateinit var content: ContentRepository
    lateinit var progress: ProgressStore
    lateinit var tts: Tts
    lateinit var model: ModelManager
    val recorder = Recorder()
    lateinit var stt: SystemStt

    override fun onCreate() {
        super.onCreate()
        content = ContentRepository(this)
        progress = ProgressStore(this)
        tts = Tts(this).apply {
            normalRate = progress.data.settings.speechRate
            slowRate = progress.data.settings.slowRate
        }
        model = ModelManager(this) { progress.data.settings.useGpu }
        stt = SystemStt(this)
        // Если модель уже скачана — загружаем её в фоне, чтобы переводчик и собеседник отвечали сразу.
        model.warmUp()
    }
}

@Composable
fun app(): SrpskiApp = LocalContext.current.applicationContext as SrpskiApp
