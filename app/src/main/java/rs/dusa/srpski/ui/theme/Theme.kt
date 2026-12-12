package rs.dusa.srpski.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import rs.dusa.srpski.R

/**
 * Палитра «Ночной Белград»: тёмно-синий и золото.
 * Имена ролей остались прежними: Terra — главный акцент (золото), Moss — второй (синий),
 * Sage — светлые синие линии и подписи, Wrong — мягкий коралл для ошибок.
 */
object C {
    val Bg = Color(0xFF121826)
    val Surface = Color(0xFF1C2433)
    val Surface2 = Color(0xFF242E40)
    val Line = Color(0xFF2E3A50)
    val Ink = Color(0xFFEDE8DE)
    val Muted = Color(0xFFA7B0C0)
    val Muted2 = Color(0xFF8E98AA)
    val Terra = Color(0xFFD9A441)
    /** Текст и значки на золотом фоне. */
    val OnTerra = Color(0xFF1F1606)
    val TerraLight = Color(0xFFF0C46A)
    val TerraSoft = Color(0xFF3A3424)
    /** Ошибки и исправления — мягкий коралл, чтобы не путать с золотыми акцентами. */
    val TerraText = Color(0xFFF2A48F)
    val Wrong = Color(0xFF3A2630)
    val WrongStrong = Color(0xFFC0584E)
    val Moss = Color(0xFF2F4A6E)
    val Sage = Color(0xFF9FB7D9)
    val SageLight = Color(0xFFB9CBE6)
    val SageText = Color(0xFFCFDCF0)
    val Tint = Color(0xFF26334A)
    val Cream = Color(0xFFF4EEE3)
    val Highlight = Color(0xFFF4C9A8)
}

val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

/** Для сербской кириллицы с чёрточкой ударения — системный шрифт, он надёжно рисует комбинируемый знак. */
val CyrFont = FontFamily.SansSerif

private val typography = Typography(
    headlineLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = C.Ink),
    headlineMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = C.Ink),
    titleLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = C.Ink),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = C.Ink),
    bodyLarge = TextStyle(fontFamily = Nunito, fontSize = 16.sp, lineHeight = 22.sp, color = C.Ink),
    bodyMedium = TextStyle(fontFamily = Nunito, fontSize = 14.sp, lineHeight = 20.sp, color = C.Muted),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.5.sp, color = C.Muted),
    labelSmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
)

@Composable
fun SrpskiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Terra,
            onPrimary = C.OnTerra,
            secondary = C.Moss,
            onSecondary = Color.White,
            background = C.Bg,
            onBackground = C.Ink,
            surface = C.Surface,
            onSurface = C.Ink,
            surfaceVariant = C.Surface2,
            onSurfaceVariant = C.Muted,
            outline = C.Line,
            error = C.TerraText,
        ),
        typography = typography,
        content = content,
    )
}
