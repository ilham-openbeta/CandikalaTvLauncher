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
    fun wallpaperFollowsTheDay() {
        val times = PrayerTimes.of(date, -7.3305, 110.5084, 7.0)
        fun at(value: String) = Sky.at(LocalTime.parse(value), times)
        assertEquals(Sky.NIGHT, at("02:00"))
        assertEquals(Sky.DAWN, at("04:30"))
        assertEquals(Sky.MORNING, at("08:00"))
        assertEquals(Sky.DAY, at("12:00"))
        assertEquals(Sky.SUNSET, at("16:00"))
        assertEquals(Sky.NIGHT, at("22:00"))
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
