package id.web.ilham.tvlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.*
import kotlin.random.Random

enum class Condition { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, STORM }

/** WMO weather codes as Open-Meteo reports them. */
fun conditionOf(code: Int?) = when (code) {
    null, 0 -> Condition.CLEAR
    1, 2 -> Condition.PARTLY
    3 -> Condition.CLOUDY
    45, 48 -> Condition.FOG
    51, 53, 55, 56, 57 -> Condition.DRIZZLE
    95, 96, 99 -> Condition.STORM
    else -> Condition.RAIN
}

private class Spot(val x: Float, val y: Float, val z: Float)

/**
 * The animated scene, drawn in code so no artwork is shipped. All movement comes from one clock that is read
 * only while drawing, so a new frame repaints the canvas without recomposing the screen.
 */
@Composable
fun Wallpaper(state: SkyState, condition: Condition, moonDay: Int, animate: Boolean) {
    var seconds by remember { mutableFloatStateOf(20f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameMillis { now ->
                // About 30 frames a second is smooth enough and easy on a TV box.
                if (last == 0L) last = now
                if (now - last >= 33) {
                    seconds += (now - last) / 1000f
                    last = now
                }
            }
        }
    }
    val random = remember { Random(7) }
    val stars = remember { List(140) { Spot(random.nextFloat(), random.nextFloat() * 0.75f, random.nextFloat()) } }
    val drops = remember { List(220) { Spot(random.nextFloat(), random.nextFloat(), random.nextFloat()) } }
    val trees = remember { List(90) { Spot(it / 89f, random.nextFloat(), random.nextFloat()) } }

    Canvas(Modifier.fillMaxSize()) {
        val t = seconds
        val w = size.width
        val h = size.height
        val overcast = when (condition) {
            Condition.CLEAR, Condition.PARTLY -> 0f
            Condition.CLOUDY, Condition.FOG, Condition.DRIZZLE -> 0.35f
            Condition.RAIN -> 0.5f
            Condition.STORM -> 0.65f
        }
        drawRect(Brush.verticalGradient(state.colors))
        if (state.darkness > 0.3f && overcast < 0.3f) {
            stars.forEach {
                val twinkle = 0.55f + 0.45f * sin(t * (0.8f + it.z * 2f) + it.x * 40f)
                drawCircle(Color.White.copy(alpha = state.darkness * twinkle * (0.3f + it.z * 0.6f)), 0.8f + it.z * 1.4f, Offset(it.x * w, it.y * h))
            }
        }
        state.sun?.let { sun(arc(it), 1f - overcast, t) }
        state.moon?.let { moon(arc(it), moonDay, 1f - overcast) }
        drawRect(Color(0xFF3B4250).copy(alpha = overcast * (1f - state.darkness * 0.6f)))
        clouds(condition, state.darkness, t)

        // Everything on the land keeps its own colour and sinks toward the night ink after dark.
        fun tint(color: Color) = lerp(color, state.ink, state.darkness * 0.6f)
        hill(0.80f, 0.045f, 1.3f, 0.4f, lerp(tint(Color(0xFF5B7FA6)), state.colors.last(), 0.35f))
        hill(0.855f, 0.040f, 2.1f, 2.2f, tint(Color(0xFF3E7C62)))
        hill(0.915f, 0.022f, 2.9f, 4.1f, tint(Color(0xFF6FA546)))
        val storm = condition == Condition.STORM
        val wind = if (storm) 3.2f else if (condition == Condition.RAIN) 2f else 1f
        palm(0.78f, 0.96f, 0.65f, 0.25f, 0.13f, tint(Color(0xFF8B5A2B)), tint(Color(0xFF2E9E4F)), t, wind, 0f)
        palm(0.82f, 0.98f, 0.80f, 0.68f, 0.07f, tint(Color(0xFF8B5A2B)), tint(Color(0xFF2E9E4F)), t, wind, 1.3f)
        palm(0.40f, 0.99f, 0.43f, 0.73f, 0.07f, tint(Color(0xFF8B5A2B)), tint(Color(0xFF2E9E4F)), t, wind, 2.1f)
        palm(0.06f, 0.99f, 0.03f, 0.63f, 0.08f, tint(Color(0xFF8B5A2B)), tint(Color(0xFF2E9E4F)), t, wind, 3.4f)
        palm(0.93f, 0.99f, 0.95f, 0.78f, 0.06f, tint(Color(0xFF8B5A2B)), tint(Color(0xFF2E9E4F)), t, wind, 4.2f)

        val wet = condition == Condition.RAIN || storm
        if (!wet) {
            birds(t, 40f, 0.2f, 0.20f, 7, tint(Color(0xFFF4F6FA)))
            birds(t, 57f, 0.65f, 0.30f, 5, tint(Color(0xFFFF7A59)))
            birds(t, 71f, 0.45f, 0.11f, 3, tint(Color(0xFF5FD3F3)))
        }
        // Far bushes, then the animals, then the ground in front of their feet.
        trees.forEach {
            val r = h * (0.018f + it.y * 0.03f)
            val sway = sin(t * 0.9f * wind + it.z * 6f) * r * 0.08f * wind
            val leaves = if (it.z < 0.5f) Color(0xFF1F6B3A) else Color(0xFF2F8548)
            drawCircle(tint(leaves), r, Offset(it.x * w + sway, h * 0.985f - r * 0.3f))
        }
        val ground = h * 0.945f
        deer(crossing(t, 75f, 0f), ground, h * 0.055f, t, tint(Color(0xFFC68642)))
        cat(crossing(t, 52f, 0.55f), ground + h * 0.012f, h * 0.03f, t, tint(Color(0xFFF39C34)))
        if (state.darkness < 0.5f) ducks(crossing(t, 95f, 0.3f), ground + h * 0.018f, h * 0.017f, t, tint(Color(0xFFFFE066)), tint(Color(0xFFFF8C1A)))
        drawRect(tint(Color(0xFF5A3B24)), Offset(0f, h * 0.978f), Size(w, h * 0.022f))
        if (state.darkness > 0.6f && !wet) fireflies(t)

        if (wet || condition == Condition.DRIZZLE) rain(drops, t, condition)
        if (condition == Condition.FOG) fog(t)
        if (storm && (t % 9f) < 0.25f && (t % 0.12f) < 0.07f) drawRect(Color.White.copy(alpha = 0.3f))
    }
}

