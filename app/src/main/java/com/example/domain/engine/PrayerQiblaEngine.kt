package com.example.domain.engine

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerCalcMethod(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Double?
) {
    KARACHI("karachi", "Karachi (BD 18°)", "করাচি (বাংলাদেশ ১৮°)", 18.0, 18.0, null),
    MWL("mwl", "MWL (18°/17°)", "MWL (১৮°/১৭°)", 18.0, 17.0, null),
    ISNA("isna", "ISNA (15°)", "ISNA (১৫°)", 15.0, 15.0, null),
    UMM_AL_QURA("makkah", "Umm al-Qura", "উম্মুল কুরা", 18.5, null, 90.0)
}

enum class AsrMadhhab(val shadowFactor: Double) {
    HANAFI(2.0),
    STANDARD(1.0)
}

data class PrayerCityPreset(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double
)

data class PrayerTimesResult(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val qiblaDegrees: Double,
    val qiblaCardinal: String,
    val distanceToKaabaKm: Int
)

object PrayerCityCatalog {
    val presets: List<PrayerCityPreset> = listOf(
        PrayerCityPreset("dhaka", "Dhaka", "ঢাকা", 23.8103, 90.4125, 6.0),
        PrayerCityPreset("chattogram", "Chattogram", "চট্টগ্রাম", 22.3569, 91.7832, 6.0),
        PrayerCityPreset("sylhet", "Sylhet", "সিলেট", 24.8949, 91.8687, 6.0),
        PrayerCityPreset("rajshahi", "Rajshahi", "রাজশাহী", 24.3745, 88.6042, 6.0),
        PrayerCityPreset("khulna", "Khulna", "খুলনা", 22.8456, 89.5403, 6.0),
        PrayerCityPreset("barishal", "Barishal", "বরিশাল", 22.7010, 90.3535, 6.0),
        PrayerCityPreset("rangpur", "Rangpur", "রংপুর", 25.7439, 89.2752, 6.0),
        PrayerCityPreset("mymensingh", "Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203, 6.0),
        PrayerCityPreset("makkah", "Makkah", "মক্কা", 21.4225, 39.8262, 3.0),
        PrayerCityPreset("madinah", "Madinah", "মদিনা", 24.4672, 39.6111, 3.0),
        PrayerCityPreset("london", "London", "লন্ডন", 51.5074, -0.1278, 0.0),
        PrayerCityPreset("new_york", "New York", "নিউ ইয়র্ক", 40.7128, -74.0060, -5.0)
    )
}

class PrayerQiblaEngine {

    private companion object {
        const val KAABA_LAT = 21.4225
        const val KAABA_LNG = 39.8262
        const val EARTH_RADIUS_KM = 6371.0
    }

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        utcOffsetHours: Double,
        method: PrayerCalcMethod,
        madhhab: AsrMadhhab
    ): PrayerTimesResult? {
        if (!latitude.isFinite() || !longitude.isFinite() || !utcOffsetHours.isFinite() ||
            latitude !in -89.9..89.9 || longitude !in -180.0..180.0 || utcOffsetHours !in -14.0..14.0
        ) {
            return null
        }

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)
        val (declination, eqTime) = sunPosition(jd + 0.5)

        val dhuhr = 12.0 + utcOffsetHours - longitude / 15.0 - eqTime
        val sunriseDiff = hourAngleForAltitude(-0.8333, latitude, declination) / 15.0
        val sunrise = dhuhr - sunriseDiff
        val maghrib = dhuhr + sunriseDiff

        val fajr = dhuhr - hourAngleForAltitude(-method.fajrAngle, latitude, declination) / 15.0

        val latRad = degToRad(latitude)
        val decRad = degToRad(declination)
        val asrAltDeg = radToDeg(atan(1.0 / (madhhab.shadowFactor + tan(abs(latRad - decRad)))))
        val asr = dhuhr + hourAngleForAltitude(asrAltDeg, latitude, declination) / 15.0

        val isha = if (method.ishaMinutesAfterMaghrib != null) {
            maghrib + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            val angle = method.ishaAngle ?: 18.0
            dhuhr + hourAngleForAltitude(-angle, latitude, declination) / 15.0
        }

        val bearing = qiblaBearing(latitude, longitude)
        val distKm = distanceToKaabaKm(latitude, longitude)

        return PrayerTimesResult(
            fajr = formatClock(fajr),
            sunrise = formatClock(sunrise),
            dhuhr = formatClock(dhuhr),
            asr = formatClock(asr),
            maghrib = formatClock(maghrib),
            isha = formatClock(isha),
            qiblaDegrees = (bearing * 10.0).roundToInt() / 10.0,
            qiblaCardinal = cardinalDirection(bearing),
            distanceToKaabaKm = distKm
        )
    }

    fun qiblaBearing(latitude: Double, longitude: Double): Double {
        val phi1 = degToRad(latitude)
        val phi2 = degToRad(KAABA_LAT)
        val dLambda = degToRad(KAABA_LNG - longitude)
        val y = sin(dLambda)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(dLambda)
        val raw = radToDeg(atan2(y, x))
        return ((raw % 360.0) + 360.0) % 360.0
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val phi1 = degToRad(latitude)
        val phi2 = degToRad(KAABA_LAT)
        val dPhi = degToRad(KAABA_LAT - latitude)
        val dLambda = degToRad(KAABA_LNG - longitude)
        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt()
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
        val l = fixAngle(q + 1.915 * sin(degToRad(g)) + 0.020 * sin(degToRad(2.0 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cos(degToRad(e)) * sin(degToRad(l)), cos(degToRad(l)))) / 15.0
        val dec = radToDeg(asin(sin(degToRad(e)) * sin(degToRad(l))))
        var eqt = q / 15.0 - fixHour(ra)
        while (eqt > 12.0) eqt -= 24.0
        while (eqt < -12.0) eqt += 24.0
        return dec to eqt
    }

    private fun hourAngleForAltitude(altitudeDeg: Double, latitude: Double, declination: Double): Double {
        val cosT = (sin(degToRad(altitudeDeg)) - sin(degToRad(latitude)) * sin(degToRad(declination))) /
            (cos(degToRad(latitude)) * cos(degToRad(declination)))
        return radToDeg(acos(cosT.coerceIn(-1.0, 1.0)))
    }

    private fun formatClock(hoursRaw: Double): String {
        val norm = ((hoursRaw % 24.0) + 24.0) % 24.0
        val totalMinutes = (norm * 60.0).roundToInt()
        val h24 = (totalMinutes / 60) % 24
        val min = totalMinutes % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "${h12.toString().padStart(2, '0')}:${min.toString().padStart(2, '0')} $amPm"
    }

    private fun cardinalDirection(deg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
        return dirs[idx]
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI
    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0
}
