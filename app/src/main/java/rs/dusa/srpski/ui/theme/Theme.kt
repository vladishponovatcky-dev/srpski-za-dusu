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

/** Палитра «тёмная земля»: шалфей, песок, терракота. */
object C {
    val Bg = Color(0xFF1C201D)
    val Surface = Color(0xFF282D29)
    val Surface2 = Color(0xFF323832)
    val Line = Color(0xFF3A403B)
    val Ink = Color(0xFFECE5D9)
    val Muted = Color(0xFFB3AA9D)
    val Muted2 = Color(0xFFA69D90)
    val Terra = Color(0xFFA65A44)
    val TerraLight = Color(0xFFE0A081)
    val TerraSoft = Color(0xFF3A2E28)
    val TerraText = Color(0xFFE8A88C)
    val Moss = Color(0xFF4E5B44)
    val Sage = Color(0xFF9DB08A)
    val SageLight = Color(0xFFB7C7A6)
    val SageText = Color(0xFFCFDCC0)
    val Tint = Color(0xFF34402F)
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
            onPrimary = Color.White,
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
