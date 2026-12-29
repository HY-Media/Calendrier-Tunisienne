package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.date.GregorianDate
import com.example.core.holidays.ResolvedHoliday
import com.example.core.holidays.TunisiaHolidayEngine
import com.example.core.i18n.AppStrings
import com.example.data.local.AppDatabase
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ReminderType
import com.example.data.prefs.AppSettings
import com.example.data.prefs.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ReminderScheduler {
    const val CHANNEL_ID = "tunisia_calendar_reminders"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannel(context: Context, isArabic: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = AppStrings.t(isArabic, "Rappels & Jours fériés", "التذكيرات والعطل الرسمية")
            val desc = AppStrings.t(
                isArabic,
                "Notifications locales des événements et fêtes tunisiennes",
                "إشعارات محلية للأحداث والأعياد التونسية"
            )
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = desc
            }
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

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

    fun scheduleEventReminder(
        context: Context,
        event: CalendarEventEntity,
        settings: AppSettings
    ) {
        cancelByKey(context, event.id.hashCode())
        if (!settings.notificationsEnabled || event.reminderEnum == ReminderType.NONE) return
        val baseDate = event.date ?: return

        val (hour, minute) = parseTime(event.startTime, settings.defaultReminderTime)
        val eventMillis = GregorianDate.toTunisMillis(baseDate, hour, minute)
        val triggerMillis = when (event.reminderEnum) {
            ReminderType.NONE -> return
            ReminderType.SAME_DAY -> if (event.isAllDay) GregorianDate.toTunisMillis(baseDate, 8, 30) else eventMillis
            ReminderType.ONE_DAY_BEFORE -> eventMillis - 24L * 60L * 60L * 1000L
            ReminderType.ONE_WEEK_BEFORE -> eventMillis - 7L * 24L * 60L * 60L * 1000L
            ReminderType.CUSTOM_MINUTES -> eventMillis - event.customReminderMinutes.coerceAtLeast(1) * 60L * 1000L
        }

        if (triggerMillis <= System.currentTimeMillis() + 5_000L) return

        val body = buildString {
            append(AppStrings.formatGregorianMedium(baseDate, settings.isArabic))
            if (event.location.isNotBlank()) append(" • ${event.location}")
        }
        scheduleAlarm(
            context = context,
            requestCode = event.id.hashCode(),
            triggerAtMillis = triggerMillis,
            title = event.title,
            body = body
        )
    }

    fun cancelEventReminder(context: Context, eventId: String) {
        cancelByKey(context, eventId.hashCode())
    }

    fun scheduleUpcomingHolidays(
        context: Context,
        holidays: List<ResolvedHoliday>,
        settings: AppSettings
    ) {
        if (!settings.notificationsEnabled || !settings.holidayNotificationsEnabled) return
        val today = GregorianDate.todayInTunis()
        val now = System.currentTimeMillis()
        holidays
            .filter { it.startDate >= today }
            .take(6)
            .forEach { holiday ->
                val notifyDate = holiday.startDate.plusDays(-settings.holidayNotifyDaysBefore)
                val trigger = GregorianDate.toTunisMillis(notifyDate, 9, 0)
                if (trigger > now + 5_000L) {
                    val statusLabel = if (holiday.isConfirmed) {
                        AppStrings.t(settings.isArabic, "Officiel", "رسمي")
                    } else {
                        AppStrings.t(settings.isArabic, "Prévisionnel", "تقديري")
                    }
                    scheduleAlarm(
                        context = context,
                        requestCode = ("holiday_${holiday.id}").hashCode(),
                        triggerAtMillis = trigger,
                        title = "${holiday.displayName(settings.isArabic)} ($statusLabel)",
                        body = AppStrings.formatGregorianFull(holiday.startDate, settings.isArabic)
                    )
                }
            }
    }

    private fun scheduleAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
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

        ReminderScheduler.ensureChannel(context, isArabic = false)
        if (!ReminderScheduler.hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context)
                val settings = prefs.settingsFlow.first()
                if (!settings.notificationsEnabled) return@launch
                val db = AppDatabase.getInstance(context)
                val events = db.eventDao().getAllOnce()
                val overrides = db.holidayOverrideDao().getAllOnce()
                events.forEach { ReminderScheduler.scheduleEventReminder(context, it, settings) }
                val today = GregorianDate.todayInTunis()
                val holidays = TunisiaHolidayEngine.holidaysAround(
                    today, settings.hijriMethod, settings.hijriOffsetDays, overrides
                )
                ReminderScheduler.scheduleUpcomingHolidays(context, holidays, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
