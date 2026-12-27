package id.web.ilham.tvlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.*

/*
 * The art styles. Unlike the scenes, each one draws the sky and the weather itself so they match its look.
 */

private const val TAU = 2f * PI.toFloat()

private fun cloudCount(condition: Condition) = when (condition) {
    Condition.CLEAR -> 2
    Condition.PARTLY -> 4
    Condition.DRIZZLE, Condition.FOG -> 6
    else -> 9
}

private fun overcast(condition: Condition) = when (condition) {
    Condition.CLEAR, Condition.PARTLY -> 0f
    Condition.CLOUDY, Condition.FOG, Condition.DRIZZLE -> 0.35f
    Condition.RAIN -> 0.5f
    Condition.STORM -> 0.65f
}

private fun rainCount(condition: Condition, full: Int) = when (condition) {
    Condition.DRIZZLE -> full * 2 / 5
    Condition.RAIN, Condition.STORM -> full
    else -> 0
}

private fun flashing(condition: Condition, t: Float) = condition == Condition.STORM && (t % 9f) < 0.25f && (t % 0.12f) < 0.07f

/** How far cloud [i] has drifted, in a loop a little wider than the screen. */
private fun drift(i: Int, t: Float, width: Float, margin: Float) =
    (i * 0.618f * width + t * width * (0.004f + i % 3 * 0.002f)) % (width + margin * 2) - margin

// ---------------------------------------------------------------- Paper cut-out

/** A shape lying on the one behind it: two faint copies above it stand in for a soft shadow. */
private fun DrawScope.sheet(path: Path, color: Color, depth: Float = size.height * 0.008f) {
    translate(0f, -depth * 1.8f) { drawPath(path, Color.Black.copy(alpha = 0.08f)) }
    translate(depth * 0.3f, -depth * 0.8f) { drawPath(path, Color.Black.copy(alpha = 0.16f)) }
    drawPath(path, color)
}

private fun paperY(layer: Int, x: Float) =
    0.66f + layer * 0.082f + (0.045f - layer * 0.005f) * sin(x * TAU * (1.1f + layer * 0.35f) + layer * 2.1f)

private fun DrawScope.paperTree(x: Float, y: Float, s: Float, color: Color, sway: Float) {
    sheet(Path().apply {
        moveTo(x - s * 0.34f, y)
        lineTo(x + sway, y - s)
        lineTo(x + s * 0.34f, y)
        close()
    }, color, size.height * 0.005f)
}

private fun paperCloud(x: Float, y: Float, s: Float) = Path().apply {
    addOval(Rect(x - s * 2.4f, y - s * 0.4f, x + s * 2.4f, y + s * 0.9f))
    addOval(Rect(x - s * 1.4f, y - s * 1.2f, x + s * 0.4f, y + s * 0.6f))
    addOval(Rect(x - s * 0.3f, y - s * 1.6f, x + s * 1.6f, y + s * 0.6f))
}

