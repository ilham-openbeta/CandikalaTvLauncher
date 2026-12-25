package id.web.ilham.tvlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Sky for a part of the day; [glow] is the sun or moon position as screen fractions. */
enum class Sky(val colors: List<Color>, val ink: Color, val glow: Offset, val glowColor: Color) {
    DAWN(
        listOf(Color(0xFF111B3C), Color(0xFF33356B), Color(0xFF7A4E7E), Color(0xFFD9777A), Color(0xFFF7B578)),
        Color(0xFF0D0A14), Offset(0.62f, 0.90f), Color(0xFFFFD2A1),
    ),
    MORNING(
        listOf(Color(0xFF14487A), Color(0xFF2A6FA8), Color(0xFF4F98C4), Color(0xFF8CC0D6), Color(0xFFF2D7A0)),
        Color(0xFF0C241F), Offset(0.68f, 0.42f), Color(0xFFFFF1C4),
    ),
    DAY(
        listOf(Color(0xFF0B3C78), Color(0xFF125A9E), Color(0xFF2479B8), Color(0xFF4A9CCB), Color(0xFF93C7DC)),
        Color(0xFF082019), Offset(0.60f, 0.14f), Color(0xFFFFFBE8),
    ),
    SUNSET(
        listOf(Color(0xFF2E1E40), Color(0xFF6E2C55), Color(0xFFC4484A), Color(0xFFEE6B2F), Color(0xFFFFB321)),
        Color(0xFF12070A), Offset(0.66f, 0.88f), Color(0xFFFFD36B),
    ),
    NIGHT(
        listOf(Color(0xFF03040A), Color(0xFF080D1C), Color(0xFF101A36), Color(0xFF1B2850), Color(0xFF2E3A66)),
        Color(0xFF010205), Offset(0.60f, 0.17f), Color(0xFFE8EEFF),
    );

    companion object {
        fun at(time: LocalTime, prayers: Map<Prayer, LocalTime>): Sky = when {
            time < prayers.getValue(Prayer.SUBUH) || time >= prayers.getValue(Prayer.ISYA) -> NIGHT
            time < LocalTime.of(6, 30) -> DAWN
            time < LocalTime.of(10, 0) -> MORNING
            time < prayers.getValue(Prayer.ASHAR) -> DAY
            else -> SUNSET
        }
    }
}

/** A sky gradient with palm silhouettes, drawn in code so no photo is shipped. */
@Composable
fun Wallpaper(sky: Sky) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(sky.colors))
        val random = Random(7)
        if (sky == Sky.NIGHT) {
            repeat(140) {
                val star = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height * 0.75f)
                drawCircle(Color.White.copy(alpha = 0.25f + random.nextFloat() * 0.6f), 0.8f + random.nextFloat() * 1.4f, star)
            }
        }
        val glow = Offset(size.width * sky.glow.x, size.height * sky.glow.y)
        val radius = size.height * 0.04f
        drawCircle(Brush.radialGradient(listOf(sky.glowColor.copy(alpha = 0.45f), Color.Transparent), glow, radius * 4), radius * 4, glow)
        drawCircle(sky.glowColor, radius, glow)
        val ink = sky.ink
        // Tree line.
        var x = 0f
        while (x < size.width) {
            val r = size.height * (0.025f + random.nextFloat() * 0.045f)
            drawCircle(ink, r, Offset(x, size.height - r * 0.3f))
            x += r * 0.8f
        }
        palm(0.78f, 0.96f, 0.65f, 0.25f, 0.13f, ink)
        palm(0.82f, 0.98f, 0.80f, 0.68f, 0.07f, ink)
        palm(0.40f, 0.99f, 0.43f, 0.73f, 0.07f, ink)
        palm(0.06f, 0.99f, 0.03f, 0.63f, 0.08f, ink)
        palm(0.93f, 0.99f, 0.95f, 0.78f, 0.06f, ink)
    }
}

/** Positions are fractions of the screen; [leaf] is the frond length as a fraction of the height. */
private fun DrawScope.palm(baseX: Float, baseY: Float, topX: Float, topY: Float, leaf: Float, ink: Color) {
    val base = Offset(size.width * baseX, size.height * baseY)
    val top = Offset(size.width * topX, size.height * topY)
    val length = size.height * leaf
    val trunk = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(base.x, (base.y + top.y) / 2, top.x, top.y)
    }
    drawPath(trunk, ink, style = Stroke(length * 0.09f, cap = StrokeCap.Round))
    for (i in 0 until 9) {
        val angle = Math.toRadians(-200.0 + i * 27.5)
        val end = top + Offset((cos(angle) * length).toFloat(), (sin(angle) * length * 0.6 + length * 0.35).toFloat())
        val bend = top + Offset((cos(angle) * length * 0.6).toFloat(), (sin(angle) * length * 0.75).toFloat())
        val frond = Path().apply {
            moveTo(top.x, top.y)
            quadraticTo(bend.x, bend.y - length * 0.12f, end.x, end.y)
            quadraticTo(bend.x, bend.y + length * 0.16f, top.x, top.y)
        }
        drawPath(frond, ink)
    }
}
