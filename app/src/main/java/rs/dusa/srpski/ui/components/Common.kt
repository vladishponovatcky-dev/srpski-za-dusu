package rs.dusa.srpski.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import rs.dusa.srpski.app
import rs.dusa.srpski.data.Translit
import rs.dusa.srpski.ui.theme.C
import rs.dusa.srpski.ui.theme.CyrFont

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = C.Surface,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Фраза в формате курса: латиница → кириллица с ударением → перевод. */
@Composable
fun PhraseBlock(
    sr: String,
    ru: String,
    big: Boolean = true,
    showCyr: Boolean = app().progress.state.value.settings.showCyrillic,
    showRu: Boolean = true,
    cyrOverride: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            Translit.plain(sr),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (big) 24.sp else 18.sp, lineHeight = if (big) 30.sp else 24.sp),
        )
        if (showCyr) {
            Text(
                cyrOverride ?: Translit.toCyrillic(sr),
                fontFamily = CyrFont,
                fontSize = if (big) 20.sp else 16.sp,
                lineHeight = if (big) 28.sp else 22.sp,
                color = C.SageLight,
            )
        }
        if (showRu && ru.isNotBlank()) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.Line))
            Text(ru, style = MaterialTheme.typography.bodyLarge.copy(color = C.Muted))
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = C.Terra,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = if (color.luminance() > 0.4f) C.OnTerra else Color.White, disabledContainerColor = C.Surface2, disabledContentColor = C.Muted2),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, C.Sage),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = C.SageLight),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Кнопки «Слушать» и «Медленно». */
@Composable
fun ListenRow(sr: String, modifier: Modifier = Modifier) {
    val tts = app().tts
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton("Слушать", { tts.speak(sr) }, Modifier.weight(1f), color = C.Moss, icon = Icons.Filled.PlayArrow)
        SecondaryButton("Медленно", { tts.speak(sr, slow = true) }, Modifier.weight(1f), icon = Icons.Filled.SlowMotionVideo)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit, color: Color = C.Surface, tint: Color = C.Ink, size: Int = 44) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(size.dp).clip(CircleShape).background(color),
    ) { Icon(icon, contentDescription = label, tint = tint) }
}

@Composable
fun Track(fraction: Float, modifier: Modifier = Modifier, color: Color = C.Sage, height: Int = 8) {
    Box(modifier.height(height.dp).clip(RoundedCornerShape(height.dp)).background(C.Line)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height.dp).clip(RoundedCornerShape(height.dp)).background(color))
    }
}

/** Верхняя строка урока: закрыть, прогресс, счётчик. */
@Composable
fun StepTopBar(fraction: Float, label: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundIconButton(Icons.Filled.Close, "Закрыть", onClose)
        Track(fraction, Modifier.weight(1f))
        Text(label, style = MaterialTheme.typography.titleMedium.copy(color = C.Muted, fontSize = 14.sp))
    }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) C.Moss else C.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = if (selected) Color.White else C.Ink, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold))
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
}

/** Считает время занятий, пока экран открыт и приложение на переднем плане. */
@Composable
fun TrackStudyTime() {
    val store = app().progress
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5000)
                store.addStudySeconds(5)
            }
        }
    }
}
