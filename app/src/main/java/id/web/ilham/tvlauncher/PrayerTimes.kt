package id.web.ilham.tvlauncher

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.*

enum class Prayer { SUBUH, DZUHUR, ASHAR, MAGHRIB, ISYA }

/** Astronomical prayer times. Subuh at -20 degrees (Kemenag) or -18 (Muhammadiyah), Isya at -18, 2 minutes ihtiyat. */
object PrayerTimes {
    private const val IHTIYAT_MINUTES = 2.0

    fun of(
        date: LocalDate, latitude: Double, longitude: Double, utcOffsetHours: Double, subuhAngle: Double = 20.0,
        elevationMetres: Double = 0.0,
        /** The owner's own correction in minutes, to match the local mosque or timetable. */
        offsets: Map<Prayer, Int> = emptyMap(),
    ): Map<Prayer, LocalTime> {
        // Sun position at local noon (NOAA approximation).
        val days = date.toEpochDay() - LocalDate.of(2000, 1, 1).toEpochDay() - longitude / 360.0
        val g = Math.toRadians((357.529 + 0.98560028 * days).mod(360.0))
        val q = (280.459 + 0.98564736 * days).mod(360.0)
        val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)).mod(360.0))
        val e = Math.toRadians(23.439 - 0.00000036 * days)
        val declination = asin(sin(e) * sin(l))
        val ascension = (Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0).mod(24.0)
        val equationOfTime = (q / 15.0 - ascension + 12.0).mod(24.0) - 12.0
        val noon = 12.0 + utcOffsetHours - longitude / 15.0 - equationOfTime
        val phi = Math.toRadians(latitude)

        fun hoursFromNoon(altitudeDegrees: Double): Double {
            val c = (sin(Math.toRadians(altitudeDegrees)) - sin(phi) * sin(declination)) / (cos(phi) * cos(declination))
            return Math.toDegrees(acos(c.coerceIn(-1.0, 1.0))) / 15.0
        }

        // Shadow as long as the object plus its noon shadow.
        val asharAltitude = Math.toDegrees(atan(1.0 / (1.0 + tan(abs(phi - declination)))))

        fun time(hours: Double): LocalTime {
            val minutes = ceil(hours * 60.0 + IHTIYAT_MINUTES).toInt().mod(24 * 60)
            return LocalTime.of(minutes / 60, minutes % 60)
        }
        val calculated = mapOf(
            Prayer.SUBUH to time(noon - hoursFromNoon(-subuhAngle)),
            Prayer.DZUHUR to time(noon),
            Prayer.ASHAR to time(noon + hoursFromNoon(asharAltitude)),
            Prayer.MAGHRIB to time(noon + hoursFromNoon(-(0.833 + 0.0347 * sqrt(elevationMetres.coerceAtLeast(0.0))))),
            Prayer.ISYA to time(noon + hoursFromNoon(-18.0)),
        )
        return calculated.mapValues { (prayer, at) -> at.plusMinutes((offsets[prayer] ?: 0).toLong()) }
    }
}
