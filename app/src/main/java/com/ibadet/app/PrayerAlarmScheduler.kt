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
    fun prayerNames(): List<String> = PrayerScheduleOrder.notificationOrder

    internal fun timedPrayerNames(): List<String> =
        PrayerScheduleOrder.notificationOrder.filterNot { it == "KABİR NUR" }

    internal fun prayerEventsForTimes(
        fajr: Long,
        sunrise: Long,
        dhuhr: Long,
        asr: Long,
        maghrib: Long,
        isha: Long,
        tomorrowFajr: Long
    ): List<Pair<String, Long>> {
        val nightThirdStart = maghrib + ((tomorrowFajr - maghrib) * 2L / 3L)
        val kerahatPeriods = PrayerTimeEngine.kerahatPeriods(sunrise, dhuhr, maghrib)
        val eventTimes = (
            listOf(
                "GÜNEŞ" to sunrise,
                "İMSAK" to fajr,
                "SABAH" to fajr
            ) + PrayerTimeEngine.kerahatNotificationEvents(kerahatPeriods) + listOf(
                "İKİNDİ" to asr,
                "EVVABİN" to (maghrib + 10L * 60_000L),
                "YATSI" to isha,
                "VİTİR" to (isha + 10L * 60_000L),
                "TEHECCÜD" to nightThirdStart,
                "SEHER" to nightThirdStart,
                "SAHUR" to fajr,
                "İFTAR" to maghrib
            )
        ).toMap()
        return timedPrayerNames().mapNotNull { name ->
            eventTimes[name]?.let { name to it }
        }
    }

    private fun cancelScheduledAlarms(context: Context, alarmManager: AlarmManager, dates: List<LocalDate>) {
        timedPrayerNames().forEach { name ->
            dates.forEach { date ->
                val pending = PendingIntent.getBroadcast(
                    context,
                    eventRequestCode(name, date),
                    Intent(context, PrayerNotificationReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pending != null) {
                    alarmManager.cancel(pending)
                    pending.cancel()
                }
            }
        }
    }

    @OptIn(kotlin.time.ExperimentalTime::class)
    fun schedule(context: Context) {
        val zone = ZoneId.systemDefault()
        val today = java.time.Instant.now().atZone(zone).toLocalDate()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val dates = listOf(today, today.plusDays(1))
        val location = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
        if (!location.contains("lat") || !location.contains("lon")) {
            cancelScheduledAlarms(context, alarmManager, dates)
            return
        }
        val latitude = location.getFloat("lat", 0f).toDouble()
        val longitude = location.getFloat("lon", 0f).toDouble()
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            cancelScheduledAlarms(context, alarmManager, dates)
            return
        }
        val prefs = context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
        val coordinates = Coordinates(latitude, longitude)
        val madhab = if (context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
                .getString("madhab", "HANAFI") == "SHAFI") Madhab.SHAFI else Madhab.HANAFI
        val parameters = CalculationMethod.TURKEY.parameters.copy(madhab = madhab)

        for (offset in 0..1) {
            val date = today.plusDays(offset.toLong())
            val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
            val times = PrayerTimes(coordinates, components, parameters)
            val tomorrow = date.plusDays(1)
            val tomorrowTimes = PrayerTimes(
                coordinates,
                DateComponents(tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth),
                parameters
            )
            val fajr = times.fajr.toEpochMilliseconds()
            val sunrise = times.sunrise.toEpochMilliseconds()
            val dhuhr = times.dhuhr.toEpochMilliseconds()
            val asr = times.asr.toEpochMilliseconds()
            val maghrib = times.maghrib.toEpochMilliseconds()
            val isha = times.isha.toEpochMilliseconds()
            val tomorrowFajr = tomorrowTimes.fajr.toEpochMilliseconds()
            // KABİR NUR sabit bir astronomik vakit değildir; uyumadan önce kılınır.
            // Bu nedenle listede gösterilir ancak otomatik saatli alarm kurulmaz.
            val events = prayerEventsForTimes(fajr, sunrise, dhuhr, asr, maghrib, isha, tomorrowFajr)
            events.forEach { (name, time) ->
                val leadMinutes = prefs.getInt("lead_minutes", 0)
                val triggerTime = time - leadMinutes * 60_000L
                val intent = Intent(context, PrayerNotificationReceiver::class.java)
                    .putExtra("prayer_name", name)
                    .putExtra("lead_minutes", leadMinutes)
                val pending = PendingIntent.getBroadcast(
                    context, eventRequestCode(name, date), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                if (prefs.getBoolean("enabled_" + name, true) && triggerTime > System.currentTimeMillis()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                        try {
                            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pending)
                        } catch (_: SecurityException) {
                            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pending)
                        }
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pending)
                    }
                } else {
                    alarmManager.cancel(pending)
                    pending.cancel()
                }
            }
        }
    }

    internal fun eventRequestCode(prayerName: String, date: LocalDate): Int =
        prayerName.hashCode() * 31 + date.toEpochDay().toInt()
}
