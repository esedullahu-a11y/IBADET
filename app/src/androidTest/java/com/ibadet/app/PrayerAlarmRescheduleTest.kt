package com.ibadet.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class PrayerAlarmRescheduleTest {
    @Test
    fun schedulerCreatesNextDayAlarmsOnlyForTimedPrayersAndReceiverListensForPermissionGrant() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val locationPrefs = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
        val notificationPrefs = context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
        val oldLocation = locationPrefs.all.toMap()
        val oldNotifications = notificationPrefs.all.toMap()
        val today = java.time.Instant.now().atZone(ZoneId.systemDefault()).toLocalDate()
        val tomorrow = today.plusDays(1)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        try {
            locationPrefs.edit().putFloat("lat", 41.0082f).putFloat("lon", 28.9784f).commit()
            val notificationEditor = notificationPrefs.edit().putInt("lead_minutes", 0)
            PrayerAlarmScheduler.prayerNames().forEach { notificationEditor.putBoolean("enabled_" + it, true) }
            notificationEditor.commit()

            PrayerAlarmScheduler.schedule(context)

            PrayerAlarmScheduler.prayerNames().filterNot { it == "KABİR NUR" }.forEach { prayer ->
                val pending = PendingIntent.getBroadcast(
                    context,
                    PrayerAlarmScheduler.eventRequestCode(prayer, tomorrow),
                    Intent(context, PrayerNotificationReceiver::class.java).putExtra("prayer_name", prayer),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                assertNotNull("Tomorrow's $prayer notification was not scheduled", pending)
            }
            val bedtimePending = PendingIntent.getBroadcast(
                context,
                PrayerAlarmScheduler.eventRequestCode("KABİR NUR", tomorrow),
                Intent(context, PrayerNotificationReceiver::class.java).putExtra("prayer_name", "KABİR NUR"),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            assertNull("KABİR NUR must not have a fixed-time notification", bedtimePending)

            // Removing location must remove alarms previously scheduled from stale coordinates.
            locationPrefs.edit().clear().commit()
            PrayerAlarmScheduler.schedule(context)
            PrayerAlarmScheduler.timedPrayerNames().forEach { prayer ->
                listOf(today, tomorrow).forEach { date ->
                    val stale = PendingIntent.getBroadcast(
                        context,
                        PrayerAlarmScheduler.eventRequestCode(prayer, date),
                        Intent(context, PrayerNotificationReceiver::class.java).putExtra("prayer_name", prayer),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    assertNull("Stale $prayer alarm must be cancelled for $date", stale)
                }
            }

            val permissionIntent = Intent("android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED")
                .setPackage(context.packageName)
            val receivers = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.queryBroadcastReceivers(
                    permissionIntent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryBroadcastReceivers(permissionIntent, 0)
            }
            assertTrue(receivers.any { it.activityInfo?.name == PrayerBootReceiver::class.java.name })
        } finally {
            PrayerAlarmScheduler.prayerNames().forEach { prayer ->
                listOf(today, tomorrow).forEach { date ->
                    val pending = PendingIntent.getBroadcast(
                        context,
                        PrayerAlarmScheduler.eventRequestCode(prayer, date),
                        Intent(context, PrayerNotificationReceiver::class.java),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pending != null) {
                        alarmManager.cancel(pending)
                        pending.cancel()
                    }
                }
            }
            restorePreferences(locationPrefs, oldLocation)
            restorePreferences(notificationPrefs, oldNotifications)
            PrayerAlarmScheduler.schedule(context)
        }
    }

    private fun restorePreferences(prefs: SharedPreferences, values: Map<String, *>) {
        val editor = prefs.edit().clear()
        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        editor.commit()
    }
}
