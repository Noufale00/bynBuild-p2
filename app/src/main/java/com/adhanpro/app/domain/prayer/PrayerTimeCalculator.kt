package com.adhanpro.app.domain.prayer

import com.adhanpro.app.domain.model.CalculationMethod
import com.adhanpro.app.domain.model.DailyPrayerTimes
import com.adhanpro.app.domain.model.Madhhab
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

/**
 * Real astronomical prayer times calculator based on NOAA / Jean Meeus solar equations.
 * Computes Fajr, Sunrise, Dhuhr, Asr (Shafi'i / Hanafi), Maghrib, and Isha for any
 * coordinate, date, timezone (including DST), calculation method, and madhhab.
 */
object PrayerTimeCalculator {

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        method: CalculationMethod,
        madhhab: Madhhab
    ): DailyPrayerTimes {
        val zonedMidday = date.atTime(12, 0).atZone(zoneId)
        val timeZoneOffsetHours = zonedMidday.offset.totalSeconds / 3600.0

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        // Compute solar parameters around midday
        val (declMid, eqTimeMid) = sunPosition(jd + 0.5)

        // Dhuhr (solar transit)
        val dhuhrHours = 12.0 + timeZoneOffsetHours - (longitude / 15.0) - eqTimeMid

        // Sunrise & Maghrib (0.833 degrees solar depression for refraction + solar radius)
        val sunriseAngle = 0.833
        val sunriseHours = computeHourAngleTime(
            latitude = latitude,
            declination = declMid,
            angle = sunriseAngle,
            dhuhrHours = dhuhrHours,
            isMorning = true
        )
        val maghribHours = computeHourAngleTime(
            latitude = latitude,
            declination = declMid,
            angle = sunriseAngle,
            dhuhrHours = dhuhrHours,
            isMorning = false
        )

        // Fajr
        val fajrHours = computeHourAngleTime(
            latitude = latitude,
            declination = declMid,
            angle = method.fajrAngle,
            dhuhrHours = dhuhrHours,
            isMorning = true
        ) ?: (sunriseHours?.minus(1.5) ?: 4.5)

        // Asr (shadow length = shadowFactor + tan(|lat - decl|))
        val asrHours = computeAsrTime(
            latitude = latitude,
            declination = declMid,
            shadowFactor = madhhab.shadowFactor,
            dhuhrHours = dhuhrHours
        )

        // Isha
        val ishaHours = if (method.ishaMinutesAfterMaghrib != null && maghribHours != null) {
            maghribHours + (method.ishaMinutesAfterMaghrib / 60.0)
        } else {
            val angle = method.ishaAngle ?: 17.0
            computeHourAngleTime(
                latitude = latitude,
                declination = declMid,
                angle = angle,
                dhuhrHours = dhuhrHours,
                isMorning = false
            ) ?: (maghribHours?.plus(1.5) ?: 20.0)
        }

        return DailyPrayerTimes(
            fajr = hoursToLocalDateTime(date, fajrHours),
            sunrise = hoursToLocalDateTime(date, sunriseHours ?: 6.0),
            dhuhr = hoursToLocalDateTime(date, dhuhrHours),
            asr = hoursToLocalDateTime(date, asrHours),
            maghrib = hoursToLocalDateTime(date, maghribHours ?: 18.0),
            isha = hoursToLocalDateTime(date, ishaHours)
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))

        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqTime = (q / 15.0) - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        return decl to eqTime
    }

    private fun computeHourAngleTime(
        latitude: Double,
        declination: Double,
        angle: Double,
        dhuhrHours: Double,
        isMorning: Boolean
    ): Double? {
        val numerator = -sinDeg(angle) - sinDeg(latitude) * sinDeg(declination)
        val denominator = cosDeg(latitude) * cosDeg(declination)
        if (abs(denominator) < 1e-9) return null
        val cosH = numerator / denominator
        if (cosH < -1.0 || cosH > 1.0) return null
        val hourAngle = acosDeg(cosH) / 15.0
        return if (isMorning) dhuhrHours - hourAngle else dhuhrHours + hourAngle
    }

    private fun computeAsrTime(
        latitude: Double,
        declination: Double,
        shadowFactor: Int,
        dhuhrHours: Double
    ): Double {
        val latDiffRad = Math.toRadians(abs(latitude - declination))
        val angleRad = atan(1.0 / (shadowFactor + tan(latDiffRad)))
        val angleDeg = Math.toDegrees(angleRad)
        val numerator = sinDeg(angleDeg) - sinDeg(latitude) * sinDeg(declination)
        val denominator = cosDeg(latitude) * cosDeg(declination)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        val hourAngle = acosDeg(cosH) / 15.0
        return dhuhrHours + hourAngle
    }

    private fun hoursToLocalDateTime(date: LocalDate, hours: Double): LocalDateTime {
        val normalized = fixHour(hours)
        val totalMinutes = (normalized * 60.0).roundToInt()
        val h = (totalMinutes / 60).coerceIn(0, 23)
        val m = (totalMinutes % 60).coerceIn(0, 59)
        return LocalDateTime.of(date, LocalTime.of(h, m))
    }

    private fun sinDeg(deg: Double) = sin(Math.toRadians(deg))
    private fun cosDeg(deg: Double) = cos(Math.toRadians(deg))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(a: Double): Double {
        val res = a - 24.0 * floor(a / 24.0)
        return if (res < 0) res + 24.0 else res
    }
}