fun DrawScope.paperCutout(f: Frame, condition: Condition, moonDay: Int) {
    val w = size.width
    val h = size.height
    val t = f.t
    val dull = overcast(condition)
    drawRect(Brush.verticalGradient(f.state.colors))
    drawRect(Color(0xFF3B4250).copy(alpha = dull * (1f - f.state.darkness * 0.6f)))
    if (f.state.darkness > 0.3f && dull < 0.3f) {
        for (i in 0 until 60) {
            val r = h * (0.003f + noise(i, 1) * 0.004f) * (0.8f + 0.2f * sin(t * 1.5f + i))
            drawCircle(Color(0xFFFFF4D6).copy(alpha = f.state.darkness * 0.9f), r, Offset(noise(i, 2) * w, noise(i, 3) * h * 0.6f))
        }
    }
    if (dull < 0.6f) {
        f.state.sun?.let {
            val at = arc(it)
            sheet(Path().apply { addOval(Rect(at, h * 0.058f)) }, Color(0xFFFFF0D0), h * 0.012f)
        }
        f.state.moon?.let { moon(arc(it), moonDay, 1f) }
    }

    val heavy = condition == Condition.RAIN || condition == Condition.STORM
    val cloudTone = f.tint(if (heavy) Color(0xFF9AA0B4) else Color(0xFFF6EDE8))
    for (i in 0 until cloudCount(condition)) {
        val s = h * (0.028f + (i * 37 % 5) * 0.006f)
        val y = h * (0.09f + (i * 29 % 10) * 0.034f) + sin(t * 0.5f + i) * h * 0.006f
        sheet(paperCloud(drift(i, t, w, s * 4), y, s), lerp(cloudTone, f.state.colors[1], 0.15f))
    }
    if (!f.wet) {
        val lead = crossing(t, 48f, 0.3f)
        for (i in 0 until 5) {
            val at = Offset(lead - (i + 1) / 2 * w * 0.022f, h * 0.24f + (if (i % 2 == 0) 1 else -1) * (i + 1) / 2 * h * 0.022f)
            val flap = sin(t * 6f + i) * h * 0.012f
            sheet(Path().apply {
                moveTo(at.x - h * 0.02f, at.y - flap)
                lineTo(at.x, at.y)
                lineTo(at.x + h * 0.02f, at.y - flap)
                lineTo(at.x, at.y + h * 0.008f)
                close()
            }, f.tint(Color(0xFFFBF3EA)), h * 0.004f)
        }
    }

    val colors = listOf(Color(0xFFE88B84), Color(0xFFBE6A82), Color(0xFF845580), Color(0xFF534670), Color(0xFF303458))
    for (layer in colors.indices) {
        sheet(Path().apply {
            moveTo(0f, h)
            for (i in 0..48) lineTo(i / 48f * w, paperY(layer, i / 48f) * h)
            lineTo(w, h)
            close()
        }, f.tint(colors[layer]), h * 0.01f)
        if (layer == 1 || layer == 3) {
            val shade = f.tint(lerp(colors[layer], Color(0xFF141432), 0.3f))
            listOf(0.08f, 0.19f, 0.34f, 0.63f, 0.87f, 0.95f).forEachIndexed { i, x ->
                val s = h * (0.11f + noise(i, layer) * 0.07f)
                paperTree(x * w, paperY(layer, x) * h + h * 0.015f, s, shade, sin(t * 0.8f * f.wind + i + layer) * s * 0.035f * f.wind)
            }
        }
    }

    for (i in 0 until rainCount(condition, 90)) {
        val y = (noise(i, 4) + t * (0.35f + noise(i, 5) * 0.25f)) % 1f
        val x = (noise(i, 6) + y * if (condition == Condition.STORM) 0.2f else 0.06f) % 1f
        val at = Offset(x * w + sin(t * 2f + i) * h * 0.004f, y * h)
        val r = h * if (condition == Condition.DRIZZLE) 0.004f else 0.0065f
        val drop = Path().apply {
            moveTo(at.x, at.y - r * 2.6f)
            quadraticTo(at.x + r * 1.5f, at.y, at.x, at.y + r)
            quadraticTo(at.x - r * 1.5f, at.y, at.x, at.y - r * 2.6f)
        }
        drawPath(drop, f.tint(Color(0xFFCFE6FF)).copy(alpha = 0.85f))
    }
    if (condition == Condition.FOG) {
        for (band in 0 until 3) {
            val shift = sin(t * 0.08f + band * 2f) * w * 0.05f
            val top = h * (0.55f + band * 0.14f)
            val strip = Path().apply {
                moveTo(-w * 0.1f + shift, top + h * 0.09f)
                for (i in 0..48) lineTo(w * (-0.1f + 1.2f * i / 48f) + shift, top + sin(i * 0.5f + band) * h * 0.012f)
                lineTo(w * 1.1f + shift, top + h * 0.09f)
                close()
            }
            drawPath(strip, Color(0xFFEDEFF5).copy(alpha = 0.22f * (1f - f.state.darkness * 0.5f)))
        }
    }
    if (flashing(condition, t)) drawRect(Color.White.copy(alpha = 0.3f))
}

