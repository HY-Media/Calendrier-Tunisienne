package com.example.core.prayer

import com.example.core.date.GregorianDate
import com.example.core.date.TUNIS_TIME_ZONE
import com.example.core.i18n.AppStrings
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class TunisiaRegion(
    val id: String,
    val nameFr: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameFr
}

enum class PrayerCalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double,
    val dhuhrOffsetMinutes: Double = 1.0,
    val maghribOffsetMinutes: Double = 2.0
) {
    TUNISIA_MINISTRY(fajrAngle = 18.0, ishaAngle = 18.0, dhuhrOffsetMinutes = 2.0, maghribOffsetMinutes = 2.0),
    MWL(fajrAngle = 18.0, ishaAngle = 17.0, dhuhrOffsetMinutes = 1.0, maghribOffsetMinutes = 1.0),
    EGYPTIAN(fajrAngle = 19.5, ishaAngle = 17.5, dhuhrOffsetMinutes = 1.0, maghribOffsetMinutes = 1.0);

    fun displayName(isArabic: Boolean): String = when (this) {
        TUNISIA_MINISTRY -> AppStrings.t(isArabic, "Tunisie (18° / 18°)", "تونس (18° / 18°)")
        MWL -> AppStrings.t(isArabic, "Ligue Islamique (18° / 17°)", "رابطة العالم الإسلامي (18° / 17°)")
        EGYPTIAN -> AppStrings.t(isArabic, "Égypte (19.5° / 17.5°)", "المصرية (19.5° / 17.5°)")
    }
}

enum class PrayerType {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;

    fun displayName(isArabic: Boolean): String = when (this) {
        FAJR -> AppStrings.t(isArabic, "Fajr", "الفجر")
        SUNRISE -> AppStrings.t(isArabic, "Chourouk", "الشروق")
        DHUHR -> AppStrings.t(isArabic, "Dhuhr", "الظهر")
        ASR -> AppStrings.t(isArabic, "Asr", "العصر")
        MAGHRIB -> AppStrings.t(isArabic, "Maghrib", "المغرب")
        ISHA -> AppStrings.t(isArabic, "Isha", "العشاء")
    }
}

data class DailyPrayerTimes(
    val date: GregorianDate,
    val region: TunisiaRegion,
    val method: PrayerCalculationMethod,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
) {
    fun minutesFor(type: PrayerType): Int = when (type) {
        PrayerType.FAJR -> fajrMinutes
        PrayerType.SUNRISE -> sunriseMinutes
        PrayerType.DHUHR -> dhuhrMinutes
        PrayerType.ASR -> asrMinutes
        PrayerType.MAGHRIB -> maghribMinutes
        PrayerType.ISHA -> ishaMinutes
    }

    fun formatted(type: PrayerType): String = formatMinutes(minutesFor(type))

    /** The five obligatory daily prayers in chronological order. */
    fun mainPrayers(): List<Pair<PrayerType, String>> = listOf(
        PrayerType.FAJR to formatted(PrayerType.FAJR),
        PrayerType.DHUHR to formatted(PrayerType.DHUHR),
        PrayerType.ASR to formatted(PrayerType.ASR),
        PrayerType.MAGHRIB to formatted(PrayerType.MAGHRIB),
        PrayerType.ISHA to formatted(PrayerType.ISHA)
    )

    /** Returns the next obligatory prayer and minutes remaining relative to [nowMinutesOfDay]. */
    fun nextPrayer(nowMinutesOfDay: Int): Pair<PrayerType, Int> {
        val list = listOf(
            PrayerType.FAJR,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )
        for (type in list) {
            val mins = minutesFor(type)
            if (mins > nowMinutesOfDay) {
                return type to (mins - nowMinutesOfDay)
            }
        }
        // After Isha -> next prayer is tomorrow's Fajr
        val tomorrowFajr = PrayerTimesEngine.calculate(date.plusDays(1), region, method).fajrMinutes
        return PrayerType.FAJR to ((24 * 60 - nowMinutesOfDay) + tomorrowFajr)
    }

    companion object {
        fun formatMinutes(totalMinutes: Int): String {
            val wrapped = Math.floorMod(totalMinutes, 24 * 60)
            val h = wrapped / 60
            val m = wrapped % 60
            return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
        }
    }
}

