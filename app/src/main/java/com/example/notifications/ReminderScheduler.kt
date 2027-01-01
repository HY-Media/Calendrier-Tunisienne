package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.date.GregorianDate
import com.example.core.date.TUNIS_TIME_ZONE
import com.example.core.holidays.ResolvedHoliday
import com.example.core.holidays.TunisiaHolidayEngine
import com.example.core.i18n.AppStrings
import com.example.core.prayer.DailyPrayerTimes
import com.example.core.prayer.PrayerTimesEngine
import com.example.core.prayer.PrayerType
import com.example.data.local.AppDatabase
import com.example.data.local.CalendarEventEntity
import com.example.data.local.LeaveEntity
import com.example.data.local.RecurrenceType
import com.example.data.local.ReminderType
import com.example.data.prefs.AppSettings
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.max

data class ScheduledPrayerTrigger(
    val prayerType: PrayerType,
    val date: GregorianDate,
    val prayerFormattedTime: String,
    val triggerAtMillis: Long,
    val minutesBefore: Int
)

data class ScheduledEventTrigger(
    val occurrenceDate: GregorianDate,
    val triggerAtMillis: Long
)

object ReminderScheduler {
    const val CHANNEL_ID = "tunisia_calendar_reminders"
    const val CHANNEL_PRAYER_ID = "tunisia_prayer_alerts"
    const val CHANNEL_HOLIDAY_ID = "tunisia_holiday_alerts"

    const val KIND_EVENT = "event"
    const val KIND_HOLIDAY = "holiday"
    const val KIND_PRAYER = "prayer"
    const val KIND_LEAVE = "leave"
    const val KIND_TEST = "test"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_ENTITY_ID = "extra_entity_id"
    const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
    const val EXTRA_IS_ARABIC = "extra_is_arabic"
    const val EXTRA_TARGET_TAB = "extra_target_tab"
    const val EXTRA_TARGET_DATE_ISO = "extra_target_date_iso"

    private const val REGISTRY_PREFS = "tunisia_notif_registry"
    private const val KEY_HOLIDAY_CODES = "holiday_codes"
    private const val KEY_LEAVE_CODES = "leave_codes"
    private const val KEY_EVENT_CODES = "event_codes"

    private const val PRAYER_CODE_BASE = 20_000
    private const val TEST_PRAYER_ID = 90_001
    private const val TEST_EVENT_ID = 90_002
    private const val MIN_FUTURE_BUFFER_MS = 5_000L
    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun ensureChannels(context: Context, isArabic: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val prayerChannel = NotificationChannel(
            CHANNEL_PRAYER_ID,
            AppStrings.t(isArabic, "Horaires de prière", "أوقات الصلاة"),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = AppStrings.t(
                isArabic,
                "Alertes quotidiennes des 5 prières selon votre gouvernorat",
                "تنبيهات يومية للصلوات الخمس حسب ولايتك"
            )
            enableVibration(true)
            setSound(soundUri, audioAttrs)
        }

        val eventChannel = NotificationChannel(
            CHANNEL_ID,
            AppStrings.t(isArabic, "Événements & Congés", "الأحداث والإجازات"),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = AppStrings.t(
                isArabic,
                "Rappels des événements personnels, professionnels et congés",
                "تذكيرات الأحداث الشخصية والمهنية والإجازات"
            )
            enableVibration(true)
        }

        val holidayChannel = NotificationChannel(
            CHANNEL_HOLIDAY_ID,
            AppStrings.t(isArabic, "Jours fériés & Fêtes", "الأعياد والعطل الرسمية"),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = AppStrings.t(
                isArabic,
                "Alertes avant les fêtes nationales, religieuses et exceptionnelles",
                "تنبيهات قبل الأعياد الوطنية والدينية والأيام الاستثنائية"
            )
        }

        nm.createNotificationChannel(prayerChannel)
        nm.createNotificationChannel(eventChannel)
        nm.createNotificationChannel(holidayChannel)
    }