// ---------------------------------------------------------------- Pixel art

private const val ROWS = 108

fun DrawScope.pixelArt(f: Frame, condition: Condition, moonDay: Int) {
    val cell = size.height / ROWS
    val cols = ceil(size.width / cell).toInt()
    val t = f.t
    val state = f.state
    fun block(x: Int, y: Int, wide: Int, tall: Int, color: Color) =
        drawRect(color, Offset(x * cell, y * cell), Size(wide * cell + 0.5f, tall * cell + 0.5f))
    fun disc(cx: Int, cy: Int, r: Int, color: Color) {
        for (dy in -r..r) {
            val half = sqrt((r * r - dy * dy).toFloat() + r * 0.8f).toInt()
            block(cx - half, cy + dy, half * 2 + 1, 1, color)
        }
    }

    // The sky in flat bands, with a checkered row where one meets the next.
    val dull = overcast(condition) * (1f - state.darkness * 0.6f)
    val bands = 10
    val tones = List(bands) {
        val at = it / (bands - 1f) * (state.colors.size - 1)
        val i = at.toInt().coerceAtMost(state.colors.size - 2)
        lerp(lerp(state.colors[i], state.colors[i + 1], at - i), Color(0xFF3B4250), dull)
    }
    val tall = ROWS / bands + 1
    tones.forEachIndexed { i, tone ->
        block(0, i * tall, cols, tall, tone)
        if (i > 0) for (x in 0 until cols step 2) block(x, i * tall - 1, 1, 1, tone)
    }
    if (state.darkness > 0.3f && overcast(condition) < 0.3f) {
        for (i in 0 until 70) {
            if (sin(t * (1f + noise(i, 1)) + i) > -0.6f) {
                block((noise(i, 2) * cols).toInt(), (noise(i, 3) * 60).toInt(), 1, 1, Color(0xFFFFF6C8).copy(alpha = state.darkness))
            }
        }
    }
    fun cellsAt(progress: Float) = arc(progress).let { (it.x / cell).toInt() to (it.y / cell).toInt() }
    if (overcast(condition) < 0.6f) {
        state.sun?.let {
            val (x, y) = cellsAt(it)
            disc(x, y, 8, Color(0x33FFE9A0))
            disc(x, y, 5, Color(0xFFFFECAA))
            val long = if ((t * 2f).toInt() % 2 == 0) 3 else 2
            block(x - 7 - long, y, long, 1, Color(0xFFFFD866)); block(x + 8, y, long, 1, Color(0xFFFFD866))
            block(x, y - 7 - long, 1, long, Color(0xFFFFD866)); block(x, y + 8, 1, long, Color(0xFFFFD866))
        }
        state.moon?.let {
            val (x, y) = cellsAt(it)
            val phase = ((moonDay - 1) / 29.5f).coerceIn(0.03f, 0.97f)
            val r = 5
            disc(x, y, r, Color(0x22E8EEFF))
            for (dy in -r..r) {
                val half = sqrt((r * r - dy * dy).toFloat() + r * 0.8f)
                // The shadow's edge crosses the disc as the month goes by.
                val edge = half * cos(TAU * phase)
                val from = if (phase <= 0.5f) edge else -half
                val to = if (phase <= 0.5f) half else -edge
                block(x + from.roundToInt(), y + dy, (to - from).roundToInt() + 1, 1, Color(0xFFE8EEFF))
            }
        }
    }

    val heavy = condition == Condition.RAIN || condition == Condition.STORM
    val cloud = f.tint(if (heavy) Color(0xFF8D90A8) else Color(0xFFEFD9E6))
    for (i in 0 until cloudCount(condition)) {
        val x = drift(i, t, cols.toFloat(), 26f).toInt()
        val y = 8 + (i * 29 % 10) * 3
        val wide = 16 + i * 7 % 9
        block(x, y, wide, 4, cloud)
        block(x + 3, y - 3, wide - 8, 3, cloud)
        block(x + 6, y - 5, wide / 3, 2, cloud)
        block(x + 2, y + 4, wide - 4, 1, lerp(cloud, Color.Black, 0.18f))
    }
    if (!f.wet) {
        val lead = (crossing(t, 45f, 0.6f) / cell).toInt()
        val up = if ((t * 4f).toInt() % 2 == 0) 1 else 0
        for (i in 0 until 5) {
            val x = lead - (i + 1) / 2 * 6
            val y = 30 + (if (i % 2 == 0) 1 else -1) * (i + 1) / 2 * 3
            val ink = f.tint(Color(0xFFF4F6FA))
            block(x, y, 1, 1, ink); block(x - 1, y - up, 1, 1, ink); block(x + 1, y - up, 1, 1, ink)
            block(x - 2, y - up, 1, 1, ink); block(x + 2, y - up, 1, 1, ink)
        }
    }

    // Two ridges of hills, one column at a time.
    val far = f.far(Color(0xFF4A5A8C), 0.25f)
    val near = f.tint(Color(0xFF30704F))
    for (x in 0 until cols step 2) {
        val a = 74 + (6 * sin(x / 26f) + 3 * sin(x / 9f + 1f)).toInt()
        val b = 87 + (4 * sin(x / 17f + 2f)).toInt()
        block(x, a, 2, ROWS - a, far)
        block(x, b, 2, ROWS - b, near)
    }
    val lamp = state.darkness > 0.35f || heavy
    val roofs = listOf(Color(0xFFC24A4A), Color(0xFF5374B8), Color(0xFFC9823C), Color(0xFF964882))
    listOf(0.07f, 0.21f, 0.62f, 0.80f).forEachIndexed { i, at ->
        val x = (at * cols).toInt()
        block(x, 86, 15, 11, f.tint(Color(0xFFDEC4A0)))
        for (row in 0 until 8) block(x - 2 + row, 85 - row, 19 - row * 2, 1, f.tint(roofs[i]))
        val window = if (lamp) Color(0xFFFFE06E) else f.tint(Color(0xFF6B8CA8))
        block(x + 2, 89, 3, 3, window); block(x + 10, 89, 3, 3, window)
        block(x + 6, 91, 3, 6, f.tint(Color(0xFF6E4632)))
        for (puff in 0 until 4) {
            val rise = (t * 0.25f + puff / 4f + i * 0.3f) % 1f
            block(x + 11 + (rise * 6 * f.wind).toInt(), 78 - (rise * 14).toInt(), 2, 2, Color.White.copy(alpha = (1f - rise) * 0.35f))
        }
    }
    listOf(0.02f, 0.34f, 0.42f, 0.55f, 0.73f, 0.95f).forEachIndexed { i, at ->
        val x = (at * cols).toInt()
        val lean = (sin(t * 0.9f * f.wind + i) * f.wind * 0.8f).roundToInt()
        val leaf = f.tint(if (i % 2 == 0) Color(0xFF245C40) else Color(0xFF2F7A48))
        block(x, 92, 2, 6, f.tint(Color(0xFF5A3C28)))
        block(x - 4, 85, 10, 7, leaf)
        block(x - 2 + lean, 80, 6, 5, leaf)
        block(x - 1 + lean, 77, 4, 3, leaf)
    }
    block(0, 97, cols, ROWS - 97, f.tint(Color(0xFF56402F)))
    for (x in 0 until cols step 3) block(x, 97 + x % 2, 1, 1, f.tint(Color(0xFF86B45A)))

    // A cat trotting along the path.
    val cat = (crossing(t, 40f, 0.2f) / cell).toInt()
    val step = (t * 6f).toInt() % 2
    val fur = f.tint(Color(0xFFF39C34))
    block(cat, 99, 9, 4, fur); block(cat + 8, 96, 4, 4, fur)
    block(cat + 8, 95, 1, 1, fur); block(cat + 11, 95, 1, 1, fur)
    block(cat - 2, 96 + step, 1, 4, fur); block(cat - 1, 100, 1, 1, fur)
    for (leg in listOf(0, 2, 6, 8)) block(cat + leg + if ((leg / 2) % 2 == step) 1 else 0, 103, 1, 2, fur)
    block(cat + 10, 97, 1, 1, Color(0xFF1C1620))
    if (state.darkness > 0.6f && !f.wet) {
        for (i in 0 until 18) {
            if (sin(t * 1.6f + i * 1.7f) > 0.3f) {
                val x = (noise(i, 4) * cols).toInt() + (sin(t * 0.6f + i) * 3).toInt()
                block(x, 88 + (noise(i, 5) * 16).toInt(), 1, 1, Color(0xFFF4FFB8))
            }
        }
    }

    val slant = if (condition == Condition.STORM) 0.45f else 0.15f
    val length = if (condition == Condition.DRIZZLE) 2 else 4
    for (i in 0 until rainCount(condition, 130)) {
        val y = (((noise(i, 6) + t * (0.6f + noise(i, 7) * 0.5f)) % 1f) * ROWS).toInt()
        val x = ((noise(i, 8) * cols + y * slant).toInt()) % cols
        block(x, y, 1, length, Color(0xAACFE3FF))
    }
    if (condition == Condition.FOG) {
        // Ragged wisps of uneven length, each drifting at its own pace.
        for (i in 0 until 16) {
            val wide = 26 + (noise(i, 10) * 40).toInt()
            val x = drift(i, t * (1f + noise(i, 11)), cols.toFloat(), 70f).toInt()
            val y = 62 + i * 3
            val mist = Color(0x26E5EAF0)
            block(x, y, wide, 2, mist)
            block(x + 5, y - 1, wide / 2, 1, mist)
            block(x + wide / 3, y + 2, wide / 2, 1, mist)
        }
    }
    if (condition == Condition.STORM && (t % 9f) < 0.3f) {
        var x = (noise((t / 9f).toInt(), 9) * cols).toInt()
        for (row in 0 until 16) {
            x += if (row % 4 < 2) 1 else -1
            block(x, 12 + row * 4, 2, 4, Color(0xFFFFF6B0))
        }
    }
    if (flashing(condition, t)) drawRect(Color.White.copy(alpha = 0.3f))
}