object PrayerTimesEngine {

    /** UTC offset in hours for Africa/Tunis (CET = UTC+1, no DST observed). */
    private const val TUNIS_UTC_OFFSET_HOURS = 1.0

    val REGIONS: List<TunisiaRegion> = listOf(
        TunisiaRegion("tunis", "Tunis", "تونس", 36.8065, 10.1815),
        TunisiaRegion("ariana", "Ariana", "أريانة", 36.8665, 10.1647),
        TunisiaRegion("ben_arous", "Ben Arous", "بن عروس", 36.7531, 10.2189),
        TunisiaRegion("manouba", "Manouba", "منوبة", 36.8081, 10.0972),
        TunisiaRegion("nabeul", "Nabeul", "نابل", 36.4513, 10.7357),
        TunisiaRegion("zaghouan", "Zaghouan", "زغوان", 36.4029, 10.1429),
        TunisiaRegion("bizerte", "Bizerte", "بنزرت", 37.2744, 9.8739),
        TunisiaRegion("beja", "Béja", "باجة", 36.7256, 9.1817),
        TunisiaRegion("jendouba", "Jendouba", "جندوبة", 36.5011, 8.7802),
        TunisiaRegion("kef", "Le Kef", "الكاف", 36.1826, 8.7148),
        TunisiaRegion("siliana", "Siliana", "سليانة", 36.0849, 9.3708),
        TunisiaRegion("sousse", "Sousse", "سوسة", 35.8256, 10.6369),
        TunisiaRegion("monastir", "Monastir", "المنستير", 35.7643, 10.8113),
        TunisiaRegion("mahdia", "Mahdia", "المهدية", 35.5047, 11.0622),
        TunisiaRegion("sfax", "Sfax", "صفاقس", 34.7406, 10.7603),
        TunisiaRegion("kairouan", "Kairouan", "القيروان", 35.6781, 10.0963),
        TunisiaRegion("kasserine", "Kasserine", "القصرين", 35.1676, 8.8365),
        TunisiaRegion("sidi_bouzid", "Sidi Bouzid", "سيدي بوزيد", 35.0382, 9.4849),
        TunisiaRegion("gabes", "Gabès", "قابس", 33.8815, 10.0982),
        TunisiaRegion("medenine", "Médenine", "مدنين", 33.3549, 10.5055),
        TunisiaRegion("tataouine", "Tataouine", "تطاوين", 32.9297, 10.4518),
        TunisiaRegion("gafsa", "Gafsa", "قفصة", 34.4250, 8.7842),
        TunisiaRegion("tozeur", "Tozeur", "توزر", 33.9197, 8.1335),
        TunisiaRegion("kebili", "Kébili", "قبلي", 33.7044, 8.9690)
    )

    fun regionById(id: String): TunisiaRegion =
        REGIONS.firstOrNull { it.id == id } ?: REGIONS.first()

