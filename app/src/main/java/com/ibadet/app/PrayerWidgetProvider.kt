package com.ibadet.app

import android.app.PendingIntent
import android.graphics.Color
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
            val themeId = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
                .getString("theme_id", "emerald") ?: "emerald"
            val palette = when (themeId) {
                "mint" -> intArrayOf(Color.parseColor("#F1F8F6"), Color.WHITE, Color.parseColor("#318878"), Color.parseColor("#71847E"))
                "night" -> intArrayOf(Color.parseColor("#101B2A"), Color.parseColor("#1B2A3D"), Color.parseColor("#6D9BCB"), Color.parseColor("#A8B7CA"))
                "purple" -> intArrayOf(Color.parseColor("#F7F4FA"), Color.WHITE, Color.parseColor("#7651A6"), Color.parseColor("#82758F"))
                "gold" -> intArrayOf(Color.parseColor("#171717"), Color.parseColor("#242424"), Color.parseColor("#B38A36"), Color.parseColor("#C2B89E"))
                "ocean" -> intArrayOf(Color.parseColor("#F1F8F9"), Color.WHITE, Color.parseColor("#087F91"), Color.parseColor("#718A8E"))
                else -> intArrayOf(Color.parseColor("#F5F9F7"), Color.WHITE, Color.parseColor("#087F68"), Color.parseColor("#71847E"))
            }
            views.setInt(R.id.widget_root, "setBackgroundColor", palette[0])
            listOf(R.id.widget_card_current, R.id.widget_card_elapsed, R.id.widget_card_remaining, R.id.widget_card_next)
                .forEach { views.setInt(it, "setBackgroundColor", palette[1]) }
            views.setTextColor(R.id.widget_title, palette[2])
            listOf(R.id.widget_current, R.id.widget_elapsed, R.id.widget_remaining, R.id.widget_next)
                .forEach { views.setTextColor(it, palette[2]) }
            listOf(R.id.widget_label_current, R.id.widget_label_elapsed, R.id.widget_label_remaining, R.id.widget_label_next, R.id.widget_status)
                .forEach { views.setTextColor(it, palette[3]) }
            val prefs = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
            val hasLocation = prefs.contains("lat") && prefs.contains("lon")
            if (hasLocation) {
                val lat = prefs.getFloat("lat", 0f).toDouble()
                val lon = prefs.getFloat("lon", 0f).toDouble()
                val state = runCatching {
                    PrayerTimeEngine.calculate(
                        lat,
                        lon,
                        ZoneId.systemDefault(),
                        madhab = if (context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString("madhab", "HANAFI") == "SHAFI") com.batoulapps.adhan2.Madhab.SHAFI else com.batoulapps.adhan2.Madhab.HANAFI
                    )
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
