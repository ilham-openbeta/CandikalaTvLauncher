package id.web.ilham.tvlauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Expected values come from the reference screen: Salatiga, Thursday 12 November 2026. */
class CalendarTest {
    private val date = LocalDate.of(2026, 11, 12)

    @Test
    fun offsetsMoveOnlyTheirOwnPrayer() {
        val date = LocalDate.of(2026, 12, 27)
        val plain = PrayerTimes.of(date, -7.3305, 110.5084, 7.0)
        val moved = PrayerTimes.of(date, -7.3305, 110.5084, 7.0, offsets = mapOf(Prayer.SUBUH to 3, Prayer.ISYA to -2))
        assertEquals(plain.getValue(Prayer.SUBUH).plusMinutes(3), moved.getValue(Prayer.SUBUH))
        assertEquals(plain.getValue(Prayer.ISYA).minusMinutes(2), moved.getValue(Prayer.ISYA))
        assertEquals(plain.getValue(Prayer.MAGHRIB), moved.getValue(Prayer.MAGHRIB))
    }

    @Test
    fun prayerTimesMatchReference() {
        val times = PrayerTimes.of(date, -7.3305, 110.5084, 7.0, elevationMetres = 600.0)
        val expected = mapOf(
            Prayer.SUBUH to "03:50", Prayer.DZUHUR to "11:26", Prayer.ASHAR to "14:45",
            Prayer.MAGHRIB to "17:43", Prayer.ISYA to "18:51",
        )
        expected.forEach { (prayer, value) ->
            val difference = abs(ChronoUnit.MINUTES.between(LocalTime.parse(value), times.getValue(prayer)))
            assertTrue("$prayer ${times[prayer]} vs $value", difference <= 2)
        }
    }

    @Test
    fun muhammadiyahSubuhIsLater() {
        val minutes = ChronoUnit.MINUTES.between(
            PrayerTimes.of(date, -7.3305, 110.5084, 7.0).getValue(Prayer.SUBUH),
            PrayerTimes.of(date, -7.3305, 110.5084, 7.0, 18.0).getValue(Prayer.SUBUH),
        )
        assertTrue("$minutes", minutes in 7..9)
    }

    @Test
    fun sunAndMoonFollowTheDay() {
        val times = PrayerTimes.of(date, -7.3305, 110.5084, 7.0, elevationMetres = 600.0)
        val noon = DayCycle.at(11 * 60 + 25, times)
        assertEquals(0.5f, noon.sun!!, 0.03f)
        assertEquals(null, noon.moon)
        assertEquals(0f, noon.darkness, 0f)
        val midnight = DayCycle.at(0, times)
        assertEquals(null, midnight.sun)
        assertTrue(midnight.moon!! in 0.4f..0.6f)
        assertEquals(1f, midnight.darkness, 0f)
    }

    @Test
    fun skyChangesGradually() {
        val times = PrayerTimes.of(date, -7.3305, 110.5084, 7.0, elevationMetres = 600.0)
        for (minute in 0 until 24 * 60) {
            val step = DayCycle.at(minute + 1, times).colors[2].red - DayCycle.at(minute, times).colors[2].red
            assertTrue("jump at $minute", abs(step) < 0.05f)
        }
    }

    @Test
    fun weatherCodesMapToScenes() {
        assertEquals(Condition.CLEAR, conditionOf(null))
        assertEquals(Condition.FOG, conditionOf(45))
        assertEquals(Condition.RAIN, conditionOf(63))
        assertEquals(Condition.STORM, conditionOf(95))
    }

    @Test
    fun ayahChangesDaily() {
        assertTrue(Ayahs.reference(date) != Ayahs.reference(date.plusDays(1)))
        assertEquals(Ayahs.reference(date), Ayahs.reference(date))
    }

    @Test
    fun hijriDateAndCountdownsMatchReference() {
        assertEquals(HijriDay(3, 6, 1448, true), Hijri.of(date))
        assertEquals(88, ChronoUnit.DAYS.between(date, Hijri.next(date, 9, 1)))
        assertEquals(117, ChronoUnit.DAYS.between(date, Hijri.next(date, 10, 1)))
        assertEquals(185, ChronoUnit.DAYS.between(date, Hijri.next(date, 12, 10)))
    }

    @Test
    fun countdownRollsOverAfterTheEvent() {
        assertTrue(Hijri.next(LocalDate.of(2027, 3, 10), 10, 1).year == 2028)
    }
}
