package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.core.export.ExportManager
import com.example.core.prayer.PrayerType
import com.example.data.prefs.AppSettings
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `notification channels are created for prayer events and holidays`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    ReminderScheduler.ensureChannels(context, isArabic = false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(NotificationManager::class.java)
      assertNotNull(nm.getNotificationChannel(ReminderScheduler.CHANNEL_PRAYER_ID))
      assertNotNull(nm.getNotificationChannel(ReminderScheduler.CHANNEL_ID))
      assertNotNull(nm.getNotificationChannel(ReminderScheduler.CHANNEL_HOLIDAY_ID))
      assertEquals(
        NotificationManager.IMPORTANCE_HIGH,
        nm.getNotificationChannel(ReminderScheduler.CHANNEL_PRAYER_ID).importance
      )
    }
  }

  @Test
  fun `backup round trip preserves notification preferences`() {
    val original = AppSettings(
      notificationsEnabled = true,
      prayerNotificationsEnabled = true,
      enabledPrayerTypes = setOf(PrayerType.FAJR, PrayerType.MAGHRIB, PrayerType.ISHA),
      prayerNotifyMinutesBefore = 10,
      holidayNotificationsEnabled = false,
      holidayNotifyDaysBefore = 3,
      leaveNotificationsEnabled = false,
      prayerRegionId = "sousse"
    )
    val json = ExportManager.buildJsonBackup(original, emptyList(), emptyList(), emptyList(), emptyList())
    val restored = ExportManager.parseJsonBackup(json).settings
    assertNotNull(restored)
    assertEquals(true, restored!!.prayerNotificationsEnabled)
    assertEquals(setOf(PrayerType.FAJR, PrayerType.MAGHRIB, PrayerType.ISHA), restored.enabledPrayerTypes)
    assertEquals(10, restored.prayerNotifyMinutesBefore)
    assertEquals(false, restored.holidayNotificationsEnabled)
    assertEquals(3, restored.holidayNotifyDaysBefore)
    assertEquals(false, restored.leaveNotificationsEnabled)
    assertEquals("sousse", restored.prayerRegionId)

    // Legacy backup without prayer notification fields keeps safe defaults
    val legacyJson = """{"settings":{"notificationsEnabled":true,"holidayNotificationsEnabled":true}}"""
    val legacySettings = ExportManager.parseJsonBackup(legacyJson).settings!!
    assertTrue(legacySettings.prayerNotificationsEnabled)
    assertEquals(AppSettings.DEFAULT_ENABLED_PRAYERS, legacySettings.enabledPrayerTypes)
    assertEquals(0, legacySettings.prayerNotifyMinutesBefore)
    assertTrue(legacySettings.leaveNotificationsEnabled)
  }
}
