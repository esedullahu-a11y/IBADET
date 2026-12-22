package com.ibadet.app

import android.app.PendingIntent
import android.app.AlarmManager
import android.graphics.Color
import android.util.TypedValue
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.RemoteViews
import android.view.View
import java.time.ZoneId

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
        scheduleMinuteRefresh(context)
    }

    override fun onEnabled(context: Context) {
        scheduleMinuteRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelMinuteRefresh(context)
    }

    companion object {
        private const val ACTION_REFRESH = "com.ibadet.app.action.REFRESH_WIDGET"
        private const val WIDGET_REFRESH_INTERVAL = 60_000L

        fun scheduleMinuteRefresh(context: Context) {
            val widgetManager = AppWidgetManager.getInstance(context)
            if (widgetManager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java)).isEmpty()) return
            val intent = Intent(context, PrayerWidgetProvider::class.java).setAction(ACTION_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context, 9021, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.setInexactRepeating(
                AlarmManager.RTC,
                System.currentTimeMillis() + WIDGET_REFRESH_INTERVAL,
                WIDGET_REFRESH_INTERVAL,
                pending
            )
        }

        fun cancelMinuteRefresh(context: Context) {
            val intent = Intent(context, PrayerWidgetProvider::class.java).setAction(ACTION_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context, 9021, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            val themeId = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
                .getString("theme_id", "emerald") ?: "emerald"
            val appPreferences = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            val textScale = appPreferences.getFloat("text_scale", 1.0f).coerceIn(0.8f, 1.5f)
            val imageScale = appPreferences.getFloat("image_scale", 1.0f).coerceIn(0.85f, 1.3f)
            val widgetVisibility = mapOf(
                R.id.widget_card_current to appPreferences.getBoolean("widget_show_current", true),
                R.id.widget_card_elapsed to appPreferences.getBoolean("widget_show_elapsed", true),
                R.id.widget_card_remaining to appPreferences.getBoolean("widget_show_remaining", true),
                R.id.widget_card_next to appPreferences.getBoolean("widget_show_next", true)
            )
            widgetVisibility.forEach { (viewId, visible) ->
                views.setViewVisibility(viewId, if (visible) View.VISIBLE else View.GONE)
            }
            val density = context.resources.displayMetrics.density
            fun scaledPadding(dp: Int) = (dp * imageScale * density).toInt()
            views.setViewPadding(R.id.widget_root, scaledPadding(12), scaledPadding(12), scaledPadding(12), scaledPadding(12))
            listOf(R.id.widget_card_current, R.id.widget_card_elapsed, R.id.widget_card_remaining, R.id.widget_card_next)
                .forEach { views.setViewPadding(it, scaledPadding(10), scaledPadding(10), scaledPadding(10), scaledPadding(10)) }
            val widgetTextSizes = mapOf(
                R.id.widget_title to 15f,
                R.id.widget_current to 16f,
                R.id.widget_elapsed to 14f,
                R.id.widget_remaining to 14f,
                R.id.widget_next to 14f,
                R.id.widget_label_current to 8f,
                R.id.widget_label_elapsed to 8f,
                R.id.widget_label_remaining to 8f,
                R.id.widget_label_next to 8f,
                R.id.widget_status to 9f
            )
            widgetTextSizes.forEach { (viewId, baseSize) ->
                views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, baseSize * textScale * imageScale)
            }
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
                    val madhabLabel = if (
                        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
                            .getString("madhab", "HANAFI") == "SHAFI"
                    ) "Şâfiî" else "Hanefî"
                    views.setTextViewText(R.id.widget_status, "Türkiye • $madhabLabel • Çevrimdışı")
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
