package com.example

import com.example.core.date.GregorianDate
import com.example.core.prayer.PrayerTimesEngine
import com.example.core.prayer.PrayerType
import com.example.data.local.CalendarEventEntity
import com.example.data.local.RecurrenceType
import com.example.data.local.ReminderType
import com.example.data.prefs.AppSettings
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSchedulerTest {

    @Test
    fun nextPrayerTriggerSchedulesTodayOrWrapsToTomorrow() {
        val date = GregorianDate(2027, 1, 15)
        val settings = AppSettings(prayerRegionId = "tunis", prayerNotifyMinutesBefore = 0)
        val tunis = PrayerTimesEngine.regionById("tunis")
        val todayTimes = PrayerTimesEngine.calculate(date, tunis)

        // 10 minutes before Dhuhr -> triggers today at Dhuhr
        val beforeDhuhrMillis = GregorianDate.toTunisMillis(date, 0, 0) +
            (todayTimes.dhuhrMinutes - 10) * 60_000L
        val triggerToday = ReminderScheduler.computeNextPrayerTrigger(PrayerType.DHUHR, beforeDhuhrMillis, settings)
        assertEquals(date, triggerToday.date)
        assertEquals(
            GregorianDate.toTunisMillis(date, 0, 0) + todayTimes.dhuhrMinutes * 60_000L,
            triggerToday.triggerAtMillis
        )

        // 1 minute after Dhuhr -> wraps to tomorrow's Dhuhr
        val afterDhuhrMillis = GregorianDate.toTunisMillis(date, 0, 0) +
            (todayTimes.dhuhrMinutes + 1) * 60_000L
        val tomorrow = date.plusDays(1)
        val tomorrowTimes = PrayerTimesEngine.calculate(tomorrow, tunis)
        val triggerTomorrow = ReminderScheduler.computeNextPrayerTrigger(PrayerType.DHUHR, afterDhuhrMillis, settings)
        assertEquals(tomorrow, triggerTomorrow.date)
        assertEquals(
            GregorianDate.toTunisMillis(tomorrow, 0, 0) + tomorrowTimes.dhuhrMinutes * 60_000L,
            triggerTomorrow.triggerAtMillis
        )
    }

    @Test
    fun nextPrayerTriggerAppliesLeadTimeBeforePrayer() {
        val date = GregorianDate(2027, 6, 10)
        val lead = 15
        val settings = AppSettings(prayerRegionId = "sfax", prayerNotifyMinutesBefore = lead)
        val sfax = PrayerTimesEngine.regionById("sfax")
        val times = PrayerTimesEngine.calculate(date, sfax)

        // Exactly 20 minutes before Asr -> should trigger today at Asr - 15 min
        val nowBeforeLead = GregorianDate.toTunisMillis(date, 0, 0) + (times.asrMinutes - 20) * 60_000L
        val t1 = ReminderScheduler.computeNextPrayerTrigger(PrayerType.ASR, nowBeforeLead, settings)
        assertEquals(date, t1.date)
        assertEquals(lead, t1.minutesBefore)
        assertEquals(
            GregorianDate.toTunisMillis(date, 0, 0) + (times.asrMinutes - lead) * 60_000L,
            t1.triggerAtMillis
        )

        // 10 minutes before Asr (lead window already passed) -> wraps to tomorrow
        val nowInsideLead = GregorianDate.toTunisMillis(date, 0, 0) + (times.asrMinutes - 10) * 60_000L
        val t2 = ReminderScheduler.computeNextPrayerTrigger(PrayerType.ASR, nowInsideLead, settings)
        assertEquals(date.plusDays(1), t2.date)
    }

    @Test
    fun nextPrayerTriggerReflectsGovernorateLongitude() {
        val date = GregorianDate(2027, 3, 20)
        val now = GregorianDate.toTunisMillis(date, 10, 0)
        val tunisTrigger = ReminderScheduler.computeNextPrayerTrigger(
            PrayerType.DHUHR, now, AppSettings(prayerRegionId = "tunis")
        )
        val tozeurTrigger = ReminderScheduler.computeNextPrayerTrigger(
            PrayerType.DHUHR, now, AppSettings(prayerRegionId = "tozeur")
        )
        assertTrue(tozeurTrigger.triggerAtMillis > tunisTrigger.triggerAtMillis)
    }

    @Test
    fun eventTriggerHandlesOneTimeAndPastEvents() {
        val today = GregorianDate(2027, 2, 10)
        val now = GregorianDate.toTunisMillis(today, 9, 0)

        val noReminder = CalendarEventEntity(
            id = "e1",
            title = "No reminder",
            dateIso = "2027-02-12",
            reminderType = ReminderType.NONE.name
        )
        assertNull(ReminderScheduler.computeNextEventTrigger(noReminder, now))

        val pastEvent = CalendarEventEntity(
            id = "e2",
            title = "Past",
            dateIso = "2027-02-01",
            reminderType = ReminderType.SAME_DAY.name
        )
        assertNull(ReminderScheduler.computeNextEventTrigger(pastEvent, now))

        val customReminder = CalendarEventEntity(
            id = "e3",
            title = "Meeting",
            dateIso = "2027-02-10",
            isAllDay = false,
            startTime = "14:00",
            reminderType = ReminderType.CUSTOM_MINUTES.name,
            customReminderMinutes = 30
        )
        val trigger = ReminderScheduler.computeNextEventTrigger(customReminder, now)
        assertNotNull(trigger)
        assertEquals(today, trigger!!.occurrenceDate)
        assertEquals(GregorianDate.toTunisMillis(today, 13, 30), trigger.triggerAtMillis)
    }

    @Test
    fun eventTriggerSchedulesNextOccurrenceForRecurringEvents() {
        val today = GregorianDate(2027, 4, 10)
        val now = GregorianDate.toTunisMillis(today, 12, 0)

        val daily = CalendarEventEntity(
            id = "rec_daily",
            title = "Daily standup",
            dateIso = "2027-01-01",
            isAllDay = false,
            startTime = "09:30",
            reminderType = ReminderType.SAME_DAY.name,
            recurrence = RecurrenceType.DAILY.name
        )
        val dailyTrigger = ReminderScheduler.computeNextEventTrigger(daily, now)
        assertNotNull(dailyTrigger)
        assertEquals(GregorianDate(2027, 4, 11), dailyTrigger!!.occurrenceDate)
        assertEquals(GregorianDate.toTunisMillis(GregorianDate(2027, 4, 11), 9, 30), dailyTrigger.triggerAtMillis)

        val weekly = CalendarEventEntity(
            id = "rec_weekly",
            title = "Weekly report",
            dateIso = "2027-04-03", // 7 days before 2027-04-10
            isAllDay = true,
            reminderType = ReminderType.ONE_DAY_BEFORE.name,
            recurrence = RecurrenceType.WEEKLY.name
        )
        val weeklyTrigger = ReminderScheduler.computeNextEventTrigger(weekly, now)
        assertNotNull(weeklyTrigger)
        assertEquals(GregorianDate(2027, 4, 17), weeklyTrigger!!.occurrenceDate)
        assertEquals(GregorianDate.toTunisMillis(GregorianDate(2027, 4, 16), 9, 0), weeklyTrigger.triggerAtMillis)

        val yearly = CalendarEventEntity(
            id = "rec_yearly",
            title = "Anniversary",
            dateIso = "2025-03-15",
            isAllDay = true,
            reminderType = ReminderType.SAME_DAY.name,
            recurrence = RecurrenceType.YEARLY.name
        )
        val yearlyTrigger = ReminderScheduler.computeNextEventTrigger(yearly, now)
        assertNotNull(yearlyTrigger)
        assertEquals(GregorianDate(2028, 3, 15), yearlyTrigger!!.occurrenceDate)
        assertEquals(GregorianDate.toTunisMillis(GregorianDate(2028, 3, 15), 8, 30), yearlyTrigger.triggerAtMillis)
    }
}
