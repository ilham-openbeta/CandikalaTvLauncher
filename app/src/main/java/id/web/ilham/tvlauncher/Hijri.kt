package id.web.ilham.tvlauncher

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class HijriDay(val day: Int, val month: Int, val year: Int, val official: Boolean)

/**
 * Muhammadiyah's KHGT calendar. 1448 H comes from khgt.muhammadiyah.or.id; dates outside that table fall back
 * to Umm al-Qura, which can differ by a day. Add the next year's month starts here when published.
 */
object Hijri {
    private const val TABLE_YEAR = 1448
    private val monthStarts = listOf(
        "2026-06-16", "2026-07-15", "2026-08-14", "2026-09-12", "2026-10-12", "2026-11-10",
        "2026-12-10", "2027-01-09", "2027-02-08", "2027-03-09", "2027-04-08", "2027-05-07",
    ).map(LocalDate::parse)
    private val tableEnd = monthStarts.last().plusDays(29)

    fun of(date: LocalDate): HijriDay {
        if (date >= monthStarts.first() && date <= tableEnd) {
            val index = monthStarts.indexOfLast { it <= date }
            return HijriDay(ChronoUnit.DAYS.between(monthStarts[index], date).toInt() + 1, index + 1, TABLE_YEAR, true)
        }
        val h = HijrahDate.from(date)
        return HijriDay(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR), false)
    }

    /** The next Gregorian date, today included, that falls on this Hijri day and month. */
    fun next(from: LocalDate, month: Int, day: Int): LocalDate {
        val inTable = monthStarts[month - 1].plusDays(day - 1L)
        if (inTable >= from) return inTable
        var year = HijrahDate.from(from).get(ChronoField.YEAR)
        while (true) {
            val candidate = LocalDate.from(java.time.chrono.HijrahChronology.INSTANCE.date(year, month, day))
            if (candidate >= from && candidate > tableEnd) return candidate
            year++
        }
    }
}
