package id.web.ilham.tvlauncher

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.*

/** What the home screen can have behind it. All but [PICTURE] are animated scenes drawn in code. */
enum class Scene(val label: Int) {
    HILLS(R.string.scene_hills),
    DESERT(R.string.scene_desert),
    FOREST(R.string.scene_forest),
    WATERFALL(R.string.scene_waterfall),
    LAKE(R.string.scene_lake),
    MOUNTAIN(R.string.scene_mountain),
    CANYON(R.string.scene_canyon),
    SEA(R.string.scene_sea),
    FIELDS(R.string.scene_fields),
    CITY(R.string.scene_city),
    PAPER(R.string.scene_paper),
    PIXEL(R.string.scene_pixel),
    CHALK(R.string.scene_chalk),
    PICTURE(R.string.scene_picture),
}

/** Everything a scene needs to draw one frame. */
class Frame(val state: SkyState, val t: Float, val wind: Float, val wet: Boolean) {
    /** A thing keeps its own colour by day and sinks toward the night ink after dark. */
    fun tint(color: Color) = lerp(color, state.ink, state.darkness * 0.6f)

    /** Distant things take on some of the sky's colour. */
    fun far(color: Color, haze: Float = 0.35f) = lerp(tint(color), state.colors.last(), haze)

    /** Water shows the lower sky. */
    val water get() = lerp(state.colors[2], Color(0xFF12456B), 0.45f)
}

fun DrawScope.scenery(scene: Scene, f: Frame) = when (scene) {
    Scene.DESERT -> desert(f)
    Scene.FOREST -> forest(f)
    Scene.WATERFALL -> waterfall(f)
    Scene.LAKE -> lake(f)
    Scene.MOUNTAIN -> mountain(f)
    Scene.CANYON -> canyon(f)
    Scene.SEA -> sea(f)
    Scene.FIELDS -> fields(f)
    Scene.CITY -> city(f)
    Scene.HILLS, Scene.PICTURE -> hills(f)
    // Drawn whole in Styles.kt.
    Scene.PAPER, Scene.PIXEL, Scene.CHALK -> Unit
}

/** A repeatable value from 0 to 1, so scenery stays put between frames without storing it. */
internal fun noise(i: Int, salt: Int) = (sin(i * 12.9898f + salt * 78.233f) * 43758.547f).let { it - floor(it) }

/** A filled shape through points given as fractions of the screen, closed along the bottom. */
private fun DrawScope.land(color: Color, vararg points: Float): Path {
    val path = Path().apply {
        moveTo(points[0] * size.width, size.height)
        for (i in points.indices step 2) lineTo(points[i] * size.width, points[i + 1] * size.height)
        lineTo(points[points.size - 2] * size.width, size.height)
        close()
    }
    drawPath(path, color)
    return path
}

