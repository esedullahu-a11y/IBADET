@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.ibadet.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.LocalDate
import java.time.ZoneId

object PrayerAlarmScheduler {
    private val prayers = listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")

    @OptIn(kotlin.time.ExperimentalTime::class)
    fun schedule(context: Context) {
        val location = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
        if (!location.contains("lat") || !location.contains("lon")) return
        val prefs = context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val latitude = location.getFloat("lat", 0f).toDouble()
        val longitude = location.getFloat("lon", 0f).toDouble()
        val zone = ZoneId.systemDefault()
        val today = java.time.Instant.now().atZone(zone).toLocalDate()
        val coordinates = Coordinates(latitude, longitude)
        val madhab = if (context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString("madhab", "HANAFI") == "SHAFI") Madhab.SHAFI else Madhab.HANAFI
        val parameters = CalculationMethod.TURKEY.parameters.copy(madhab = madhab)

        for (offset in 0..1) {
            val date = today.plusDays(offset.toLong())
            val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
            val times = PrayerTimes(coordinates, components, parameters)
            val events = listOf(
                "Sabah" to times.fajr.toEpochMilliseconds(),
                "Öğlen" to times.dhuhr.toEpochMilliseconds(),
                "İkindi" to times.asr.toEpochMilliseconds(),
                "Akşam" to times.maghrib.toEpochMilliseconds(),
                "Yatsı" to times.isha.toEpochMilliseconds()
            )
            events.forEach { (name, time) ->
                val leadMinutes = prefs.getInt("lead_minutes", 0)
                val triggerTime = time - leadMinutes * 60_000L
                if (prefs.getBoolean("enabled_" + name, true) && triggerTime > System.currentTimeMillis()) {
                    val intent = Intent(context, PrayerNotificationReceiver::class.java)
                        .putExtra("prayer_name", name)
                        .putExtra("lead_minutes", leadMinutes)
                    val requestCode = (name.hashCode() * 31 + date.toEpochDay().toInt())
                    val pending = PendingIntent.getBroadcast(
                        context, requestCode, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pending)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pending)
                    }
                }
            }
        }
    }

    fun prayerNames(): List<String> = prayers
}