    /** Backwards-compatible alias for callers expecting ensureChannel. */
    fun ensureChannel(context: Context, isArabic: Boolean) = ensureChannels(context, isArabic)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return am.canScheduleExactAlarms()
    }

    /**
     * Computes the next future trigger timestamp for [prayerType] in Africa/Tunis.
     * Pure function suitable for JVM unit testing.
     */
    fun computeNextPrayerTrigger(
        prayerType: PrayerType,
        nowMillis: Long,
        settings: AppSettings
    ): ScheduledPrayerTrigger {
        val region = PrayerTimesEngine.regionById(settings.prayerRegionId)
        val minutesBefore = settings.prayerNotifyMinutesBefore.coerceIn(0, 60)
        val today = dateFromTunisMillis(nowMillis)

        for (dayOffset in 0..2) {
            val targetDate = today.plusDays(dayOffset)
            val times = PrayerTimesEngine.calculate(targetDate, region, settings.prayerMethod)
            val prayerMinutes = times.minutesFor(prayerType)
            val midnightMillis = GregorianDate.toTunisMillis(targetDate, 0, 0)
            val triggerMillis = midnightMillis + (prayerMinutes - minutesBefore) * MINUTE_MS
            if (triggerMillis > nowMillis + MIN_FUTURE_BUFFER_MS) {
                return ScheduledPrayerTrigger(
                    prayerType = prayerType,
                    date = targetDate,
                    prayerFormattedTime = DailyPrayerTimes.formatMinutes(prayerMinutes),
                    triggerAtMillis = triggerMillis,
                    minutesBefore = minutesBefore
                )
            }
        }

        // Fallback (should never be reached because dayOffset=2 is always > 24h ahead)
        val fallbackDate = today.plusDays(1)
        val times = PrayerTimesEngine.calculate(fallbackDate, region, settings.prayerMethod)
        val prayerMinutes = times.minutesFor(prayerType)
        val triggerMillis = GregorianDate.toTunisMillis(fallbackDate, 0, 0) +
            (prayerMinutes - minutesBefore) * MINUTE_MS
        return ScheduledPrayerTrigger(
            prayerType = prayerType,
            date = fallbackDate,
            prayerFormattedTime = DailyPrayerTimes.formatMinutes(prayerMinutes),
            triggerAtMillis = triggerMillis,
            minutesBefore = minutesBefore
        )
    }

    /**
     * Computes the next future trigger timestamp for an event, respecting recurrence rules.
     * Pure function suitable for JVM unit testing.
     */
    fun computeNextEventTrigger(
        event: CalendarEventEntity,
        nowMillis: Long,
        defaultReminderTime: String = "09:00"
    ): ScheduledEventTrigger? {
        if (event.reminderEnum == ReminderType.NONE) return null
        val baseDate = event.date ?: return null
        val (hour, minute) = if (event.isAllDay) {
            if (event.reminderEnum == ReminderType.SAME_DAY) 8 to 30 else parseTime(defaultReminderTime, "09:00")
        } else {
            parseTime(event.startTime, defaultReminderTime)
        }

        val today = dateFromTunisMillis(nowMillis)
        val recurrence = event.recurrenceEnum

        if (recurrence == RecurrenceType.NONE) {
            val trigger = eventTriggerMillisForDate(baseDate, hour, minute, event)
            return if (trigger > nowMillis + MIN_FUTURE_BUFFER_MS) {
                ScheduledEventTrigger(baseDate, trigger)
            } else null
        }

        // For recurring events, start searching near today to handle reminders up to 7 days before
        val searchStart = when {
            baseDate > today -> baseDate
            recurrence == RecurrenceType.DAILY -> today.plusDays(-1)
            else -> today.plusDays(-1)
        }

        val maxDaysAhead = when (recurrence) {
            RecurrenceType.DAILY -> 14
            RecurrenceType.WEEKLY -> 21
            RecurrenceType.MONTHLY -> 70
            RecurrenceType.YEARLY -> 740
            RecurrenceType.NONE -> 0
        }

        for (offset in 0..maxDaysAhead) {
            val candidate = searchStart.plusDays(offset)
            if (!event.occursOn(candidate)) continue
            val trigger = eventTriggerMillisForDate(candidate, hour, minute, event)
            if (trigger > nowMillis + MIN_FUTURE_BUFFER_MS) {
                return ScheduledEventTrigger(candidate, trigger)
            }
        }
        return null
    }

    private fun eventTriggerMillisForDate(
        occurrenceDate: GregorianDate,
        hour: Int,
        minute: Int,
        event: CalendarEventEntity
    ): Long {
        val eventMillis = GregorianDate.toTunisMillis(occurrenceDate, hour, minute)
        return when (event.reminderEnum) {
            ReminderType.NONE -> Long.MIN_VALUE
            ReminderType.SAME_DAY -> eventMillis
            ReminderType.ONE_DAY_BEFORE -> eventMillis - DAY_MS
            ReminderType.ONE_WEEK_BEFORE -> eventMillis - 7L * DAY_MS
            ReminderType.CUSTOM_MINUTES -> eventMillis - event.customReminderMinutes.coerceAtLeast(1) * MINUTE_MS
        }
    }

    fun schedulePrayerNotifications(
        context: Context,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelAllPrayerNotifications(context)
        if (!settings.notificationsEnabled || !settings.prayerNotificationsEnabled) return
        ensureChannels(context, settings.isArabic)
        val region = PrayerTimesEngine.regionById(settings.prayerRegionId)

        AppSettings.OBLIGATORY_PRAYERS
            .filter { it in settings.enabledPrayerTypes }
            .forEach { prayerType ->
                scheduleSinglePrayer(context, prayerType, region.displayName(settings.isArabic), settings, nowMillis)
            }
    }

    fun scheduleSinglePrayer(
        context: Context,
        prayerType: PrayerType,
        regionName: String,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val requestCode = prayerRequestCode(prayerType)
        cancelByKey(context, requestCode)
        if (!settings.notificationsEnabled || !settings.prayerNotificationsEnabled) return
        if (prayerType !in settings.enabledPrayerTypes) return

        val next = computeNextPrayerTrigger(prayerType, nowMillis, settings)
        val prayerName = prayerType.displayName(settings.isArabic)
        val title = if (next.minutesBefore > 0) {
            AppStrings.t(
                settings.isArabic,
                "$prayerName dans ${next.minutesBefore} min",
                "صلاة $prayerName بعد ${next.minutesBefore} دقيقة"
            )
        } else {
            AppStrings.t(
                settings.isArabic,
                "C'est l'heure de $prayerName",
                "حان وقت صلاة $prayerName"
            )
        }
        val body = AppStrings.t(
            settings.isArabic,
            "${next.prayerFormattedTime} • $regionName",
            "${next.prayerFormattedTime} • $regionName"
        )

        scheduleAlarm(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = next.triggerAtMillis,
            kind = KIND_PRAYER,
            channelId = CHANNEL_PRAYER_ID,
            title = title,
            body = body,
            isArabic = settings.isArabic,
            exactPreferred = true,
            prayerType = prayerType,
            targetTab = "DASHBOARD",
            targetDateIso = next.date.formatIso()
        )
    }

    fun cancelAllPrayerNotifications(context: Context) {
        AppSettings.OBLIGATORY_PRAYERS.forEach { cancelByKey(context, prayerRequestCode(it)) }
    }

    fun scheduleEventReminder(
        context: Context,
        event: CalendarEventEntity,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val requestCode = eventRequestCode(event.id)
        cancelByKey(context, requestCode)
        removeTrackedCode(context, KEY_EVENT_CODES, requestCode)
        if (!settings.notificationsEnabled || event.reminderEnum == ReminderType.NONE) return

        val next = computeNextEventTrigger(event, nowMillis, settings.defaultReminderTime) ?: return
        val body = buildString {
            append(AppStrings.formatGregorianMedium(next.occurrenceDate, settings.isArabic))
            if (!event.isAllDay && event.startTime.isNotBlank()) append(" • ${event.startTime}")
            if (event.location.isNotBlank()) append(" • ${event.location}")
        }

        scheduleAlarm(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = next.triggerAtMillis,
            kind = KIND_EVENT,
            channelId = CHANNEL_ID,
            title = event.title,
            body = body,
            isArabic = settings.isArabic,
            exactPreferred = !event.isAllDay,
            entityId = event.id,
            targetTab = "CALENDAR",
            targetDateIso = next.occurrenceDate.formatIso()
        )
        addTrackedCode(context, KEY_EVENT_CODES, requestCode)
    }

    fun cancelEventReminder(context: Context, eventId: String) {
        val code = eventRequestCode(eventId)
        cancelByKey(context, code)
        removeTrackedCode(context, KEY_EVENT_CODES, code)
    }

    fun cancelAllEventReminders(context: Context) {
        cancelTrackedCodes(context, KEY_EVENT_CODES)
    }

    fun scheduleUpcomingHolidays(
        context: Context,
        holidays: List<ResolvedHoliday>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelAllHolidayNotifications(context)
        if (!settings.notificationsEnabled || !settings.holidayNotificationsEnabled) return
        ensureChannels(context, settings.isArabic)

        val today = dateFromTunisMillis(nowMillis)
        val newCodes = mutableSetOf<Int>()
        holidays
            .filter { it.startDate >= today }
            .sortedBy { it.startDate }
            .take(8)
            .forEach { holiday ->
                val notifyDate = holiday.startDate.plusDays(-settings.holidayNotifyDaysBefore)
                val trigger = GregorianDate.toTunisMillis(notifyDate, 9, 0)
                if (trigger > nowMillis + MIN_FUTURE_BUFFER_MS) {
                    val requestCode = ("holiday_${holiday.id}").hashCode()
                    val statusLabel = if (holiday.isConfirmed) {
                        AppStrings.t(settings.isArabic, "Officiel", "رسمي")
                    } else {
                        AppStrings.t(settings.isArabic, "Prévisionnel", "تقديري")
                    }
                    val prefix = when (settings.holidayNotifyDaysBefore) {
                        0 -> AppStrings.t(settings.isArabic, "Aujourd'hui : ", "اليوم: ")
                        1 -> AppStrings.t(settings.isArabic, "Demain : ", "غداً: ")
                        else -> AppStrings.t(
                            settings.isArabic,
                            "Dans ${settings.holidayNotifyDaysBefore} j : ",
                            "بعد ${settings.holidayNotifyDaysBefore} أيام: "
                        )
                    }
                    scheduleAlarm(
                        context = context,
                        requestCode = requestCode,
                        triggerAtMillis = trigger,
                        kind = KIND_HOLIDAY,
                        channelId = CHANNEL_HOLIDAY_ID,
                        title = "$prefix${holiday.displayName(settings.isArabic)} ($statusLabel)",
                        body = AppStrings.formatGregorianFull(holiday.startDate, settings.isArabic),
                        isArabic = settings.isArabic,
                        exactPreferred = false,
                        entityId = holiday.id,
                        targetTab = "CALENDAR",
                        targetDateIso = holiday.startDate.formatIso()
                    )
                    newCodes.add(requestCode)
                }
            }
        saveTrackedCodes(context, KEY_HOLIDAY_CODES, newCodes)
    }

    fun cancelAllHolidayNotifications(context: Context) {
        cancelTrackedCodes(context, KEY_HOLIDAY_CODES)
    }

    fun scheduleUpcomingLeaves(
        context: Context,
        leaves: List<LeaveEntity>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        cancelAllLeaveNotifications(context)
        if (!settings.notificationsEnabled || !settings.leaveNotificationsEnabled) return
        ensureChannels(context, settings.isArabic)

        val today = dateFromTunisMillis(nowMillis)
        val newCodes = mutableSetOf<Int>()
        leaves
            .mapNotNull { leave -> leave.startDate?.let { leave to it } }
            .filter { (_, start) -> start >= today }
            .sortedBy { (_, start) -> start }
            .take(8)
            .forEach { (leave, startDate) ->
                val dayBefore = startDate.plusDays(-1)
                val dayBeforeTrigger = GregorianDate.toTunisMillis(dayBefore, 9, 0)
                val sameDayTrigger = GregorianDate.toTunisMillis(startDate, 8, 0)
                val (trigger, isDayBefore) = when {
                    dayBeforeTrigger > nowMillis + MIN_FUTURE_BUFFER_MS -> dayBeforeTrigger to true
                    sameDayTrigger > nowMillis + MIN_FUTURE_BUFFER_MS -> sameDayTrigger to false
                    else -> return@forEach
                }
                val requestCode = ("leave_${leave.id}").hashCode()
                val typeLabel = AppStrings.leaveTypeLabel(leave.typeEnum, settings.isArabic)
                val label = leave.title.ifBlank { typeLabel }
                val title = if (isDayBefore) {
                    AppStrings.t(settings.isArabic, "Demain : $label", "غداً: $label")
                } else {
                    AppStrings.t(settings.isArabic, "Aujourd'hui : $label", "اليوم: $label")
                }
                val body = AppStrings.t(
                    settings.isArabic,
                    "${AppStrings.formatGregorianMedium(startDate, false)} • ${leave.dayCount} j",
                    "${AppStrings.formatGregorianMedium(startDate, true)} • ${leave.dayCount} يوم"
                )
                scheduleAlarm(
                    context = context,
                    requestCode = requestCode,
                    triggerAtMillis = trigger,
                    kind = KIND_LEAVE,
                    channelId = CHANNEL_ID,
                    title = title,
                    body = body,
                    isArabic = settings.isArabic,
                    exactPreferred = false,
                    entityId = leave.id,
                    targetTab = "HR",
                    targetDateIso = startDate.formatIso()
                )
                newCodes.add(requestCode)
            }
        saveTrackedCodes(context, KEY_LEAVE_CODES, newCodes)
    }

    fun cancelAllLeaveNotifications(context: Context) {
        cancelTrackedCodes(context, KEY_LEAVE_CODES)
    }

    fun rescheduleAll(
        context: Context,
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        holidays: List<ResolvedHoliday>,
        leaves: List<LeaveEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureChannels(context, settings.isArabic)
        if (!settings.notificationsEnabled) {
            cancelAllNotifications(context)
            return
        }
        schedulePrayerNotifications(context, settings, nowMillis)
        cancelAllEventReminders(context)
        events.forEach { scheduleEventReminder(context, it, settings, nowMillis) }
        scheduleUpcomingHolidays(context, holidays, settings, nowMillis)
        scheduleUpcomingLeaves(context, leaves, settings, nowMillis)
    }

    fun cancelAllNotifications(context: Context) {
        cancelAllPrayerNotifications(context)
        cancelAllEventReminders(context)
        cancelAllHolidayNotifications(context)
        cancelAllLeaveNotifications(context)
    }

    fun sendTestNotification(
        context: Context,
        settings: AppSettings,
        isPrayer: Boolean
    ): Boolean {
        ensureChannels(context, settings.isArabic)
        if (!hasNotificationPermission(context)) return false
        val region = PrayerTimesEngine.regionById(settings.prayerRegionId)
        val today = GregorianDate.todayInTunis()
        val nowMins = PrayerTimesEngine.currentMinutesInTunis()
        val times = PrayerTimesEngine.calculate(today, region, settings.prayerMethod)
        val (nextPrayer, _) = times.nextPrayer(nowMins)

        val title = if (isPrayer) {
            AppStrings.t(
                settings.isArabic,
                "Test prière : ${nextPrayer.displayName(false)}",
                "اختبار الصلاة: ${nextPrayer.displayName(true)}"
            )
        } else {
            AppStrings.t(
                settings.isArabic,
                "Test événement : Calendrier Tunisie",
                "اختبار الحدث: تقويم تونس"
            )
        }
        val body = if (isPrayer) {
            AppStrings.t(
                settings.isArabic,
                "Prochaine prière à ${times.formatted(nextPrayer)} • ${region.nameFr}",
                "الصلاة القادمة على الساعة ${times.formatted(nextPrayer)} • ${region.nameAr}"
            )
        } else {
            AppStrings.t(
                settings.isArabic,
                "Les rappels d'événements, jours fériés et congés sont actifs.",
                "تذكيرات الأحداث والأعياد والإجازات مفعّلة بنجاح."
            )
        }

        val kind = if (isPrayer) KIND_PRAYER else KIND_TEST
        val channelId = if (isPrayer) CHANNEL_PRAYER_ID else CHANNEL_ID
        val notificationId = if (isPrayer) TEST_PRAYER_ID else TEST_EVENT_ID
        postNotification(
            context = context,
            notificationId = notificationId,
            channelId = channelId,
            kind = kind,
            title = title,
            body = body,
            targetTab = if (isPrayer) "DASHBOARD" else "CALENDAR",
            targetDateIso = today.formatIso()
        )
        return true
    }

    internal fun postNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        kind: String,
        title: String,
        body: String,
        targetTab: String? = null,
        targetDateIso: String? = null
    ) {
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!targetTab.isNullOrBlank()) putExtra(EXTRA_TARGET_TAB, targetTab)
            if (!targetDateIso.isNullOrBlank()) putExtra(EXTRA_TARGET_DATE_ISO, targetDateIso)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPrayer = kind == KIND_PRAYER
        val smallIcon = if (isPrayer) R.drawable.ic_stat_prayer else R.drawable.ic_stat_event
        val priority = if (isPrayer) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
        val category = if (isPrayer) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_EVENT

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setCategory(category)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun scheduleAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        kind: String,
        channelId: String,
        title: String,
        body: String,
        isArabic: Boolean,
        exactPreferred: Boolean,
        entityId: String? = null,
        prayerType: PrayerType? = null,
        targetTab: String? = null,
        targetDateIso: String? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(EXTRA_IS_ARABIC, isArabic)
            if (entityId != null) putExtra(EXTRA_ENTITY_ID, entityId)
            if (prayerType != null) putExtra(EXTRA_PRAYER_TYPE, prayerType.name)
            if (targetTab != null) putExtra(EXTRA_TARGET_TAB, targetTab)
            if (targetDateIso != null) putExtra(EXTRA_TARGET_DATE_ISO, targetDateIso)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (exactPreferred && canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun cancelByKey(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pi)
        pi.cancel()
    }

    private fun prayerRequestCode(type: PrayerType): Int = PRAYER_CODE_BASE + type.ordinal

    private fun eventRequestCode(eventId: String): Int = ("event_$eventId").hashCode()

    private fun getTrackedCodes(context: Context, key: String): Set<Int> {
        val prefs = context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE)
        return prefs.getStringSet(key, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    private fun saveTrackedCodes(context: Context, key: String, codes: Set<Int>) {
        val prefs = context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(key, codes.map { it.toString() }.toSet()).apply()
    }

    private fun addTrackedCode(context: Context, key: String, code: Int) {
        val updated = getTrackedCodes(context, key) + code
        saveTrackedCodes(context, key, updated)
    }

    private fun removeTrackedCode(context: Context, key: String, code: Int) {
        val updated = getTrackedCodes(context, key) - code
        saveTrackedCodes(context, key, updated)
    }

    private fun cancelTrackedCodes(context: Context, key: String) {
        getTrackedCodes(context, key).forEach { cancelByKey(context, it) }
        saveTrackedCodes(context, key, emptySet())
    }

    fun dateFromTunisMillis(millis: Long): GregorianDate {
        val cal = Calendar.getInstance(TUNIS_TIME_ZONE).apply { timeInMillis = millis }
        return GregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun parseTime(time: String, fallback: String): Pair<Int, Int> {
        val src = if (time.contains(":")) time else fallback
        val parts = src.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h to m
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, title.hashCode())
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: ReminderScheduler.KIND_EVENT
        val channelId = intent.getStringExtra(ReminderScheduler.EXTRA_CHANNEL_ID) ?: ReminderScheduler.CHANNEL_ID
        val isArabic = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_ARABIC, false)
        val prayerTypeName = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_TYPE)
        val entityId = intent.getStringExtra(ReminderScheduler.EXTRA_ENTITY_ID)
        val targetTab = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_TAB)
        val targetDateIso = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_DATE_ISO)

        ReminderScheduler.ensureChannels(context, isArabic = isArabic)
        ReminderScheduler.postNotification(
            context = context,
            notificationId = id,
            channelId = channelId,
            kind = kind,
            title = title,
            body = body,
            targetTab = targetTab,
            targetDateIso = targetDateIso
        )

        // Schedule the next occurrence for prayers and recurring events
        val shouldReschedulePrayer = kind == ReminderScheduler.KIND_PRAYER && !prayerTypeName.isNullOrBlank()
        val shouldRescheduleEvent = kind == ReminderScheduler.KIND_EVENT && !entityId.isNullOrBlank()
        if (!shouldReschedulePrayer && !shouldRescheduleEvent) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = PreferencesRepository(context).settingsFlow.first()
                if (!settings.notificationsEnabled) return@launch
                val now = max(System.currentTimeMillis(), 0L)
                if (shouldReschedulePrayer) {
                    val prayerType = runCatching { PrayerType.valueOf(prayerTypeName) }.getOrNull()
                    if (prayerType != null) {
                        val region = PrayerTimesEngine.regionById(settings.prayerRegionId)
                        ReminderScheduler.scheduleSinglePrayer(
                            context = context,
                            prayerType = prayerType,
                            regionName = region.displayName(settings.isArabic),
                            settings = settings,
                            nowMillis = now + 60_000L
                        )
                    }
                }
                if (shouldRescheduleEvent) {
                    val db = AppDatabase.getInstance(context)
                    val event = db.eventDao().getAllOnce().firstOrNull { it.id == entityId }
                    if (event != null && event.recurrenceEnum != RecurrenceType.NONE) {
                        ReminderScheduler.scheduleEventReminder(context, event, settings, now + 60_000L)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val allowed = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in allowed) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context)
                val settings = prefs.settingsFlow.first()
                if (!settings.notificationsEnabled) {
                    ReminderScheduler.cancelAllNotifications(context)
                    return@launch
                }
                val db = AppDatabase.getInstance(context)
                val events = db.eventDao().getAllOnce()
                val leaves = db.leaveDao().getAllOnce()
                val overrides = db.holidayOverrideDao().getAllOnce()
                val today = GregorianDate.todayInTunis()
                val holidays = TunisiaHolidayEngine.holidaysAround(
                    today, settings.hijriMethod, settings.hijriOffsetDays, overrides
                )
                ReminderScheduler.rescheduleAll(
                    context = context,
                    settings = settings,
                    events = events,
                    holidays = holidays,
                    leaves = leaves
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
