package id.web.ilham.tvlauncher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.time.LocalTime

/** What the wallpaper setting can show: follow the clock, or stay at one time of day. */
enum class Sky(val fixedMinute: Int?) {
    AUTO(null), DAWN(5 * 60 + 15), MORNING(8 * 60), DAY(12 * 60), SUNSET(17 * 60 + 25), NIGHT(22 * 60),
}

data class SkyState(
    /** Gradient from the top of the screen down. */
    val colors: List<Color>,
    /** Colour of the silhouettes. */
    val ink: Color,
    /** 0 in daylight, 1 in full night: drives stars, fireflies and which animals are out. */
    val darkness: Float,
    /** Position along the arc, 0 rising to 1 setting; null while below the horizon. */
    val sun: Float?,
    val moon: Float?,
)

/** A continuous day and night cycle anchored to the day's prayer times. */
object DayCycle {
    private class Key(val minute: Int, val colors: List<Color>, val ink: Color, val darkness: Float)

    private val night = listOf(Color(0xFF03040A), Color(0xFF080D1C), Color(0xFF101A36), Color(0xFF1B2850), Color(0xFF2E3A66))
    private val dawn = listOf(Color(0xFF111B3C), Color(0xFF33356B), Color(0xFF7A4E7E), Color(0xFFD9777A), Color(0xFFF7B578))
    private val morning = listOf(Color(0xFF14487A), Color(0xFF2A6FA8), Color(0xFF4F98C4), Color(0xFF8CC0D6), Color(0xFFF2D7A0))
    private val day = listOf(Color(0xFF0B3C78), Color(0xFF125A9E), Color(0xFF2479B8), Color(0xFF4A9CCB), Color(0xFF93C7DC))
    private val sunset = listOf(Color(0xFF2E1E40), Color(0xFF6E2C55), Color(0xFFC4484A), Color(0xFFEE6B2F), Color(0xFFFFB321))

    fun minuteOf(time: LocalTime) = time.hour * 60 + time.minute

    fun at(minute: Int, prayers: Map<Prayer, LocalTime>): SkyState {
        val subuh = minuteOf(prayers.getValue(Prayer.SUBUH))
        val noon = minuteOf(prayers.getValue(Prayer.DZUHUR))
        val maghrib = minuteOf(prayers.getValue(Prayer.MAGHRIB))
        val isya = minuteOf(prayers.getValue(Prayer.ISYA))
        // Sunrise mirrors sunset around noon.
        val sunrise = 2 * noon - maghrib
        val keys = listOf(
            Key(0, night, Color(0xFF010205), 1f),
            Key(subuh - 20, night, Color(0xFF010205), 1f),
            Key(sunrise - 10, dawn, Color(0xFF0D0A14), 0.35f),
            Key(sunrise + 120, morning, Color(0xFF0C241F), 0f),
            Key(noon, day, Color(0xFF082019), 0f),
            Key(maghrib - 150, day, Color(0xFF082019), 0f),
            Key(maghrib - 20, sunset, Color(0xFF12070A), 0.15f),
            Key(isya + 20, night, Color(0xFF010205), 1f),
            Key(24 * 60, night, Color(0xFF010205), 1f),
        )
        val now = minute.mod(24 * 60)
        val next = keys.indexOfFirst { it.minute > now }.coerceAtLeast(1)
        val a = keys[next - 1]
        val b = keys[next]
        val f = if (b.minute == a.minute) 0f else ((now - a.minute).toFloat() / (b.minute - a.minute)).coerceIn(0f, 1f)
        val sun = if (now in sunrise..maghrib) (now - sunrise).toFloat() / (maghrib - sunrise) else null
        val nightLength = 24 * 60 - (maghrib - sunrise)
        val moon = if (sun == null) (now - maghrib).mod(24 * 60).toFloat() / nightLength else null
        return SkyState(a.colors.zip(b.colors) { x, y -> lerp(x, y, f) }, lerp(a.ink, b.ink, f), a.darkness + (b.darkness - a.darkness) * f, sun, moon)
    }
}
