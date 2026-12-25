package com.ibadet.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat

class PrayerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayer = intent.getStringExtra("prayer_name") ?: "Namaz"
        val displayName = PrayerCardNames.load(context, prayer) ?: "$prayer vakti"
        val leadMinutes = intent.getIntExtra("lead_minutes", 0)
        ensureChannel(context, prayer)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, channelId(prayer))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("İBADET • $displayName")
            .setContentText(if (leadMinutes > 0) "$displayName için $leadMinutes dakika kaldı." else "$displayName başladı.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(prayer.hashCode(), notification) }
        PrayerWidgetProvider.refreshAll(context)
        PrayerAlarmScheduler.schedule(context)
    }

    companion object {
        private fun channelId(prayer: String) = "ibadet_prayer_" + prayer.hashCode()

        fun refreshChannel(context: Context, prayer: String) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.deleteNotificationChannel(channelId(prayer))
            ensureChannel(context, prayer)
        }

        private fun ensureChannel(context: Context, prayer: String) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val id = channelId(prayer)
            if (manager.getNotificationChannel(id) != null) return
            val prefs = context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
            val soundEnabled = prefs.getBoolean("sound_" + prayer, true)
            val vibrationEnabled = prefs.getBoolean("vibration_" + prayer, true)
            val customSound = prefs.getString("custom_sound_uri", null)?.let { Uri.parse(it) }
            val channel = NotificationChannel(id, "$prayer vakti", NotificationManager.IMPORTANCE_HIGH)
            val audio = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            channel.setSound(if (soundEnabled) customSound ?: Settings.System.DEFAULT_NOTIFICATION_URI else null, audio)
            channel.enableVibration(vibrationEnabled)
            if (vibrationEnabled) channel.vibrationPattern = longArrayOf(0, 250, 150, 250)
            manager.createNotificationChannel(channel)
        }
    }
}