/** Where the sun or moon is for a progress of 0 (rising) to 1 (setting). */
private fun DrawScope.arc(progress: Float) =
    Offset(size.width * (0.04f + 0.92f * progress), size.height * (0.82f - 0.72f * sin(PI.toFloat() * progress)))

/** Fraction of a walk across the screen, from just off the left edge to just off the right. */
private fun DrawScope.crossing(t: Float, period: Float, phase: Float) = ((t / period + phase) % 1f) * (size.width * 1.3f) - size.width * 0.15f

private fun DrawScope.sun(at: Offset, strength: Float, t: Float) {
    if (strength <= 0.4f) return
    val r = size.height * 0.045f
    val pulse = 1f + 0.06f * sin(t * 1.2f)
    val glow = r * 4.5f * pulse
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFE3A0), Color.Transparent), at, glow), glow, at)
    rotate(t * 4f, at) {
        for (i in 0 until 12) {
            rotate(i * 30f, at) { drawLine(Color(0x66FFE9B0), at + Offset(r * 1.35f, 0f), at + Offset(r * 1.8f * pulse, 0f), r * 0.09f, StrokeCap.Round) }
        }
    }
    drawCircle(Color(0xFFFFE7A8), r, at)
}

/** The moon's lit part follows the Hijri day: new on the 1st, full around the 15th. */
private fun DrawScope.moon(at: Offset, hijriDay: Int, strength: Float) {
    if (strength <= 0.4f) return
    val r = size.height * 0.04f
    val phase = ((hijriDay - 1) / 29.5f).coerceIn(0.03f, 0.97f)
    val glow = r * 4f
    drawCircle(Brush.radialGradient(listOf(Color(0x55C9D6FF), Color.Transparent), at, glow), glow, at)
    drawCircle(Color(0x22E8EEFF), r, at)
    val waxing = phase <= 0.5f
    val outer = Rect(at.x - r, at.y - r, at.x + r, at.y + r)
    val half = r * abs(cos(2 * PI.toFloat() * phase))
    val inner = Rect(at.x - half, at.y - r, at.x + half, at.y + r)
    val crescent = phase < 0.25f || phase > 0.75f
    val side = if (waxing) 1f else -1f
    val lit = Path().apply {
        arcTo(outer, -90f, 180f * side, true)
        // Back to the top along the shadow line, which bulges with or against the lit edge.
        arcTo(inner, 90f, if (crescent) -180f * side else 180f * side, false)
        close()
    }
    drawPath(lit, Color(0xFFE8EEFF))
}

