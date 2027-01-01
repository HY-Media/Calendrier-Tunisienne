package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.date.HijriCalculationMethod
import com.example.core.prayer.PrayerType
import com.example.data.local.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tunisia_calendar_prefs")

data class AppSettings(
    val language: AppLanguage = AppLanguage.FR,
    val darkMode: Boolean = false,
    val hijriMethod: HijriCalculationMethod = HijriCalculationMethod.TUNISIA_VISIBILITY,
    val hijriOffsetDays: Int = 0,
    val workingDays: Set<Int> = setOf(1, 2, 3, 4, 5), // ISO 1=Mon .. 7=Sun
    val notificationsEnabled: Boolean = true,
    val prayerNotificationsEnabled: Boolean = true,
    val enabledPrayerTypes: Set<PrayerType> = DEFAULT_ENABLED_PRAYERS,
    val prayerNotifyMinutesBefore: Int = 0,
    val holidayNotificationsEnabled: Boolean = true,
    val holidayNotifyDaysBefore: Int = 1,
    val leaveNotificationsEnabled: Boolean = true,
    val pinHash: String = "",
    val defaultReminderTime: String = "09:00",
    val prayerRegionId: String = "tunis",
    val prayerMethod: com.example.core.prayer.PrayerCalculationMethod =
        com.example.core.prayer.PrayerCalculationMethod.TUNISIA_MINISTRY
) {
    val isArabic: Boolean get() = language == AppLanguage.AR
    val hasPin: Boolean get() = pinHash.isNotEmpty()

    companion object {
        val OBLIGATORY_PRAYERS: List<PrayerType> = listOf(
            PrayerType.FAJR,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )
        val DEFAULT_ENABLED_PRAYERS: Set<PrayerType> = OBLIGATORY_PRAYERS.toSet()
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val HIJRI_METHOD = stringPreferencesKey("hijri_method")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset_days")
        val WORKING_DAYS = stringPreferencesKey("working_days_csv")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PRAYER_NOTIFICATIONS = booleanPreferencesKey("prayer_notifications_enabled")
        val ENABLED_PRAYER_TYPES = stringPreferencesKey("enabled_prayer_types_csv")
        val PRAYER_NOTIFY_MINUTES_BEFORE = intPreferencesKey("prayer_notify_minutes_before")
        val HOLIDAY_NOTIFICATIONS = booleanPreferencesKey("holiday_notifications")
        val HOLIDAY_NOTIFY_DAYS = intPreferencesKey("holiday_notify_days_before")
        val LEAVE_NOTIFICATIONS = booleanPreferencesKey("leave_notifications_enabled")
        val PIN_HASH = stringPreferencesKey("local_admin_pin_hash")
        val DEFAULT_REMINDER_TIME = stringPreferencesKey("default_reminder_time")
        val PRAYER_REGION_ID = stringPreferencesKey("prayer_region_id")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val lang = runCatching {
            AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: AppLanguage.FR.name)
        }.getOrDefault(AppLanguage.FR)

        val method = runCatching {
            HijriCalculationMethod.valueOf(
                prefs[Keys.HIJRI_METHOD] ?: HijriCalculationMethod.TUNISIA_VISIBILITY.name
            )
        }.getOrDefault(HijriCalculationMethod.TUNISIA_VISIBILITY)

        val prayerMethod = runCatching {
            com.example.core.prayer.PrayerCalculationMethod.valueOf(
                prefs[Keys.PRAYER_METHOD] ?: com.example.core.prayer.PrayerCalculationMethod.TUNISIA_MINISTRY.name
            )
        }.getOrDefault(com.example.core.prayer.PrayerCalculationMethod.TUNISIA_MINISTRY)

        val workingDays = (prefs[Keys.WORKING_DAYS] ?: "1,2,3,4,5")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
            .ifEmpty { setOf(1, 2, 3, 4, 5) }

        val enabledPrayersRaw = prefs[Keys.ENABLED_PRAYER_TYPES]
        val enabledPrayers = if (enabledPrayersRaw == null) {
            AppSettings.DEFAULT_ENABLED_PRAYERS
        } else {
            enabledPrayersRaw
                .split(",")
                .mapNotNull { token ->
                    val trimmed = token.trim()
                    if (trimmed.isEmpty()) null
                    else runCatching { PrayerType.valueOf(trimmed) }.getOrNull()
                }
                .filter { it in AppSettings.OBLIGATORY_PRAYERS }
                .toSet()
        }

        AppSettings(
            language = lang,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            hijriMethod = method,
            hijriOffsetDays = (prefs[Keys.HIJRI_OFFSET] ?: 0).coerceIn(-2, 2),
            workingDays = workingDays,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            prayerNotificationsEnabled = prefs[Keys.PRAYER_NOTIFICATIONS] ?: true,
            enabledPrayerTypes = enabledPrayers,
            prayerNotifyMinutesBefore = (prefs[Keys.PRAYER_NOTIFY_MINUTES_BEFORE] ?: 0).coerceIn(0, 60),
            holidayNotificationsEnabled = prefs[Keys.HOLIDAY_NOTIFICATIONS] ?: true,
            holidayNotifyDaysBefore = (prefs[Keys.HOLIDAY_NOTIFY_DAYS] ?: 1).coerceIn(0, 14),
            leaveNotificationsEnabled = prefs[Keys.LEAVE_NOTIFICATIONS] ?: true,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            defaultReminderTime = prefs[Keys.DEFAULT_REMINDER_TIME] ?: "09:00",
            prayerRegionId = prefs[Keys.PRAYER_REGION_ID] ?: "tunis",
            prayerMethod = prayerMethod
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setHijriMethod(method: HijriCalculationMethod) {
        context.settingsDataStore.edit { it[Keys.HIJRI_METHOD] = method.name }
    }

    suspend fun setHijriOffset(offset: Int) {
        context.settingsDataStore.edit { it[Keys.HIJRI_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setWorkingDays(days: Set<Int>) {
        val clean = days.filter { it in 1..7 }.sorted().joinToString(",")
        context.settingsDataStore.edit { it[Keys.WORKING_DAYS] = clean.ifEmpty { "1,2,3,4,5" } }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPrayerNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PRAYER_NOTIFICATIONS] = enabled }
    }

    suspend fun setEnabledPrayerTypes(types: Set<PrayerType>) {
        val clean = types.filter { it in AppSettings.OBLIGATORY_PRAYERS }.joinToString(",") { it.name }
        context.settingsDataStore.edit { it[Keys.ENABLED_PRAYER_TYPES] = clean }
    }

    suspend fun setPrayerNotifyMinutesBefore(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.PRAYER_NOTIFY_MINUTES_BEFORE] = minutes.coerceIn(0, 60) }
    }

    suspend fun setHolidayNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HOLIDAY_NOTIFICATIONS] = enabled }
    }

    suspend fun setHolidayNotifyDaysBefore(days: Int) {
        context.settingsDataStore.edit { it[Keys.HOLIDAY_NOTIFY_DAYS] = days.coerceIn(0, 14) }
    }

    suspend fun setLeaveNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LEAVE_NOTIFICATIONS] = enabled }
    }

    suspend fun setPrayerRegionId(regionId: String) {
        context.settingsDataStore.edit { it[Keys.PRAYER_REGION_ID] = regionId }
    }

    suspend fun setPrayerMethod(method: com.example.core.prayer.PrayerCalculationMethod) {
        context.settingsDataStore.edit { it[Keys.PRAYER_METHOD] = method.name }
    }

    suspend fun setAdminPin(pin: String) {
        val hash = if (pin.isEmpty()) "" else hashPin(pin)
        context.settingsDataStore.edit { it[Keys.PIN_HASH] = hash }
    }

    suspend fun clearAll() {
        context.settingsDataStore.edit { it.clear() }
    }

    suspend fun applyImportedSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = settings.language.name
            prefs[Keys.DARK_MODE] = settings.darkMode
            prefs[Keys.HIJRI_METHOD] = settings.hijriMethod.name
            prefs[Keys.HIJRI_OFFSET] = settings.hijriOffsetDays.coerceIn(-2, 2)
            prefs[Keys.WORKING_DAYS] = settings.workingDays.filter { it in 1..7 }.sorted().joinToString(",").ifEmpty { "1,2,3,4,5" }
            prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.PRAYER_NOTIFICATIONS] = settings.prayerNotificationsEnabled
            prefs[Keys.ENABLED_PRAYER_TYPES] = settings.enabledPrayerTypes
                .filter { it in AppSettings.OBLIGATORY_PRAYERS }
                .joinToString(",") { it.name }
            prefs[Keys.PRAYER_NOTIFY_MINUTES_BEFORE] = settings.prayerNotifyMinutesBefore.coerceIn(0, 60)
            prefs[Keys.HOLIDAY_NOTIFICATIONS] = settings.holidayNotificationsEnabled
            prefs[Keys.HOLIDAY_NOTIFY_DAYS] = settings.holidayNotifyDaysBefore.coerceIn(0, 14)
            prefs[Keys.LEAVE_NOTIFICATIONS] = settings.leaveNotificationsEnabled
            prefs[Keys.PRAYER_REGION_ID] = settings.prayerRegionId
            prefs[Keys.PRAYER_METHOD] = settings.prayerMethod.name
        }
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("tn_cal_local_pin:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(input: String, storedHash: String): Boolean {
            if (storedHash.isEmpty()) return true
            return hashPin(input) == storedHash
        }
    }
}