private fun DrawScope.shape(color: Color, vararg points: Float) {
    val path = Path().apply {
        moveTo(points[0], points[1])
        for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.pine(x: Float, y: Float, s: Float, color: Color, sway: Float) {
    drawRect(lerp(color, Color.Black, 0.45f), Offset(x - s * 0.05f, y - s * 0.2f), Size(s * 0.1f, s * 0.2f))
    for (tier in 0 until 3) {
        val bottom = y - s * (0.15f + tier * 0.24f)
        val half = s * (0.32f - tier * 0.07f)
        shape(color, x - half, bottom, x + sway * (tier + 1) / 3f, bottom - s * 0.4f, x + half, bottom)
    }
}

/** A row of pines standing on a gently waving line. */
private fun DrawScope.pines(f: Frame, count: Int, level: Float, height: Float, color: Color, salt: Int) {
    for (i in 0 until count) {
        val x = (i + noise(i, salt)) / count * size.width
        val y = size.height * (level + 0.015f * sin(i * 0.7f + salt))
        val s = size.height * height * (0.7f + 0.6f * noise(i, salt + 1))
        pine(x, y, s, color, sin(f.t * 0.9f * f.wind + i) * s * 0.015f * f.wind)
    }
}

/** Ripples that drift sideways, and the sun or moon broken up on the surface. */
private fun DrawScope.shimmer(f: Frame, top: Float, bottom: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 90) {
        val depth = noise(i, 3)
        val y = h * (top + (bottom - top) * depth)
        val length = w * (0.008f + depth * 0.03f)
        val x = ((noise(i, 4) + f.t * 0.006f * (1f + depth) * if (i % 2 == 0) 1 else -1).mod(1f)) * w
        val glint = 0.10f + 0.12f * max(0f, sin(f.t * 1.4f + i))
        drawLine(Color.White.copy(alpha = glint * (1f - f.state.darkness * 0.5f)), Offset(x, y), Offset(x + length, y), 2f, StrokeCap.Round)
    }
    val body = f.state.sun ?: f.state.moon ?: return
    val at = w * (0.04f + 0.92f * body)
    val color = if (f.state.sun != null) Color(0xFFFFE7A8) else Color(0xFFE8EEFF)
    for (i in 0 until 14) {
        val y = h * (top + 0.008f + (bottom - top - 0.01f) * i / 14f)
        val length = w * (0.012f + i * 0.004f) * (0.7f + 0.3f * sin(f.t * 2f + i * 1.3f))
        val shift = sin(f.t * 1.1f + i) * w * 0.006f
        drawLine(color.copy(alpha = 0.45f - i * 0.022f), Offset(at - length / 2 + shift, y), Offset(at + length / 2 + shift, y), 3f, StrokeCap.Round)
    }
}

private fun DrawScope.boat(x: Float, y: Float, s: Float, f: Frame) {
    val bob = sin(f.t * 1.1f) * s * 0.08f
    shape(f.tint(Color(0xFF7A3E2B)), x - s, y + bob, x + s, y + bob, x + s * 0.65f, y + s * 0.35f + bob, x - s * 0.7f, y + s * 0.35f + bob)
    drawLine(f.tint(Color(0xFF4A2A1A)), Offset(x, y + bob), Offset(x, y - s * 1.7f + bob), s * 0.07f)
    shape(f.tint(Color(0xFFF4F1E8)), x + s * 0.08f, y - s * 1.65f + bob, x + s * 0.95f, y - s * 0.2f + bob, x + s * 0.08f, y - s * 0.2f + bob)
    shape(f.tint(Color(0xFFE5704B)), x - s * 0.08f, y - s * 1.45f + bob, x - s * 0.7f, y - s * 0.2f + bob, x - s * 0.08f, y - s * 0.2f + bob)
}

private fun DrawScope.ground(f: Frame, color: Color, top: Float = 0.978f) =
    drawRect(f.tint(color), Offset(0f, size.height * top), Size(size.width, size.height * (1f - top)))

private fun DrawScope.hills(f: Frame) {
    val w = size.width
    val h = size.height
    hill(0.80f, 0.045f, 1.3f, 0.4f, f.far(Color(0xFF5B7FA6)))
    hill(0.855f, 0.040f, 2.1f, 2.2f, f.tint(Color(0xFF3E7C62)))
    hill(0.915f, 0.022f, 2.9f, 4.1f, f.tint(Color(0xFF6FA546)))
    val wood = f.tint(Color(0xFF8B5A2B))
    val green = f.tint(Color(0xFF2E9E4F))
    palm(0.78f, 0.96f, 0.65f, 0.25f, 0.13f, wood, green, f.t, f.wind, 0f)
    palm(0.82f, 0.98f, 0.80f, 0.68f, 0.07f, wood, green, f.t, f.wind, 1.3f)
    palm(0.40f, 0.99f, 0.43f, 0.73f, 0.07f, wood, green, f.t, f.wind, 2.1f)
    palm(0.06f, 0.99f, 0.03f, 0.63f, 0.08f, wood, green, f.t, f.wind, 3.4f)
    palm(0.93f, 0.99f, 0.95f, 0.78f, 0.06f, wood, green, f.t, f.wind, 4.2f)
    // Far bushes, then the animals, then the ground in front of their feet.
    for (i in 0 until 90) {
        val r = h * (0.018f + noise(i, 1) * 0.03f)
        val sway = sin(f.t * 0.9f * f.wind + noise(i, 2) * 6f) * r * 0.08f * f.wind
        val leaves = if (noise(i, 2) < 0.5f) Color(0xFF1F6B3A) else Color(0xFF2F8548)
        drawCircle(f.tint(leaves), r, Offset(i / 89f * w + sway, h * 0.985f - r * 0.3f))
    }
    val floor = h * 0.945f
    deer(crossing(f.t, 75f, 0f), floor, h * 0.055f, f.t, f.tint(Color(0xFFC68642)))
    cat(crossing(f.t, 52f, 0.55f), floor + h * 0.012f, h * 0.03f, f.t, f.tint(Color(0xFFF39C34)))
    if (f.state.darkness < 0.5f) ducks(crossing(f.t, 95f, 0.3f), floor + h * 0.018f, h * 0.017f, f.t, f.tint(Color(0xFFFFE066)), f.tint(Color(0xFFFF8C1A)))
    ground(f, Color(0xFF5A3B24))
    if (f.state.darkness > 0.6f && !f.wet) fireflies(f.t)
}

private fun DrawScope.desert(f: Frame) {
    val w = size.width
    val h = size.height
    // Pyramids on the horizon.
    for ((x, s) in listOf(0.27f to 0.17f, 0.37f to 0.12f, 0.19f to 0.08f)) {
        val base = h * 0.82f
        val tall = h * s
        shape(f.far(Color(0xFFD9A55B)), x * w - tall, base, x * w, base - tall, x * w + tall, base)
        shape(f.far(Color(0xFFA87336)), x * w, base - tall, x * w + tall, base, x * w + tall * 0.25f, base)
    }
    hill(0.80f, 0.030f, 1.1f, 1.0f, f.far(Color(0xFFD99A55), 0.2f))
    hill(0.865f, 0.038f, 1.5f, 3.6f, f.tint(Color(0xFFE0A35A)))
    val caravan = crossing(f.t, 110f, 0.2f)
    for (i in 0 until 3) camel(caravan - i * h * 0.13f, h * 0.905f, h * 0.045f, f.t + i, f.tint(Color(0xFF7A4A24)))
    hill(0.93f, 0.020f, 2.2f, 0.8f, f.tint(Color(0xFFC98A45)))
    for ((x, s) in listOf(0.05f to 0.20f, 0.11f to 0.11f, 0.83f to 0.13f, 0.95f to 0.22f)) cactus(x * w, h * 0.975f, h * s, f.tint(Color(0xFF3F7D45)))
    ground(f, Color(0xFFA96B30))
}

private fun DrawScope.camel(x: Float, y: Float, s: Float, t: Float, ink: Color) {
    for ((i, hip) in listOf(-0.5f, -0.3f, 0.35f, 0.55f).withIndex()) {
        val swing = sin(t * 3f + if (i % 2 == 0) 0f else PI.toFloat()) * s * 0.18f
        drawLine(ink, Offset(x + hip * s, y - s * 0.7f), Offset(x + hip * s + swing, y), s * 0.09f, StrokeCap.Round)
    }
    drawOval(ink, Offset(x - s * 0.7f, y - s * 1.15f), Size(s * 1.4f, s * 0.6f))
    drawOval(ink, Offset(x - s * 0.35f, y - s * 1.45f), Size(s * 0.65f, s * 0.6f))
    drawLine(ink, Offset(x + s * 0.55f, y - s * 0.85f), Offset(x + s * 0.95f, y - s * 1.55f), s * 0.18f, StrokeCap.Round)
    drawOval(ink, Offset(x + s * 0.85f, y - s * 1.72f), Size(s * 0.42f, s * 0.24f))
}

private fun DrawScope.cactus(x: Float, y: Float, s: Float, green: Color) {
    val thick = s * 0.16f
    drawLine(green, Offset(x, y), Offset(x, y - s), thick, StrokeCap.Round)
    for ((side, level) in listOf(-1f to 0.45f, 1f to 0.62f)) {
        val arm = x + side * s * 0.24f
        drawLine(green, Offset(x, y - s * level), Offset(arm, y - s * level), thick * 0.7f, StrokeCap.Round)
        drawLine(green, Offset(arm, y - s * level), Offset(arm, y - s * (level + 0.24f)), thick * 0.7f, StrokeCap.Round)
    }
}

private fun DrawScope.forest(f: Frame) {
    val h = size.height
    hill(0.76f, 0.040f, 1.4f, 2.0f, f.far(Color(0xFF2F5A55), 0.4f))
    pines(f, 48, 0.79f, 0.10f, f.far(Color(0xFF2F6B52), 0.3f), 11)
    hill(0.83f, 0.028f, 2.0f, 0.3f, f.tint(Color(0xFF2C6044)))
    pines(f, 34, 0.875f, 0.14f, f.tint(Color(0xFF23603B)), 23)
    hill(0.90f, 0.020f, 2.6f, 3.0f, f.tint(Color(0xFF2F6E3A)))
    deer(crossing(f.t, 80f, 0.1f), h * 0.945f, h * 0.055f, f.t, f.tint(Color(0xFFC68642)))
    deer(crossing(f.t, 80f, 0.06f), h * 0.95f, h * 0.038f, f.t, f.tint(Color(0xFFD99A55)))
    pines(f, 9, 0.99f, 0.27f, f.tint(Color(0xFF174D2E)), 37)
    ground(f, Color(0xFF3A2A1C), 0.975f)
    if (f.state.darkness > 0.5f && !f.wet) fireflies(f.t)
}

private fun DrawScope.waterfall(f: Frame) {
    val w = size.width
    val h = size.height
    hill(0.74f, 0.050f, 1.2f, 0.9f, f.far(Color(0xFF4E7A8C), 0.4f))
    // Cliffs on both sides of the fall.
    val rock = f.tint(Color(0xFF4A413B))
    val moss = f.tint(Color(0xFF3C7A45))
    mesa(rock, 0f, 0.60f, 0.08f, 0.57f, 0.16f, 0.64f, 0.24f, 0.60f, 0.285f, 0.61f, 0.30f, 0.97f)
    mesa(rock, 0.345f, 0.97f, 0.36f, 0.61f, 0.43f, 0.59f, 0.50f, 0.70f, 0.62f, 0.76f, 0.76f, 0.88f)
    pines(f, 22, 0.90f, 0.09f, moss, 5)
    for (i in 0 until 60) {
        val x = if (i < 30) noise(i, 6) * 0.27f else 0.37f + noise(i, 6) * 0.11f
        drawCircle(moss, h * (0.008f + noise(i, 7) * 0.016f), Offset(x * w, h * (0.60f + noise(i, 8) * 0.06f)))
    }
    // The falling water spreads as it drops, with brighter threads sliding down it.
    val left = w * 0.272f
    val span = w * 0.103f
    val spray = lerp(f.water, Color(0xFFDDF2FF), 0.65f - f.state.darkness * 0.35f)
    shape(spray, w * 0.287f, h * 0.608f, w * 0.358f, h * 0.608f, left + span, h * 0.908f, left, h * 0.908f)
    for (i in 0 until 80) {
        val across = noise(i, 9)
        val down = (noise(i, 10) + f.t * (0.55f + noise(i, 11) * 0.35f)) % 1f
        val x = w * (0.287f + across * 0.071f) + (across - 0.5f) * w * 0.032f * down
        val top = h * (0.608f + down * 0.27f)
        drawLine(Color.White.copy(alpha = 0.65f - f.state.darkness * 0.3f), Offset(x, top), Offset(x, top + h * 0.03f), 3f, StrokeCap.Round)
    }
    drawOval(Color.White.copy(alpha = 0.35f), Offset(w * 0.281f, h * 0.600f), Size(w * 0.083f, h * 0.022f))
    drawOval(lerp(f.water, Color(0xFF1E6E9E), 0.6f), Offset(w * 0.13f, h * 0.885f), Size(w * 0.40f, h * 0.11f))
    for (i in 0 until 26) {
        val phase = (f.t * 0.6f + noise(i, 12)) % 1f
        val x = left + noise(i, 13) * span + (noise(i, 14) - 0.5f) * phase * w * 0.07f
        drawCircle(Color.White.copy(alpha = (1f - phase) * 0.35f), h * (0.008f + phase * 0.022f), Offset(x, h * (0.905f - phase * 0.04f)))
    }
    for (i in 0 until 3) {
        val phase = (f.t * 0.25f + i / 3f) % 1f
        val rw = w * (0.06f + phase * 0.22f)
        drawOval(Color.White.copy(alpha = (1f - phase) * 0.35f), Offset(w * 0.323f - rw / 2, h * 0.925f - rw * 0.07f), Size(rw, rw * 0.14f), style = Stroke(2f))
    }
    hill(0.975f, 0.012f, 3.0f, 1.0f, f.tint(Color(0xFF2F6B3A)))
}

private fun DrawScope.lake(f: Frame) {
    val w = size.width
    val h = size.height
    land(f.far(Color(0xFF4D6A8F), 0.45f), 0f, 0.70f, 0.12f, 0.58f, 0.24f, 0.69f, 0.40f, 0.55f, 0.55f, 0.70f, 0.70f, 0.60f, 0.86f, 0.71f, 1f, 0.62f)
    hill(0.745f, 0.014f, 2.4f, 1.0f, f.far(Color(0xFF2F6B4A), 0.2f))
    pines(f, 60, 0.755f, 0.055f, f.tint(Color(0xFF245C40)), 41)
    drawRect(Brush.verticalGradient(listOf(lerp(f.water, f.state.colors.last(), 0.3f), f.water), h * 0.755f, h), Offset(0f, h * 0.755f), Size(w, h * 0.245f))
    shimmer(f, 0.76f, 0.95f)
    boat(crossing(f.t, 140f, 0.4f), h * 0.83f, h * 0.035f, f)
    if (f.state.darkness < 0.5f) ducks(crossing(f.t, 90f, 0.1f), h * 0.915f, h * 0.017f, f.t, f.tint(Color(0xFFFFE066)), f.tint(Color(0xFFFF8C1A)))
    // Reeds at both edges.
    for (i in 0 until 56) {
        val x = (if (i < 28) noise(i, 15) * 0.13f else 0.87f + noise(i, 15) * 0.13f) * w
        val tall = h * (0.06f + noise(i, 16) * 0.09f)
        val sway = sin(f.t * 0.8f * f.wind + i) * h * 0.006f * f.wind
        drawLine(f.tint(Color(0xFF6B8E3A)), Offset(x, h), Offset(x + sway, h - tall), 4f, StrokeCap.Round)
        if (i % 4 == 0) drawLine(f.tint(Color(0xFF7A4A24)), Offset(x + sway, h - tall), Offset(x + sway * 1.1f, h - tall - h * 0.02f), 9f, StrokeCap.Round)
    }
}

/** A peak with a snow cap; all values are fractions of the screen. */
private fun DrawScope.peak(x: Float, top: Float, half: Float, base: Float, rock: Color, snow: Color) {
    val w = size.width
    val h = size.height
    shape(rock, (x - half) * w, base * h, x * w, top * h, (x + half) * w, base * h)
    shape(lerp(rock, Color.Black, 0.18f), x * w, top * h, (x + half) * w, base * h, (x + half * 0.15f) * w, base * h)
    val cap = 0.30f
    val y = (top + (base - top) * cap) * h
    shape(
        snow, x * w, top * h, (x + half * cap) * w, y, (x + half * cap * 0.45f) * w, y - h * 0.018f,
        x * w, y + h * 0.012f, (x - half * cap * 0.5f) * w, y - h * 0.015f, (x - half * cap) * w, y,
    )
}

private fun DrawScope.mountain(f: Frame) {
    val snow = lerp(Color(0xFFF4F8FF), f.state.ink, f.state.darkness * 0.4f)
    peak(0.10f, 0.56f, 0.20f, 0.92f, f.far(Color(0xFF5C6E92), 0.4f), snow)
    peak(0.66f, 0.52f, 0.24f, 0.92f, f.far(Color(0xFF5C6E92), 0.4f), snow)
    peak(0.34f, 0.46f, 0.28f, 0.94f, f.far(Color(0xFF4A5678), 0.15f), snow)
    peak(0.90f, 0.60f, 0.22f, 0.94f, f.tint(Color(0xFF45506C)), snow)
    hill(0.855f, 0.030f, 1.8f, 0.6f, f.tint(Color(0xFF3C6E55)))
    pines(f, 40, 0.90f, 0.09f, f.tint(Color(0xFF1F5540)), 53)
    hill(0.935f, 0.018f, 2.5f, 2.4f, f.tint(Color(0xFF5E9150)))
    pines(f, 7, 0.995f, 0.19f, f.tint(Color(0xFF17452F)), 61)
    ground(f, Color(0xFF3F3A35))
}

private fun DrawScope.mesa(color: Color, vararg points: Float) {
    val cliff = land(color, *points)
    // Bands of older rock, kept inside the cliff.
    val top = points.filterIndexed { i, _ -> i % 2 == 1 }.min()
    clipPath(cliff) {
        for (i in 1..6) {
            val y = size.height * (top + i * 0.052f)
            drawLine(Color.Black.copy(alpha = 0.13f), Offset(0f, y), Offset(size.width, y), size.height * 0.009f)
        }
    }
}

private fun DrawScope.canyon(f: Frame) {
    val w = size.width
    val h = size.height
    mesa(f.far(Color(0xFFB5603F), 0.45f), 0.16f, 0.90f, 0.20f, 0.66f, 0.32f, 0.66f, 0.35f, 0.90f)
    mesa(f.far(Color(0xFFB5603F), 0.45f), 0.52f, 0.90f, 0.57f, 0.62f, 0.66f, 0.62f, 0.72f, 0.90f)
    hill(0.83f, 0.014f, 1.7f, 0.5f, f.far(Color(0xFFC9764A), 0.2f))
    mesa(f.tint(Color(0xFFB04F2E)), 0f, 0.57f, 0.07f, 0.58f, 0.10f, 0.70f, 0.16f, 0.73f, 0.23f, 0.98f)
    mesa(f.tint(Color(0xFFA8472A)), 0.77f, 0.98f, 0.82f, 0.72f, 0.88f, 0.70f, 0.90f, 0.56f, 1f, 0.55f)
    hill(0.90f, 0.012f, 2.3f, 1.9f, f.tint(Color(0xFF8F4528)))
    // A river winding along the floor.
    val river = Path().apply {
        moveTo(0f, h * 0.945f)
        cubicTo(w * 0.3f, h * 0.90f, w * 0.6f, h * 0.99f, w, h * 0.935f)
    }
    drawPath(river, lerp(f.water, Color(0xFF2FA0A8), 0.3f), style = Stroke(h * 0.035f))
    for (i in 0 until 30) {
        val x = (noise(i, 17) + f.t * 0.02f) % 1f
        val u = 1f - x
        val y = h * (u * u * u * 0.945f + 3 * u * u * x * 0.90f + 3 * u * x * x * 0.99f + x * x * x * 0.935f) + (noise(i, 18) - 0.5f) * h * 0.022f
        drawLine(Color.White.copy(alpha = 0.3f), Offset(x * w, y), Offset(x * w + w * 0.012f, y), 2f, StrokeCap.Round)
    }
    for ((x, s) in listOf(0.27f to 0.07f, 0.73f to 0.09f, 0.05f to 0.11f)) cactus(x * w, h * 0.985f, h * s, f.tint(Color(0xFF4A7D3F)))
    ground(f, Color(0xFF6E3320), 0.982f)
}

private fun DrawScope.sea(f: Frame) {
    val w = size.width
    val h = size.height
    val horizon = 0.72f
    drawRect(Brush.verticalGradient(listOf(lerp(f.water, f.state.colors.last(), 0.35f), f.water), h * horizon, h), Offset(0f, h * horizon), Size(w, h * (1f - horizon)))
    drawOval(f.far(Color(0xFF3C7A55), 0.3f), Offset(w * 0.02f, h * (horizon - 0.02f)), Size(w * 0.16f, h * 0.045f))
    palm(0.07f, horizon, 0.085f, horizon - 0.09f, 0.04f, f.tint(Color(0xFF8B5A2B)), f.tint(Color(0xFF2E9E4F)), f.t, f.wind, 1f)
    shimmer(f, horizon + 0.01f, 0.95f)
    boat(crossing(f.t, 170f, 0.6f), h * 0.755f, h * 0.022f, f)
    // A fish leaping now and then.
    val leap = (f.t % 11f) / 1.6f
    if (leap < 1f) {
        val x = w * (0.22f + 0.10f * leap)
        val y = h * (0.90f - 0.09f * sin(PI.toFloat() * leap))
        rotate(-50f + 100f * leap, Offset(x, y)) {
            drawOval(f.tint(Color(0xFF9FC4D8)), Offset(x - h * 0.025f, y - h * 0.008f), Size(h * 0.05f, h * 0.016f))
            shape(f.tint(Color(0xFF9FC4D8)), x - h * 0.022f, y, x - h * 0.038f, y - h * 0.012f, x - h * 0.038f, y + h * 0.012f)
        }
    }
    // Waves rolling in, then the beach.
    for (band in 0 until 3) {
        val level = 0.875f + band * 0.035f
        val wave = Path().apply {
            moveTo(0f, h)
            for (i in 0..96) {
                val x = i / 96f
                lineTo(x * w, h * (level + 0.008f * sin(x * (26f - band * 5f) + f.t * (1.2f + band * 0.3f) * if (band % 2 == 0) 1 else -1)))
            }
            lineTo(w, h)
            close()
        }
        drawPath(wave, lerp(f.water, Color(0xFF2E86A8), 0.25f + band * 0.2f).copy(alpha = 0.85f))
    }
    hill(0.972f, 0.010f, 1.6f, 2.0f, f.tint(Color(0xFFE5C48A)))
}

private fun DrawScope.fields(f: Frame) {
    val w = size.width
    val h = size.height
    // A volcano behind the paddies.
    val peakY = h * 0.56f
    shape(f.far(Color(0xFF4F6D8E), 0.4f), w * 0.10f, h * 0.82f, w * 0.29f, peakY, w * 0.33f, peakY, w * 0.54f, h * 0.82f)
    for (i in 0 until 5) {
        val phase = (f.t * 0.05f + i / 5f) % 1f
        drawCircle(Color.White.copy(alpha = (1f - phase) * 0.18f), h * (0.012f + phase * 0.03f), Offset(w * (0.31f + phase * 0.06f), peakY - phase * h * 0.09f))
    }
    hill(0.80f, 0.022f, 1.9f, 0.2f, f.far(Color(0xFF3F7A52), 0.2f))
    val greens = listOf(Color(0xFF8DBF3F), Color(0xFF6FA636), Color(0xFFB4C94A), Color(0xFF5E9C3C))
    var top = 0.815f
    for (i in 0 until 6) {
        hill(top, 0.006f, 1.2f + i * 0.3f, i * 1.7f, f.tint(greens[i % greens.size]))
        drawLine(lerp(f.water, Color.White, 0.2f).copy(alpha = 0.7f), Offset(0f, h * (top + 0.016f)), Offset(w, h * (top + 0.016f)), 2f + i)
        top += 0.022f + i * 0.004f
    }
    // A hut with a lamp that comes on at night.
    val x = w * 0.83f
    val y = h * 0.90f
    val s = h * 0.07f
    drawRect(f.tint(Color(0xFF9C6A3C)), Offset(x - s * 0.8f, y - s * 0.8f), Size(s * 1.6f, s * 0.8f))
    shape(f.tint(Color(0xFF7A3E2B)), x - s * 1.15f, y - s * 0.8f, x, y - s * 1.7f, x + s * 1.15f, y - s * 0.8f)
    drawRect(if (f.state.darkness > 0.4f) Color(0xFFFFD36B) else f.tint(Color(0xFF3A2A1C)), Offset(x - s * 0.18f, y - s * 0.55f), Size(s * 0.36f, s * 0.55f))
    palm(0.90f, 0.93f, 0.93f, 0.74f, 0.07f, f.tint(Color(0xFF8B5A2B)), f.tint(Color(0xFF2E9E4F)), f.t, f.wind, 0.7f)
    palm(0.07f, 0.99f, 0.05f, 0.68f, 0.08f, f.tint(Color(0xFF8B5A2B)), f.tint(Color(0xFF2E9E4F)), f.t, f.wind, 2.6f)
    if (f.state.darkness < 0.5f) ducks(crossing(f.t, 100f, 0.5f), h * 0.965f, h * 0.018f, f.t, f.tint(Color(0xFFF4F1E8)), f.tint(Color(0xFFFF8C1A)))
    cat(crossing(f.t, 60f, 0.15f), h * 0.975f, h * 0.03f, f.t, f.tint(Color(0xFF3A3A44)))
    ground(f, Color(0xFF5A3B24), 0.98f)
    if (f.state.darkness > 0.6f && !f.wet) fireflies(f.t)
}

private fun DrawScope.buildings(f: Frame, count: Int, base: Float, low: Float, high: Float, color: Color, salt: Int, lamp: Float) {
    val w = size.width
    val h = size.height
    val slot = w / count
    for (i in 0 until count) {
        val tall = h * (low + (high - low) * noise(i, salt))
        val left = i * slot + slot * 0.06f
        val wide = slot * (0.72f + 0.25f * noise(i, salt + 1))
        val top = h * base - tall
        drawRect(color, Offset(left, top), Size(wide, h - top))
        if (i % 5 == 2) drawLine(color, Offset(left + wide / 2, top), Offset(left + wide / 2, top - h * 0.04f), 4f)
        val columns = 3
        val pane = wide / (columns * 2 + 1)
        var row = 0
        while (top + pane * (1f + row * 2.2f) < h * base - pane) {
            for (column in 0 until columns) {
                val seed = i * 131 + row * 17 + column
                // Some windows switch on or off every few seconds.
                val period = 9f + noise(seed, salt) * 20f
                val lit = noise(seed + (f.t / period).toInt() * 7, salt + 2) < 0.45f
                val glass = if (lit) lerp(color, Color(0xFFFFD36B), lamp) else lerp(color, Color.White, 0.08f)
                drawRect(glass, Offset(left + pane * (1 + column * 2), top + pane * (1f + row * 2.2f)), Size(pane, pane * 1.3f))
            }
            row++
        }
    }
}

private fun DrawScope.city(f: Frame) {
    val w = size.width
    val h = size.height
    val lamp = 0.15f + f.state.darkness * 0.85f
    buildings(f, 24, 0.90f, 0.08f, 0.30f, f.far(Color(0xFF5B6A8A), 0.4f), 71, lamp * 0.6f)
    buildings(f, 15, 0.925f, 0.05f, 0.19f, f.tint(Color(0xFF39435E)), 83, lamp)
    // Road with traffic in both directions.
    drawRect(f.tint(Color(0xFF2B2F3A)), Offset(0f, h * 0.92f), Size(w, h * 0.08f))
    for (i in 0 until 20) drawRect(Color.White.copy(alpha = 0.45f), Offset(w * i / 20f, h * 0.958f), Size(w * 0.025f, h * 0.004f))
    val paint = listOf(Color(0xFFE5533D), Color(0xFF3D8BE5), Color(0xFFF2C14E), Color(0xFF4CAF7A))
    for (i in 0 until 4) {
        val ahead = i % 2 == 0
        val progress = crossing(f.t, 14f + i * 3f, i * 0.29f)
        val x = if (ahead) progress else w - progress
        car(x, h * if (ahead) 0.992f else 0.945f, h * if (ahead) 0.028f else 0.022f, ahead, f.tint(paint[i]), f.state.darkness)
    }
}

private fun DrawScope.car(x: Float, y: Float, s: Float, ahead: Boolean, color: Color, darkness: Float) {
    drawRoundRect(color, Offset(x - s * 1.6f, y - s), Size(s * 3.2f, s * 0.7f), CornerRadius(s * 0.3f))
    drawRoundRect(color, Offset(x - s * 0.9f, y - s * 1.55f), Size(s * 1.7f, s * 0.8f), CornerRadius(s * 0.35f))
    for (wheel in listOf(-0.95f, 0.95f)) drawCircle(Color(0xFF111318), s * 0.34f, Offset(x + wheel * s, y - s * 0.3f))
    if (darkness > 0.3f) {
        val front = if (ahead) x + s * 1.6f else x - s * 1.6f
        val reach = if (ahead) s * 4f else -s * 4f
        shape(Color(0xFFFFF2B0).copy(alpha = darkness * 0.28f), front, y - s * 0.75f, front + reach, y - s * 1.1f, front + reach, y - s * 0.1f)
        drawCircle(Color(0xFFFF4040), s * 0.14f, Offset(if (ahead) x - s * 1.55f else x + s * 1.55f, y - s * 0.7f))
    }
}