private fun DrawScope.clouds(condition: Condition, darkness: Float, t: Float) {
    val count = when (condition) {
        Condition.CLEAR -> 2
        Condition.PARTLY -> 5
        Condition.DRIZZLE, Condition.FOG -> 7
        else -> 10
    }
    val heavy = condition == Condition.RAIN || condition == Condition.STORM
    val tone = lerp(if (heavy) Color(0xFF8A93A3) else Color.White, Color(0xFF39425C), darkness)
    val color = tone.copy(alpha = if (heavy) 0.55f else 0.28f)
    for (i in 0 until count) {
        val scale = size.height * (0.035f + (i * 37 % 5) * 0.008f)
        val span = size.width + scale * 10
        val x = (i * 0.618f * size.width + t * (6f + i % 3 * 4f)) % span - scale * 5
        val y = size.height * (0.06f + (i * 29 % 10) * 0.032f)
        val cloud = Path().apply {
            addOval(Rect(x - scale * 2.4f, y - scale * 0.5f, x + scale * 2.4f, y + scale * 0.9f))
            addOval(Rect(x - scale * 1.4f, y - scale * 1.2f, x + scale * 0.4f, y + scale * 0.6f))
            addOval(Rect(x - scale * 0.3f, y - scale * 1.5f, x + scale * 1.6f, y + scale * 0.6f))
        }
        // One path, so the overlapping ovals do not darken each other.
        drawPath(cloud, color)
    }
}

private fun DrawScope.rain(drops: List<Spot>, t: Float, condition: Condition) {
    val count = if (condition == Condition.DRIZZLE) 90 else drops.size
    val length = size.height * if (condition == Condition.DRIZZLE) 0.012f else 0.03f
    val slant = if (condition == Condition.STORM) 0.45f else 0.18f
    for (i in 0 until count) {
        val drop = drops[i]
        val speed = 0.7f + drop.z * 0.6f
        val y = ((drop.y + t * speed) % 1f) * size.height
        val x = ((drop.x + slant * y / size.width) % 1f) * size.width
        drawLine(Color(0x66CFE3FF), Offset(x, y), Offset(x + length * slant, y + length), 1.6f)
    }
}

private fun DrawScope.fog(t: Float) {
    for (i in 0 until 4) {
        val y = size.height * (0.55f + i * 0.11f)
        val shift = sin(t * 0.07f + i * 2f) * size.width * 0.15f
        drawOval(Color(0x26E5EAF0), Offset(-size.width * 0.25f + shift, y), Size(size.width * 1.5f, size.height * 0.14f))
    }
}

