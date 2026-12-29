package com.example.core.date

import java.util.Calendar
import java.util.TimeZone

val TUNIS_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Africa/Tunis")

/**
 * Immutable Gregorian date compatible with Android API 24+ without desugaring.
 * dayOfWeek follows ISO-8601: 1 = Monday ... 7 = Sunday.
 */
data class GregorianDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<GregorianDate> {

    override fun compareTo(other: GregorianDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    /** Julian Day Number (at noon UT) for this Gregorian calendar date. */
    fun toJdn(): Long {
        val a = (14 - month) / 12
        val y = year.toLong() + 4800L - a.toLong()
        val m = month.toLong() + 12L * a.toLong() - 3L
        return day.toLong() + (153L * m + 2L) / 5L + 365L * y + y / 4L - y / 100L + y / 400L - 32045L
    }

    /** Days since 1970-01-01. */
    fun toEpochDay(): Long = toJdn() - UNIX_EPOCH_JDN

    /** ISO-8601 day of week: 1 = Monday, ..., 7 = Sunday. */
    val dayOfWeek: Int
        get() = ((toJdn() % 7L + 7L) % 7L).toInt() + 1

    fun plusDays(days: Long): GregorianDate = fromJdn(toJdn() + days)

    fun plusDays(days: Int): GregorianDate = plusDays(days.toLong())

    fun daysUntil(other: GregorianDate): Int = (other.toJdn() - toJdn()).toInt()

    fun withDayClamped(targetDay: Int): GregorianDate {
        val max = daysInMonth(year, month)
        return copy(day = targetDay.coerceIn(1, max))
    }

    fun plusMonths(months: Int): GregorianDate {
        val total = year * 12 + (month - 1) + months
        val ny = Math.floorDiv(total, 12)
        val nm = Math.floorMod(total, 12) + 1
        return GregorianDate(ny, nm, day.coerceAtMost(daysInMonth(ny, nm)))
    }

    fun formatIso(): String =
        "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

    fun formatCompact(): String =
        "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"

    companion object {
        const val UNIX_EPOCH_JDN = 2440588L

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }

        fun fromJdn(jdn: Long): GregorianDate {
            val f = jdn + 1401L + (((4L * jdn + 274277L) / 146097L) * 3L) / 4L - 38L
            val e = 4L * f + 3L
            val g = (e % 1461L) / 4L
            val h = 5L * g + 2L
            val d = (h % 153L) / 5L + 1L
            val m = ((h / 153L + 2L) % 12L) + 1L
            val y = e / 1461L - 4716L + (12L + 2L - m) / 12L
            return GregorianDate(y.toInt(), m.toInt(), d.toInt())
        }

        fun fromEpochDay(epochDay: Long): GregorianDate = fromJdn(epochDay + UNIX_EPOCH_JDN)

        fun todayInTunis(): GregorianDate {
            val cal = Calendar.getInstance(TUNIS_TIME_ZONE)
            return GregorianDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(iso: String): GregorianDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            if (d !in 1..daysInMonth(y, m)) return null
            return GregorianDate(y, m, d)
        }

        /** Returns the millis timestamp for a date + HH:mm in Africa/Tunis timezone. */
        fun toTunisMillis(date: GregorianDate, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance(TUNIS_TIME_ZONE).apply {
                clear()
                set(Calendar.YEAR, date.year)
                set(Calendar.MONTH, date.month - 1)
                set(Calendar.DAY_OF_MONTH, date.day)
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }
    }
}

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
) : Comparable<HijriDate> {
    override fun compareTo(other: HijriDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun formatNumeric(): String =
        "${day.toString().padStart(2, '0')}/${month.toString().padStart(2, '0')}/$year"
}

enum class HijriCalculationMethod {
    UMM_AL_QURA,
    TUNISIA_VISIBILITY,
    TABULAR_CIVIL,
    ASTRONOMICAL
}
