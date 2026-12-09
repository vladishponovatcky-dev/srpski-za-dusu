package rs.dusa.srpski.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import rs.dusa.srpski.ui.theme.C

private val Peach = Color(0xFFE0A081)
private val Clay = Color(0xFFC4856A)
private val Sand = Color(0xFFE6D2C3)
private val SageDeep = Color(0xFF7A8C6E)
private val Skin = Color(0xFFF2E3D5)
private val Dark = Color(0xFF2F2A26)

/** Простые «взрослые мультяшные» иллюстрации тем, нарисованные кодом (сетка 36×36). */
@Composable
fun UnitIcon(icon: String, size: Int = 40) {
    Canvas(Modifier.size(size.dp)) {
        val u = this.size.width / 36f
        when (icon) {
            "wave" -> { // два облачка разговора
                rr(4f, 6f, 20f, 14f, 5f, Sand, u)
                tri(8f, 20f, 8f, 26f, 14f, 20f, Sand, u)
                rr(14f, 14f, 18f, 12f, 5f, Clay, u)
                tri(28f, 26f, 28f, 31f, 23f, 26f, Clay, u)
                dot(10f, 13f, 1.5f, Dark, u); dot(14f, 13f, 1.5f, Dark, u); dot(18f, 13f, 1.5f, Dark, u)
            }
            "cafe" -> {
                cup(u)
            }
            "shop" -> { // корзинка с яблоком
                dot(18f, 12f, 5f, Clay, u)
                rr(7f, 16f, 22f, 14f, 3f, Sand, u)
                line(9f, 16f, 14f, 8f, Peach, 2.5f, u); line(27f, 16f, 22f, 8f, Peach, 2.5f, u)
                line(12f, 20f, 12f, 27f, Clay, 1.5f, u); line(18f, 20f, 18f, 27f, Clay, 1.5f, u); line(24f, 20f, 24f, 27f, Clay, 1.5f, u)
            }
            "bus" -> {
                rr(5f, 7f, 26f, 20f, 4f, SageDeep, u)
                rr(8f, 10f, 9f, 7f, 1.5f, Skin, u); rr(19f, 10f, 9f, 7f, 1.5f, Skin, u)
                dot(11f, 28f, 3f, Dark, u); dot(25f, 28f, 3f, Dark, u)
                rr(5f, 21f, 26f, 2f, 1f, Peach, u)
            }
            "clock" -> {
                dot(18f, 18f, 13f, Sand, u)
                dot(18f, 18f, 10f, Skin, u)
                line(18f, 18f, 18f, 11f, Dark, 2.5f, u); line(18f, 18f, 23f, 20f, Clay, 2.5f, u)
            }
            "health" -> {
                rr(6f, 9f, 24f, 20f, 4f, Skin, u)
                rr(15f, 12f, 6f, 14f, 1.5f, Clay, u); rr(11f, 16f, 14f, 6f, 1.5f, Clay, u)
                rr(13f, 6f, 10f, 4f, 2f, SageDeep, u)
            }
            "helmet" -> {
                arc(u)
                rr(4f, 18f, 28f, 4f, 2f, C.Terra, u)
                rr(16f, 8f, 4f, 10f, 2f, Clay, u)
            }
            "tools" -> {
                line(9f, 27f, 23f, 13f, Sand, 3.5f, u)
                rr(19f, 6f, 10f, 6f, 2f, SageDeep, u)
                line(27f, 27f, 14f, 14f, Peach, 3f, u)
                dot(12f, 12f, 3.5f, Clay, u)
            }
            "docs" -> {
                rr(8f, 4f, 20f, 28f, 3f, C.Tint, u)
                line(12f, 11f, 24f, 11f, C.SageLight, 2f, u); line(12f, 16f, 24f, 16f, C.SageLight, 2f, u); line(12f, 21f, 19f, 21f, C.SageLight, 2f, u)
                dot(25f, 27f, 5f, SageDeep, u)
                line(23f, 27f, 24.5f, 28.5f, Skin, 1.5f, u); line(24.5f, 28.5f, 27.5f, 25f, Skin, 1.5f, u)
            }
            "slang" -> {
                rr(5f, 8f, 20f, 14f, 4f, Sand, u)
                tri(9f, 22f, 9f, 27f, 15f, 22f, Sand, u)
                rr(14f, 14f, 17f, 12f, 4f, C.Terra, u)
                tri(26f, 26f, 26f, 31f, 21f, 26f, C.Terra, u)
                line(18f, 20f, 27f, 20f, Skin, 2f, u)
            }
            else -> {
                dot(18f, 18f, 13f, C.Tint, u)
                line(18f, 11f, 18f, 25f, C.SageLight, 2.5f, u); line(11f, 18f, 25f, 18f, C.SageLight, 2.5f, u)
            }
        }
    }
}

private fun DrawScope.rr(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, u: Float) =
    drawRoundRect(c, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u, r * u))

private fun DrawScope.dot(x: Float, y: Float, r: Float, c: Color, u: Float) =
    drawCircle(c, r * u, Offset(x * u, y * u))

private fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color, w: Float, u: Float) =
    drawLine(c, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), w * u, StrokeCap.Round)

private fun DrawScope.tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, c: Color, u: Float) {
    val p = Path().apply { moveTo(x1 * u, y1 * u); lineTo(x2 * u, y2 * u); lineTo(x3 * u, y3 * u); close() }
    drawPath(p, c)
}

private fun DrawScope.arc(u: Float) {
    drawArc(Peach, 180f, 180f, true, Offset(6f * u, 6f * u), Size(24f * u, 24f * u))
}

private fun DrawScope.cup(u: Float) {
    val body = Path().apply {
        moveTo(7f * u, 12f * u); lineTo(27f * u, 12f * u); lineTo(25f * u, 28f * u)
        quadraticTo(24.5f * u, 31f * u, 21f * u, 31f * u); lineTo(13f * u, 31f * u)
        quadraticTo(9.5f * u, 31f * u, 9f * u, 28f * u); close()
    }
    drawPath(body, Skin)
    drawArc(Skin, -90f, 180f, false, Offset(23f * u, 15f * u), Size(9f * u, 9f * u), style = Stroke(2.5f * u))
    line(13f, 9f, 13f, 4f, Sand, 1.8f, u); line(18f, 9f, 18f, 4f, Sand, 1.8f, u); line(23f, 9f, 23f, 4f, Sand, 1.8f, u)
    dot(14.5f, 19f, 1.4f, Dark, u); dot(19.5f, 19f, 1.4f, Dark, u)
    drawArc(Dark, 20f, 140f, false, Offset(14.5f * u, 20f * u), Size(5f * u, 4f * u), style = Stroke(1.4f * u, cap = StrokeCap.Round))
}