// ---------------------------------------------------------------- Chalkboard

private val chalkWhite = Color(0xFFECEEE8)
private val chalkYellow = Color(0xFFF8DA6E)
private val chalkGreen = Color(0xFF96D682)
private val chalkPink = Color(0xFFF096A0)
private val chalkBlue = Color(0xFF8CC4EC)
private val chalkBrown = Color(0xFFCEA06E)

/**
 * A line drawn by hand: it is broken into short pieces that are each nudged a little, and the nudges change a few
 * times a second, so the drawing seems to be redrawn all the time.
 */
private fun DrawScope.stroke(t: Float, color: Color, vararg points: Float) {
    val h = size.height
    val shake = (t * 3f).toInt() % 3
    for (pass in 0 until 2) {
        val path = Path()
        var n = 0
        fun put(x: Float, y: Float, first: Boolean) {
            val dx = (noise(n, shake + pass * 5) - 0.5f) * h * 0.005f
            val dy = (noise(n, shake + pass * 5 + 1) - 0.5f) * h * 0.005f
            n++
            if (first) path.moveTo(x + dx, y + dy) else path.lineTo(x + dx, y + dy)
        }
        put(points[0], points[1], true)
        for (i in 0 until points.size - 2 step 2) {
            val ax = points[i]
            val ay = points[i + 1]
            val bx = points[i + 2]
            val by = points[i + 3]
            val pieces = max(1, (hypot(bx - ax, by - ay) / (h * 0.03f)).toInt())
            for (j in 1..pieces) put(ax + (bx - ax) * j / pieces, ay + (by - ay) * j / pieces, false)
        }
        drawPath(path, color.copy(alpha = color.alpha * if (pass == 0) 0.75f else 0.4f), style = Stroke(h * 0.0036f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.ring(t: Float, color: Color, x: Float, y: Float, r: Float, from: Float = 0f, sweep: Float = 1.04f) {
    val points = FloatArray(34)
    for (i in 0 until 17) {
        val a = TAU * (from + sweep * i / 16f)
        points[i * 2] = x + r * cos(a)
        points[i * 2 + 1] = y + r * sin(a)
    }
    stroke(t, color, *points)
}

fun DrawScope.chalkboard(f: Frame, condition: Condition, moonDay: Int) {
    val w = size.width
    val h = size.height
    val t = f.t
    val state = f.state
    // The board takes a little of the sky's colour, so dawn, noon and night still differ.
    val board = lerp(Color(0xFF29463C), state.colors[2], 0.22f)
    drawRect(Brush.verticalGradient(listOf(lerp(board, Color.Black, 0.25f + state.darkness * 0.25f), lerp(board, Color.Black, state.darkness * 0.35f))))
    // Smudges left by the eraser.
    for (i in 0 until 14) {
        drawOval(Color.White.copy(alpha = 0.018f), Offset(noise(i, 1) * w - w * 0.1f, noise(i, 2) * h), Size(w * (0.12f + noise(i, 3) * 0.2f), h * 0.06f))
    }

    val dull = overcast(condition)
    if (state.darkness > 0.3f && dull < 0.3f) {
        for (i in 0 until 34) {
            val x = noise(i, 4) * w
            val y = noise(i, 5) * h * 0.55f
            val r = h * 0.006f * (0.7f + 0.5f * sin(t * 2f + i))
            val color = chalkWhite.copy(alpha = state.darkness * 0.8f)
            drawLine(color, Offset(x - r, y), Offset(x + r, y), 2f)
            drawLine(color, Offset(x, y - r), Offset(x, y + r), 2f)
        }
    }
    if (dull < 0.6f) {
        state.sun?.let {
            val at = arc(it)
            val r = h * 0.05f
            ring(t, chalkYellow, at.x, at.y, r)
            ring(t, chalkYellow, at.x, at.y, r * 0.8f, 0.3f, 0.6f)
            for (i in 0 until 12) {
                val a = i * TAU / 12 + t * 0.12f
                stroke(t, chalkYellow, at.x + cos(a) * r * 1.35f, at.y + sin(a) * r * 1.35f, at.x + cos(a) * r * 1.85f, at.y + sin(a) * r * 1.85f)
            }
        }
        state.moon?.let {
            val at = arc(it)
            val r = h * 0.045f
            val phase = ((moonDay - 1) / 29.5f).coerceIn(0.03f, 0.97f)
            ring(t, chalkWhite.copy(alpha = 0.35f), at.x, at.y, r)
            // The lit part is filled in with level strokes.
            for (i in -6..6) {
                val y = i / 7f * r
                val half = sqrt(r * r - y * y)
                val edge = half * cos(TAU * phase)
                val from = if (phase <= 0.5f) edge else -half
                val to = if (phase <= 0.5f) half else -edge
                stroke(t, chalkWhite, at.x + from, at.y + y, at.x + to, at.y + y)
            }
        }
    }

    val heavy = condition == Condition.RAIN || condition == Condition.STORM
    for (i in 0 until cloudCount(condition)) {
        val s = h * (0.026f + (i * 37 % 5) * 0.005f)
        val x = drift(i, t, w, s * 5)
        val y = h * (0.11f + (i * 29 % 10) * 0.033f)
        val color = if (heavy) Color(0xFFB4BCC8) else chalkWhite.copy(alpha = 0.75f)
        ring(t, color, x - s * 1.3f, y, s, 0.5f, 0.5f)
        ring(t, color, x, y - s * 0.3f, s * 1.4f, 0.52f, 0.46f)
        ring(t, color, x + s * 1.5f, y, s * 0.95f, 0.5f, 0.5f)
        stroke(t, color, x - s * 2.3f, y, x + s * 2.45f, y)
        if (heavy) stroke(t, color.copy(alpha = 0.5f), x - s * 1.6f, y - s * 0.4f, x + s * 1.6f, y - s * 0.4f)
    }
    if (!f.wet) {
        val lead = crossing(t, 46f, 0.15f)
        for (i in 0 until 4) {
            val x = lead - (i + 1) / 2 * w * 0.025f
            val y = h * 0.26f + (if (i % 2 == 0) 1 else -1) * (i + 1) / 2 * h * 0.025f
            val flap = sin(t * 6f + i) * h * 0.01f
            stroke(t, chalkWhite, x - h * 0.018f, y - flap, x, y, x + h * 0.018f, y - flap)
        }
    }

    // Mountains, then the meadow.
    stroke(t, chalkBlue, 0f, h * 0.79f, w * 0.13f, h * 0.66f, w * 0.27f, h * 0.81f, w * 0.45f, h * 0.60f, w * 0.64f, h * 0.83f, w * 0.79f, h * 0.68f, w, h * 0.80f)
    for ((x, y) in listOf(0.13f to 0.66f, 0.45f to 0.60f, 0.79f to 0.68f)) {
        stroke(t, chalkWhite, (x - 0.028f) * w, (y + 0.033f) * h, (x - 0.012f) * w, (y + 0.025f) * h, x * w, (y + 0.045f) * h, (x + 0.014f) * w, (y + 0.025f) * h, (x + 0.029f) * w, (y + 0.035f) * h)
    }
    stroke(t, chalkGreen, 0f, h * 0.90f, w * 0.18f, h * 0.855f, w * 0.40f, h * 0.905f, w * 0.68f, h * 0.87f, w, h * 0.91f)

    for ((i, x) in listOf(0.07f, 0.13f, 0.87f, 0.94f).withIndex()) {
        val base = h * (0.95f - i % 2 * 0.02f)
        val sway = sin(t * 0.9f * f.wind + i) * h * 0.006f * f.wind
        val top = base - h * 0.13f
        stroke(t, chalkBrown, x * w - h * 0.008f, base, x * w + sway, top + h * 0.03f)
        stroke(t, chalkBrown, x * w + h * 0.008f, base, x * w + sway, top + h * 0.03f)
        ring(t, chalkGreen, x * w + sway, top, h * 0.048f)
        ring(t, chalkGreen, x * w + sway, top, h * 0.028f, 0.4f, 0.55f)
    }
    // A house whose window is coloured in after dark, with smoke from the chimney.
    val hx = w * 0.64f
    val hy = h * 0.955f
    val s = h * 0.09f
    stroke(t, chalkWhite, hx - s, hy, hx - s, hy - s, hx + s, hy - s, hx + s, hy, hx - s, hy)
    stroke(t, chalkPink, hx - s * 1.2f, hy - s * 0.95f, hx, hy - s * 1.85f, hx + s * 1.2f, hy - s * 0.95f, hx - s * 1.2f, hy - s * 0.95f)
    stroke(t, chalkBrown, hx + s * 0.15f, hy, hx + s * 0.15f, hy - s * 0.6f, hx + s * 0.6f, hy - s * 0.6f, hx + s * 0.6f, hy)
    stroke(t, chalkYellow, hx - s * 0.7f, hy - s * 0.7f, hx - s * 0.2f, hy - s * 0.7f, hx - s * 0.2f, hy - s * 0.25f, hx - s * 0.7f, hy - s * 0.25f, hx - s * 0.7f, hy - s * 0.7f)
    if (state.darkness > 0.35f || heavy) {
        for (i in 1..5) {
            val y = hy - s * (0.7f - i * 0.075f)
            stroke(t, chalkYellow, hx - s * 0.68f, y, hx - s * 0.22f, y - s * 0.04f)
        }
    }
    for (puff in 0 until 3) {
        val rise = (t * 0.18f + puff / 3f) % 1f
        ring(t, chalkWhite.copy(alpha = (1f - rise) * 0.6f), hx + s * 0.6f + rise * h * 0.05f * f.wind, hy - s * 1.7f - rise * h * 0.11f, h * (0.008f + rise * 0.014f))
    }
    for ((i, x) in listOf(0.23f, 0.30f, 0.52f, 0.76f).withIndex()) {
        val y = h * (0.945f - i % 2 * 0.015f)
        val sway = sin(t * 1.2f * f.wind + i * 2f) * h * 0.006f
        val color = if (i % 2 == 0) chalkPink else chalkYellow
        stroke(t, chalkGreen, x * w, h * 0.99f, x * w + sway, y)
        for (p in 0 until 5) ring(t, color, x * w + sway + cos(p * TAU / 5) * h * 0.012f, y + sin(p * TAU / 5) * h * 0.012f, h * 0.007f)
    }
    // A stick cat walking past.
    val cx = crossing(t, 55f, 0.5f)
    val cy = h * 0.975f
    val c = h * 0.028f
    ring(t, chalkWhite, cx + c * 1.3f, cy - c * 1.2f, c * 0.45f)
    stroke(t, chalkWhite, cx + c, cy - c * 1.55f, cx + c * 1.05f, cy - c * 2f, cx + c * 1.3f, cy - c * 1.7f, cx + c * 1.6f, cy - c * 2f, cx + c * 1.65f, cy - c * 1.5f)
    stroke(t, chalkWhite, cx - c, cy - c * 0.9f, cx + c, cy - c * 0.9f)
    stroke(t, chalkWhite, cx - c, cy - c * 0.9f, cx - c * 1.6f, cy - c * 1.3f, cx - c * 1.5f + sin(t * 2f) * c * 0.3f, cy - c * 1.9f)
    for ((i, hip) in listOf(-0.9f, -0.5f, 0.5f, 0.9f).withIndex()) {
        val swing = sin(t * 7f + if (i % 2 == 0) 0f else PI.toFloat()) * c * 0.35f
        stroke(t, chalkWhite, cx + c * hip, cy - c * 0.9f, cx + c * hip + swing, cy)
    }

    val slant = if (condition == Condition.STORM) 0.4f else 0.18f
    val length = h * if (condition == Condition.DRIZZLE) 0.01f else 0.028f
    for (i in 0 until rainCount(condition, 100)) {
        val y = ((noise(i, 6) + t * (0.5f + noise(i, 7) * 0.4f)) % 1f) * h
        val x = ((noise(i, 8) + slant * y / w) % 1f) * w
        drawLine(chalkBlue.copy(alpha = 0.7f), Offset(x, y), Offset(x + length * slant, y + length), 2.5f, StrokeCap.Round)
    }
    if (condition == Condition.FOG) {
        for (i in 0 until 9) {
            val x = drift(i, t * 0.6f, w, w * 0.2f)
            val y = h * (0.58f + i * 0.043f)
            val points = FloatArray(18)
            for (j in 0 until 9) {
                points[j * 2] = x + j * w * 0.022f
                points[j * 2 + 1] = y + sin(j * 1.6f) * h * 0.008f
            }
            stroke(t, chalkWhite.copy(alpha = 0.45f), *points)
        }
    }
    if (condition == Condition.STORM && (t % 9f) < 0.5f) {
        val x = w * (0.2f + noise((t / 9f).toInt(), 9) * 0.6f)
        stroke(t, chalkYellow, x, h * 0.16f, x - h * 0.05f, h * 0.34f, x + h * 0.01f, h * 0.33f, x - h * 0.06f, h * 0.54f)
    }
    if (flashing(condition, t)) drawRect(Color.White.copy(alpha = 0.22f))
}
