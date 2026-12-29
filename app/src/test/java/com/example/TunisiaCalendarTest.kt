package com.example

import com.example.core.date.GregorianDate
import com.example.core.date.HijriCalculationMethod
import com.example.core.date.HijriConverter
import com.example.core.export.ExportManager
import com.example.core.holidays.HolidayType
import com.example.core.holidays.TunisiaHolidayEngine
import com.example.data.CalendarRepository
import com.example.data.local.CalendarEventEntity
import com.example.data.prefs.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TunisiaCalendarTest {

    @Test
    fun gregorianLeapYearAndWeekdayAccuracy() {
        assertTrue(GregorianDate.isLeapYear(2024))
        assertFalse(GregorianDate.isLeapYear(2025))
        assertFalse(GregorianDate.isLeapYear(1900))
        assertTrue(GregorianDate.isLeapYear(2000))
        assertEquals(29, GregorianDate.daysInMonth(2024, 2))
        assertEquals(28, GregorianDate.daysInMonth(2026, 2))

        // Known weekdays: 2026-01-01 = Thursday (4), 2026-03-20 = Friday (5)
        assertEquals(4, GregorianDate(2026, 1, 1).dayOfWeek)
        assertEquals(5, GregorianDate(2026, 3, 20).dayOfWeek)
        assertEquals(2, GregorianDate(2026, 12, 29).dayOfWeek)
    }

    @Test
    fun tabularHijriRoundTrip() {
        val sampleDates = listOf(
            GregorianDate(2024, 2, 29),
            GregorianDate(2025, 3, 30),
            GregorianDate(2026, 1, 1),
            GregorianDate(2026, 3, 20),
            GregorianDate(2026, 12, 29)
        )
        for (date in sampleDates) {
            val hijriCivil = HijriConverter.gregorianToHijri(date, HijriCalculationMethod.TABULAR_CIVIL, 0)
            val backCivil = HijriConverter.hijriToGregorian(hijriCivil, HijriCalculationMethod.TABULAR_CIVIL, 0)
            assertEquals("Civil round-trip failed for $date", date, backCivil)

            val hijriAstro = HijriConverter.gregorianToHijri(date, HijriCalculationMethod.ASTRONOMICAL, 0)
            val backAstro = HijriConverter.hijriToGregorian(hijriAstro, HijriCalculationMethod.ASTRONOMICAL, 0)
            assertEquals("Astro round-trip failed for $date", date, backAstro)
        }
    }

    @Test
    fun tunisiaHolidaysContainAllOfficialNationalAndProvisionalReligious() {
        val holidays = TunisiaHolidayEngine.holidaysForYear(
            year = 2026,
            method = HijriCalculationMethod.TABULAR_CIVIL,
            offsetDays = 0,
            overrides = emptyList()
        )
        val national = holidays.filter { it.type == HolidayType.NATIONAL }
        assertEquals(8, national.size)
        assertTrue(national.all { it.isConfirmed })
        assertTrue(national.any { it.startDate == GregorianDate(2026, 3, 20) })
        assertTrue(national.any { it.startDate == GregorianDate(2026, 7, 25) })
        assertTrue(national.any { it.startDate == GregorianDate(2026, 8, 13) })
        assertTrue(national.any { it.startDate == GregorianDate(2026, 12, 17) })

        val religious = holidays.filter { it.type == HolidayType.RELIGIOUS }
        assertTrue(religious.size >= 4)
        // Must NEVER be presented as officially confirmed without manual override
        assertTrue(religious.none { it.isConfirmed })
    }

    @Test
    fun leaveWorkingDaysCalculationRespectsCustomWeek() {
        // 2026-03-16 (Mon) to 2026-03-22 (Sun) = 7 calendar days
        val mon = GregorianDate(2026, 3, 16)
        val sun = GregorianDate(2026, 3, 22)
        assertEquals(7, CalendarRepository.calculateLeaveDays(mon, sun, setOf(1, 2, 3, 4, 5), workingDaysOnly = false))
        assertEquals(5, CalendarRepository.calculateLeaveDays(mon, sun, setOf(1, 2, 3, 4, 5), workingDaysOnly = true))
        assertEquals(6, CalendarRepository.calculateLeaveDays(mon, sun, setOf(1, 2, 3, 4, 5, 6), workingDaysOnly = true))
    }

    @Test
    fun icsExportProducesValidVCalendar() {
        val holidays = TunisiaHolidayEngine.holidaysForYear(
            2026, HijriCalculationMethod.TABULAR_CIVIL, 0, emptyList()
        )
        val event = CalendarEventEntity(
            id = "ev1",
            title = "Réunion projet",
            dateIso = "2026-05-12",
            startTime = "10:00",
            endTime = "11:30",
            isAllDay = false
        )
        val ics = ExportManager.buildIcsExport(listOf(event), holidays, emptyList(), isArabic = false)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("X-WR-TIMEZONE:Africa/Tunis"))
        assertTrue(ics.contains("SUMMARY:Réunion projet"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun prayerTimesOrderingAndRegionalDifference() {
        val tunis = com.example.core.prayer.PrayerTimesEngine.regionById("tunis")
        val tozeur = com.example.core.prayer.PrayerTimesEngine.regionById("tozeur")
        val summer = com.example.core.prayer.PrayerTimesEngine.calculate(GregorianDate(2026, 6, 21), tunis)
        val winter = com.example.core.prayer.PrayerTimesEngine.calculate(GregorianDate(2026, 12, 21), tunis)
        val tozeurWinter = com.example.core.prayer.PrayerTimesEngine.calculate(GregorianDate(2026, 12, 21), tozeur)

        // Strict chronological ordering
        assertTrue(summer.fajrMinutes < summer.sunriseMinutes)
        assertTrue(summer.sunriseMinutes < summer.dhuhrMinutes)
        assertTrue(summer.dhuhrMinutes < summer.asrMinutes)
        assertTrue(summer.asrMinutes < summer.maghribMinutes)
        assertTrue(summer.maghribMinutes < summer.ishaMinutes)

        assertTrue(winter.fajrMinutes < winter.sunriseMinutes)
        assertTrue(winter.sunriseMinutes < winter.dhuhrMinutes)
        assertTrue(winter.dhuhrMinutes < winter.asrMinutes)
        assertTrue(winter.asrMinutes < winter.maghribMinutes)
        assertTrue(winter.maghribMinutes < winter.ishaMinutes)

        // Summer Fajr is much earlier & Maghrib much later than winter in Tunis
        assertTrue(summer.fajrMinutes < winter.fajrMinutes - 90)
        assertTrue(summer.maghribMinutes > winter.maghribMinutes + 90)

        // Realistic Tunis winter Dhuhr (~12:15–12:35) and summer Dhuhr (~12:15–12:30)
        assertTrue(winter.dhuhrMinutes in (12 * 60)..(12 * 60 + 40))
        assertTrue(summer.dhuhrMinutes in (12 * 60 + 10)..(12 * 60 + 35))

        // Tozeur is farther west than Tunis, so Dhuhr is later
        assertTrue(tozeurWinter.dhuhrMinutes > winter.dhuhrMinutes)

        // Next prayer calculation wraps after Isha
        val (nextAfterIsha, waitMins) = winter.nextPrayer(winter.ishaMinutes + 15)
        assertEquals(com.example.core.prayer.PrayerType.FAJR, nextAfterIsha)
        assertTrue(waitMins > 0)
    }
}
