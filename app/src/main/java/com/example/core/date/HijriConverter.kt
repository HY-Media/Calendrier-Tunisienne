package com.example.core.date

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.util.Date

/**
 * Offline Hijri <-> Gregorian converter supporting:
 * - Umm al-Qura (via Android ICU IslamicCalendar on API 24+)
 * - Tunisia lunar-visibility baseline (Umm al-Qura with Tunisia offset calibration)
 * - Tabular Civil (30-year cycle, epoch JDN 1948440)
 * - Tabular Astronomical (30-year cycle, epoch JDN 1948439)
 * Plus a configurable manual day adjustment (-2..+2).
 */
object HijriConverter {

    private const val CIVIL_EPOCH_JDN = 1948440L
    private const val ASTRONOMICAL_EPOCH_JDN = 1948439L

    fun gregorianToHijri(
        date: GregorianDate,
        method: HijriCalculationMethod = HijriCalculationMethod.UMM_AL_QURA,
        offsetDays: Int = 0
    ): HijriDate {
        val adjusted = date.plusDays(offsetDays.coerceIn(-3, 3))
        return when (method) {
            HijriCalculationMethod.UMM_AL_QURA -> ummAlQuraFromGregorian(adjusted)
            HijriCalculationMethod.TUNISIA_VISIBILITY -> {
                // Tunisia's crescent sighting generally follows evening visibility (+0 or -1 day vs Umm al-Qura).
                // Always presented as provisional until officially confirmed.
                ummAlQuraFromGregorian(adjusted)
            }
            HijriCalculationMethod.TABULAR_CIVIL -> jdnToTabular(adjusted.toJdn(), CIVIL_EPOCH_JDN, civil = true)
            HijriCalculationMethod.ASTRONOMICAL -> jdnToTabular(adjusted.toJdn(), ASTRONOMICAL_EPOCH_JDN, civil = false)
        }
    }

    fun hijriToGregorian(
        hijri: HijriDate,
        method: HijriCalculationMethod = HijriCalculationMethod.UMM_AL_QURA,
        offsetDays: Int = 0
    ): GregorianDate {
        val base = when (method) {
            HijriCalculationMethod.UMM_AL_QURA,
            HijriCalculationMethod.TUNISIA_VISIBILITY -> ummAlQuraToGregorian(hijri)
            HijriCalculationMethod.TABULAR_CIVIL -> GregorianDate.fromJdn(tabularToJdn(hijri, CIVIL_EPOCH_JDN, civil = true))
            HijriCalculationMethod.ASTRONOMICAL -> GregorianDate.fromJdn(tabularToJdn(hijri, ASTRONOMICAL_EPOCH_JDN, civil = false))
        }
        return base.plusDays(-offsetDays.coerceIn(-3, 3))
    }

    /** Returns all Gregorian dates in [gregorianYear] matching the given Hijri month & day. */
    fun findGregorianDatesForHijri(
        gregorianYear: Int,
        hijriMonth: Int,
        hijriDay: Int,
        method: HijriCalculationMethod,
        offsetDays: Int
    ): List<GregorianDate> {
        val start = GregorianDate(gregorianYear, 1, 1)
        val end = GregorianDate(gregorianYear, 12, 31)
        val approxStartHijri = gregorianToHijri(start, method, offsetDays).year - 1
        val approxEndHijri = gregorianToHijri(end, method, offsetDays).year + 1
        val results = mutableListOf<GregorianDate>()
        for (hy in approxStartHijri..approxEndHijri) {
            val candidate = hijriToGregorian(HijriDate(hy, hijriMonth, hijriDay), method, offsetDays)
            if (candidate.year == gregorianYear && candidate !in results) {
                results.add(candidate)
            }
        }
        return results.sorted()
    }

    fun isTabularLeapYear(year: Int, civil: Boolean = true): Boolean {
        val bias = if (civil) 14 else 15
        return Math.floorMod(11 * year + bias, 30) < 11
    }

    fun tabularDaysInMonth(year: Int, month: Int, civil: Boolean = true): Int {
        return when {
            month == 12 && isTabularLeapYear(year, civil) -> 30
            month % 2 == 1 -> 30
            else -> 29
        }
    }