/** A rolling ridge: [top] and [rise] are fractions of the height, [waves] the number of crests. */
private fun DrawScope.hill(top: Float, rise: Float, waves: Float, phase: Float, color: Color) {
    val ridge = Path().apply {
        moveTo(0f, size.height)
        for (i in 0..48) {
            val x = i / 48f
            val y = top - rise * sin(x * waves * 2f * PI.toFloat() + phase) - rise * 0.35f * sin(x * waves * 5f + phase * 2f)
            lineTo(x * size.width, y * size.height)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(ridge, color)
}

/** Positions are fractions of the screen; [leaf] is the frond length as a fraction of the height. */
private fun DrawScope.palm(baseX: Float, baseY: Float, topX: Float, topY: Float, leaf: Float, wood: Color, green: Color, t: Float, wind: Float, phase: Float) {
    val length = size.height * leaf
    val sway = sin(t * 0.7f * wind + phase) * length * 0.07f * wind
    val base = Offset(size.width * baseX, size.height * baseY)
    val top = Offset(size.width * topX + sway, size.height * topY)
    val trunk = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(base.x, (base.y + top.y) / 2, top.x, top.y)
    }
    drawPath(trunk, wood, style = Stroke(length * 0.09f, cap = StrokeCap.Round))
    for (i in 0 until 9) {
        val flutter = sin(t * 1.6f * wind + phase + i) * 0.035f * wind
        val angle = Math.toRadians(-200.0 + i * 27.5) + flutter
        val end = top + Offset((cos(angle) * length).toFloat(), (sin(angle) * length * 0.6 + length * 0.35).toFloat())
        val bend = top + Offset((cos(angle) * length * 0.6).toFloat(), (sin(angle) * length * 0.75).toFloat())
        val frond = Path().apply {
            moveTo(top.x, top.y)
            quadraticTo(bend.x, bend.y - length * 0.12f, end.x, end.y)
            quadraticTo(bend.x, bend.y + length * 0.16f, top.x, top.y)
        }
        drawPath(frond, if (i % 2 == 0) green else lerp(green, Color.Black, 0.18f))
    }
    for (i in -1..1) drawCircle(lerp(wood, Color.Black, 0.25f), length * 0.07f, top + Offset(i * length * 0.09f, length * 0.08f))
}

private fun DrawScope.birds(t: Float, period: Float, phase: Float, level: Float, count: Int, color: Color) {
    val lead = crossing(t, period, phase)
    val height = size.height * (level + 0.03f * sin(t * 0.3f + phase * 9f))
    for (i in 0 until count) {
        val rank = (i + 1) / 2
        val side = if (i % 2 == 0) 1f else -1f
        val at = Offset(lead - rank * size.width * 0.018f, height + side * rank * size.height * 0.018f)
        val span = size.height * 0.015f
        val flap = sin(t * 7f + i) * span * 0.7f
        val wings = Path().apply {
            moveTo(at.x - span, at.y - flap)
            quadraticTo(at.x - span * 0.4f, at.y - flap * 0.6f, at.x, at.y)
            quadraticTo(at.x + span * 0.4f, at.y - flap * 0.6f, at.x + span, at.y - flap)
        }
        drawPath(wings, color, style = Stroke(size.height * 0.004f, cap = StrokeCap.Round))
        drawCircle(color, size.height * 0.0035f, at)
    }
}

/** Four legs swinging in diagonal pairs below a body whose feet are at y = 0. */
private fun DrawScope.legs(s: Float, t: Float, speed: Float, ink: Color, hips: FloatArray, length: Float, width: Float) {
    hips.forEachIndexed { i, x ->
        val swing = sin(t * speed + if (i % 2 == 0) 0f else PI.toFloat()) * length * 0.3f
        drawLine(ink, Offset(x * s, -length * s / s), Offset(x * s + swing, 0f), width, StrokeCap.Round)
    }
}

private fun DrawScope.deer(x: Float, y: Float, s: Float, t: Float, ink: Color) = translate(x, y) {
    legs(s, t, 5f, ink, floatArrayOf(-0.55f, -0.35f, 0.35f, 0.55f), s * 0.6f, s * 0.09f)
    drawOval(ink, Offset(-s * 0.75f, -s * 1.0f), Size(s * 1.5f, s * 0.55f))
    drawLine(ink, Offset(s * 0.55f, -s * 0.8f), Offset(s * 0.9f, -s * 1.3f), s * 0.2f, StrokeCap.Round)
    drawOval(ink, Offset(s * 0.78f, -s * 1.48f), Size(s * 0.45f, s * 0.26f))
    val antler = s * 0.05f
    drawLine(ink, Offset(s * 0.9f, -s * 1.42f), Offset(s * 0.75f, -s * 1.9f), antler, StrokeCap.Round)
    drawLine(ink, Offset(s * 0.82f, -s * 1.66f), Offset(s * 0.62f, -s * 1.76f), antler, StrokeCap.Round)
    drawLine(ink, Offset(s * 0.95f, -s * 1.42f), Offset(s * 1.05f, -s * 1.85f), antler, StrokeCap.Round)
    drawCircle(ink, s * 0.1f, Offset(-s * 0.75f, -s * 0.85f))
}

private fun DrawScope.cat(x: Float, y: Float, s: Float, t: Float, ink: Color) = translate(x, y) {
    legs(s, t, 7f, ink, floatArrayOf(-0.5f, -0.3f, 0.3f, 0.5f), s * 0.45f, s * 0.13f)
    drawOval(ink, Offset(-s * 0.7f, -s * 0.85f), Size(s * 1.4f, s * 0.55f))
    drawCircle(ink, s * 0.33f, Offset(s * 0.75f, -s * 0.85f))
    val ears = Path().apply {
        moveTo(s * 0.5f, -s * 1.0f); lineTo(s * 0.55f, -s * 1.4f); lineTo(s * 0.75f, -s * 1.12f)
        lineTo(s * 0.98f, -s * 1.4f); lineTo(s * 1.02f, -s * 0.98f); close()
    }
    drawPath(ears, ink)
    val tail = Path().apply {
        moveTo(-s * 0.65f, -s * 0.65f)
        quadraticTo(-s * 1.2f, -s * 0.8f, -s * 1.05f + sin(t * 2f) * s * 0.2f, -s * 1.45f)
    }
    drawPath(tail, ink, style = Stroke(s * 0.13f, cap = StrokeCap.Round))
}

/** A mother duck followed by three ducklings, waddling. */
private fun DrawScope.ducks(x: Float, y: Float, s: Float, t: Float, ink: Color, beak: Color) {
    for (i in 0 until 4) {
        val k = if (i == 0) s else s * 0.6f
        val at = Offset(x - i * s * 2.1f, y - abs(sin(t * 6f + i)) * k * 0.2f)
        drawOval(ink, Offset(at.x - k, at.y - k * 1.0f), Size(k * 1.8f, k))
        drawCircle(ink, k * 0.4f, Offset(at.x + k * 0.75f, at.y - k * 1.3f))
        drawLine(beak, Offset(at.x + k * 1.0f, at.y - k * 1.3f), Offset(at.x + k * 1.5f, at.y - k * 1.2f), k * 0.2f, StrokeCap.Round)
    }
}

private fun DrawScope.fireflies(t: Float) {
    for (i in 0 until 24) {
        val x = ((i * 0.618f) % 1f + 0.02f * sin(t * 0.5f + i)) * size.width
        val y = (0.86f + (i * 7 % 10) * 0.011f + 0.015f * sin(t * 0.8f + i * 2f)) * size.height
        val light = max(0f, sin(t * 1.5f + i * 1.7f))
        drawCircle(Color(0xFFE9FF8A).copy(alpha = light * 0.25f), 7f, Offset(x, y))
        drawCircle(Color(0xFFF4FFB8).copy(alpha = light), 2f, Offset(x, y))
    }
}
