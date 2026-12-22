package com.ibadet.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.RemoteViews
import java.time.ZoneId

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            val prefs = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
            val hasLocation = prefs.contains("lat") && prefs.contains("lon")
            if (hasLocation) {
                val lat = prefs.getFloat("lat", 0f).toDouble()
                val lon = prefs.getFloat("lon", 0f).toDouble()
                val state = runCatching {
                    PrayerTimeEngine.calculate(lat, lon, ZoneId.systemDefault())
                }.getOrNull()
                if (state != null) {
                    views.setTextViewText(R.id.widget_current, state.currentName.uppercase())
                    views.setTextViewText(R.id.widget_elapsed, state.currentName + "\n" + PrayerTimeEngine.formatDuration(state.elapsedMillis))
                    views.setTextViewText(R.id.widget_remaining, state.currentName + "\n" + PrayerTimeEngine.formatDuration(state.remainingMillis))
                    views.setTextViewText(R.id.widget_next, state.nextName.uppercase() + "\n" + PrayerTimeEngine.formatClock(state.nextMillis))
                    views.setTextViewText(R.id.widget_status, "Türkiye • Hanefî • Çevrimdışı")
                } else {
                    setNoLocation(views)
                }
            } else {
                setNoLocation(views)
            }
            val openIntent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, widgetId, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(widgetId, views)
        }

        private fun setNoLocation(views: RemoteViews) {
            views.setTextViewText(R.id.widget_current, "KONUM GEREKLİ")
            views.setTextViewText(R.id.widget_elapsed, "—")
            views.setTextViewText(R.id.widget_remaining, "—")
            views.setTextViewText(R.id.widget_next, "Uygulamayı aç")
            views.setTextViewText(R.id.widget_status, "Vakitleri görmek için konum izni ver")
        }
    }
}