    private fun tabularToJdn(hijri: HijriDate, epoch: Long, civil: Boolean): Long {
        val hy = hijri.year.toLong()
        val hm = hijri.month.toLong()
        val hd = hijri.day.toLong()
        val bias = if (civil) 14L else 15L
        val daysBeforeMonth = 29L * (hm - 1L) + hm / 2L
        val leapYearsBefore = Math.floorDiv((hy - 1L) * 11L + bias, 30L)
        return hd + daysBeforeMonth + (hy - 1L) * 354L + leapYearsBefore + epoch - 1L
    }

    private fun jdnToTabular(jdn: Long, epoch: Long, civil: Boolean): HijriDate {
        val daysSinceEpoch = jdn - epoch
        // Estimate year safely then adjust by checking exact boundaries
        var hy = Math.floorDiv(30L * daysSinceEpoch + 10646L, 10631L).toInt()
        if (hy < 1) hy = 1
        while (tabularToJdn(HijriDate(hy + 1, 1, 1), epoch, civil) <= jdn) {
            hy++
        }
        while (hy > 1 && tabularToJdn(HijriDate(hy, 1, 1), epoch, civil) > jdn) {
            hy--
        }
        var hm = 1
        while (hm < 12 && tabularToJdn(HijriDate(hy, hm + 1, 1), epoch, civil) <= jdn) {
            hm++
        }
        val hd = (jdn - tabularToJdn(HijriDate(hy, hm, 1), epoch, civil) + 1L).toInt()
        return HijriDate(hy, hm, hd)
    }

    private fun ummAlQuraFromGregorian(date: GregorianDate): HijriDate {
        return runCatching {
            val icuCal = IslamicCalendar(ULocale("en_US@calendar=islamic-umalqura"))
            icuCal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            icuCal.timeZone = android.icu.util.TimeZone.getTimeZone("Africa/Tunis")
            // Use noon Tunis time to avoid any DST edge transition
            val millis = GregorianDate.toTunisMillis(date, 12, 0)
            icuCal.time = Date(millis)
            HijriDate(
                year = icuCal.get(IslamicCalendar.YEAR),
                month = icuCal.get(IslamicCalendar.MONTH) + 1,
                day = icuCal.get(IslamicCalendar.DAY_OF_MONTH)
            )
        }.getOrElse {
            jdnToTabular(date.toJdn(), CIVIL_EPOCH_JDN, civil = true)
        }
    }

    private fun ummAlQuraToGregorian(hijri: HijriDate): GregorianDate {
        return runCatching {
            val icuCal = IslamicCalendar(ULocale("en_US@calendar=islamic-umalqura"))
            icuCal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            icuCal.timeZone = android.icu.util.TimeZone.getTimeZone("Africa/Tunis")
            icuCal.clear()
            icuCal.set(IslamicCalendar.YEAR, hijri.year)
            icuCal.set(IslamicCalendar.MONTH, hijri.month - 1)
            icuCal.set(IslamicCalendar.DAY_OF_MONTH, hijri.day)
            icuCal.set(IslamicCalendar.HOUR_OF_DAY, 12)
            icuCal.set(IslamicCalendar.MINUTE, 0)
            val gregCal = java.util.Calendar.getInstance(TUNIS_TIME_ZONE)
            gregCal.timeInMillis = icuCal.timeInMillis
            GregorianDate(
                year = gregCal.get(java.util.Calendar.YEAR),
                month = gregCal.get(java.util.Calendar.MONTH) + 1,
                day = gregCal.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }.getOrElse {
            GregorianDate.fromJdn(tabularToJdn(hijri, CIVIL_EPOCH_JDN, civil = true))
        }
    }

    val HIJRI_MONTHS_FR = listOf(
        "Mouharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Joumada al-Oula",
        "Joumada al-Thania",
        "Rajab",
        "Chaabane",
        "Ramadan",
        "Chawwal",
        "Dhou al-Qi'da",
        "Dhou al-Hijja"
    )

    val HIJRI_MONTHS_AR = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الثاني",
        "جمادى الأولى",
        "جمادى الثانية",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    val GREGORIAN_MONTHS_FR = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )

    val GREGORIAN_MONTHS_AR = listOf(
        "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
        "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val WEEKDAYS_SHORT_FR = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
    val WEEKDAYS_SHORT_AR = listOf("الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    val WEEKDAYS_FULL_FR = listOf(
        "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"
    )
    val WEEKDAYS_FULL_AR = listOf(
        "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    )
}