    fun currentMinutesInTunis(): Int {
        val cal = Calendar.getInstance(TUNIS_TIME_ZONE)
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /**
     * Computes daily prayer times offline using astronomical solar position formulas
     * (declination & equation of time) for the given date and Tunisian governorate.
     */
    fun calculate(
        date: GregorianDate,
        region: TunisiaRegion,
        method: PrayerCalculationMethod = PrayerCalculationMethod.TUNISIA_MINISTRY
    ): DailyPrayerTimes {
        val jd = julianDateAtMidnightUtc(date.year, date.month, date.day) - region.longitude / (15.0 * 24.0)

        // Compute solar parameters at noon approximation for maximum accuracy
        val (eqTimeNoon, declNoon) = sunPosition(jd + 0.5)
        val transitHours = 12.0 + TUNIS_UTC_OFFSET_HOURS - region.longitude / 15.0 - eqTimeNoon

        val dhuhrHours = transitHours + method.dhuhrOffsetMinutes / 60.0

        // Sunrise & Maghrib (solar elevation = -0.833° for atmospheric refraction + solar radius)
        val sunriseOffset = hourAngle(region.latitude, declNoon, -0.833)
        val sunriseHours = transitHours - sunriseOffset
        val maghribHours = transitHours + sunriseOffset + method.maghribOffsetMinutes / 60.0

        // Fajr (recomputed slightly before sunrise)
        val (_, declFajr) = sunPosition(jd + (transitHours - 5.5) / 24.0)
        val fajrOffset = hourAngle(region.latitude, declFajr, -method.fajrAngle)
        val fajrHours = transitHours - fajrOffset

        // Asr (standard shadow factor = 1: Shafi'i / Maliki, used in Tunisia)
        val asrAngle = asrElevationDegrees(region.latitude, declNoon, shadowFactor = 1.0)
        val asrOffset = hourAngle(region.latitude, declNoon, asrAngle)
        val asrHours = transitHours + asrOffset

        // Isha
        val (_, declIsha) = sunPosition(jd + (transitHours + 6.5) / 24.0)
        val ishaOffset = hourAngle(region.latitude, declIsha, -method.ishaAngle)
        val ishaHours = transitHours + ishaOffset

        return DailyPrayerTimes(
            date = date,
            region = region,
            method = method,
            fajrMinutes = toRoundedMinutes(fajrHours),
            sunriseMinutes = toRoundedMinutes(sunriseHours),
            dhuhrMinutes = toRoundedMinutes(dhuhrHours),
            asrMinutes = toRoundedMinutes(asrHours),
            maghribMinutes = toRoundedMinutes(maghribHours),
            ishaMinutes = toRoundedMinutes(ishaHours)
        )
    }

    private fun toRoundedMinutes(hours: Double): Int {
        val mins = kotlin.math.round(hours * 60.0).toInt()
        return Math.floorMod(mins, 24 * 60)
    }

    private fun julianDateAtMidnightUtc(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    /** Returns Pair(equationOfTimeHours, solarDeclinationDegrees). */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = normalizeDegrees(357.529 + 0.98560028 * d)
        val q = normalizeDegrees(280.459 + 0.98564736 * d)
        val l = normalizeDegrees(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val raRad = atan2(cosDeg(e) * sinDeg(l), cosDeg(l))
        val raHours = normalizeHours(Math.toDegrees(raRad) / 15.0)
        val declDeg = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
        val eqTime = q / 15.0 - raHours
        // Keep eqTime in [-0.5, 0.5] hours (wrap around 24h boundary)
        val eqWrapped = when {
            eqTime > 12.0 -> eqTime - 24.0
            eqTime < -12.0 -> eqTime + 24.0
            else -> eqTime
        }
        return eqWrapped to declDeg
    }

    private fun asrElevationDegrees(latDeg: Double, declDeg: Double, shadowFactor: Double): Double {
        val term = shadowFactor + tanDeg(abs(latDeg - declDeg))
        return Math.toDegrees(atan(1.0 / term))
    }

    /** Returns the hour angle offset (in hours) for a given solar altitude angle in degrees. */
    private fun hourAngle(latDeg: Double, declDeg: Double, altitudeDeg: Double): Double {
        val numerator = sinDeg(altitudeDeg) - sinDeg(latDeg) * sinDeg(declDeg)
        val denominator = cosDeg(latDeg) * cosDeg(declDeg)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosH)) / 15.0
    }

    private fun normalizeDegrees(angle: Double): Double {
        val r = angle % 360.0
        return if (r < 0.0) r + 360.0 else r
    }

    private fun normalizeHours(hours: Double): Double {
        val r = hours % 24.0
        return if (r < 0.0) r + 24.0 else r
    }

    private fun sinDeg(deg: Double): Double = sin(deg * PI / 180.0)
    private fun cosDeg(deg: Double): Double = cos(deg * PI / 180.0)
    private fun tanDeg(deg: Double): Double = tan(deg * PI / 180.0)
}
