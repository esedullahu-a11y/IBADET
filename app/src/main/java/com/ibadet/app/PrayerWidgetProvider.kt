package com.ibadet.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.time.ZoneId
import java.util.Locale

internal fun prayerWidgetPaletteFor(themeId: String): IntArray = when (themeId) {
    "mint" -> intArrayOf(0xFFF1F8F6.toInt(), 0xFFFFFFFF.toInt(), 0xFF318878.toInt(), 0xFF71847E.toInt(), 0xFF24443E.toInt())
    "night" -> intArrayOf(0xFF101B2A.toInt(), 0xFF1B2A3D.toInt(), 0xFF6D9BCB.toInt(), 0xFFA8B7CA.toInt(), 0xFFEAF1FA.toInt())
    "purple" -> intArrayOf(0xFFF7F4FA.toInt(), 0xFFFFFFFF.toInt(), 0xFF7651A6.toInt(), 0xFF82758F.toInt(), 0xFF352746.toInt())
    "gold" -> intArrayOf(0xFF171717.toInt(), 0xFF242424.toInt(), 0xFFB38A36.toInt(), 0xFFC2B89E.toInt(), 0xFFF5F0E4.toInt())
    "ocean" -> intArrayOf(0xFFF1F8F9.toInt(), 0xFFFFFFFF.toInt(), 0xFF087F91.toInt(), 0xFF718A8E.toInt(), 0xFF173B42.toInt())
    else -> intArrayOf(0xFFF5F9F7.toInt(), 0xFFFFFFFF.toInt(), 0xFF087F68.toInt(), 0xFF71847E.toInt(), 0xFF173B35.toInt())
}

internal data class KerahatWidgetTimerState(
    val phaseText: String,
    val showTimer: Boolean,
    val remainingMillis: Long
)

internal fun kerahatWidgetTimerState(startMillis: Long, endMillis: Long, nowMillis: Long): KerahatWidgetTimerState {
    val countdown = PrayerTimeEngine.kerahatCountdown(startMillis, endMillis, nowMillis)
    return if (countdown.isCounting) {
        KerahatWidgetTimerState(countdown.phaseText, true, countdown.remainingMillis)
    } else {
        KerahatWidgetTimerState("Kerahat sona erdi • 00:00:00", false, 0L)
    }
}

internal enum class PrayerWidgetLayoutMode { COMPACT, MEDIUM, SCHEDULE }

internal fun prayerWidgetDisplayName(context: Context, label: String): String =
    PrayerScheduleOrder.displayName(context, label.uppercase(Locale("tr", "TR")))

internal val prayerWidgetSlotKeys = listOf(
    "seher", "imsak", "sabah", "gunes_vakti", "israk", "oglen_kerahat", "oglen",
    "ikindi", "aksam_kerahat", "aksam", "evvabin", "yatsi", "vitr",
    "kabir_nur", "teheccud"
)

internal fun prayerWidgetLayoutModeForSize(widthDp: Int, heightDp: Int): PrayerWidgetLayoutMode = when {
    widthDp >= 250 && heightDp >= 250 -> PrayerWidgetLayoutMode.SCHEDULE
    (widthDp >= 125 && heightDp >= 125) || (widthDp >= 200 && heightDp >= 90) -> PrayerWidgetLayoutMode.MEDIUM
    else -> PrayerWidgetLayoutMode.COMPACT
}

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH || intent.action == ACTION_KERAHAT_BOUNDARY_REFRESH) refreshAll(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
        scheduleMinuteRefresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        updateWidget(context, manager, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        scheduleMinuteRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelMinuteRefresh(context)
        cancelKerahatBoundaryRefresh(context)
    }

    companion object {
        private const val ACTION_REFRESH = "com.ibadet.app.action.REFRESH_WIDGET"
        private const val ACTION_KERAHAT_BOUNDARY_REFRESH = "com.ibadet.app.action.KERAHAT_BOUNDARY_REFRESH"
        private const val WIDGET_REFRESH_INTERVAL = 60_000L

        fun scheduleMinuteRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java)).isEmpty()) return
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

        private fun scheduleNextKerahatBoundary(context: Context, periods: List<KerahatPeriod>, now: Long) {
            val nextBoundary = PrayerTimeEngine.nextKerahatBoundary(periods, now) ?: return
            val intent = Intent(context, PrayerWidgetProvider::class.java).setAction(ACTION_KERAHAT_BOUNDARY_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context, 9022, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBoundary, pending)
            } else {
                try {
                    alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBoundary, pending)
                } catch (_: SecurityException) {
                    alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBoundary, pending)
                }
            }
        }

        private fun cancelKerahatBoundaryRefresh(context: Context) {
            val intent = Intent(context, PrayerWidgetProvider::class.java).setAction(ACTION_KERAHAT_BOUNDARY_REFRESH)
            val pending = PendingIntent.getBroadcast(
                context, 9022, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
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
            manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
                .forEach { updateWidget(context, manager, it) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            val appPrefs = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            val themeId = appPrefs.getString("theme_id", "emerald") ?: "emerald"
            val textScale = appPrefs.getFloat("text_scale", 1f).coerceIn(0.8f, 1.5f)
            val imageScale = appPrefs.getFloat("image_scale", 1f).coerceIn(0.85f, 1.3f)
            val options = manager.getAppWidgetOptions(widgetId)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 280)
            // Launcher ölçüleri hücre aralıklarına göre değişebildiği için 3x2 yatay widget da orta düzeni kullanır.
            val layoutMode = prayerWidgetLayoutModeForSize(width, height)
            views.setViewVisibility(R.id.widget_compact_container, if (layoutMode == PrayerWidgetLayoutMode.COMPACT) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_medium_container, if (layoutMode == PrayerWidgetLayoutMode.MEDIUM) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_schedule_container, if (layoutMode == PrayerWidgetLayoutMode.SCHEDULE) View.VISIBLE else View.GONE)

            val palette = prayerWidgetPaletteFor(themeId)
            views.setInt(R.id.widget_root, "setBackgroundColor", palette[0])
            views.setTextColor(R.id.widget_title, palette[2])
            views.setTextColor(R.id.widget_status, palette[3])
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 13f * textScale * imageScale)
            views.setTextViewTextSize(R.id.widget_status, TypedValue.COMPLEX_UNIT_SP, 9f * textScale * imageScale)
            views.setTextViewTextSize(R.id.widget_small_current, TypedValue.COMPLEX_UNIT_SP, 12f * textScale * imageScale)
            views.setTextViewTextSize(R.id.widget_small_next, TypedValue.COMPLEX_UNIT_SP, 10f * textScale * imageScale)

            val locationPrefs = context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
            val hasLocation = locationPrefs.contains("lat") && locationPrefs.contains("lon")
            val state = if (hasLocation) runCatching {
                PrayerTimeEngine.calculate(
                    locationPrefs.getFloat("lat", 0f).toDouble(),
                    locationPrefs.getFloat("lon", 0f).toDouble(),
                    ZoneId.systemDefault(),
                    madhab = if (appPrefs.getString("madhab", "HANAFI") == "SHAFI") {
                        com.batoulapps.adhan2.Madhab.SHAFI
                    } else {
                        com.batoulapps.adhan2.Madhab.HANAFI
                    }
                )
            }.getOrNull() else null

            if (state == null) {
                cancelKerahatBoundaryRefresh(context)
                views.setTextViewText(R.id.widget_status, "Vakitler için uygulamada konum izni ver.")
                views.setTextViewText(R.id.widget_small_current, "KONUM GEREKLİ")
                views.setTextViewText(R.id.widget_small_next, "Vakitleri hesaplamak için konumunu aç.")
                listOf("gunes", "oglen", "aksam").forEach { key ->
                    val timeId = context.resources.getIdentifier("widget_medium_${key}_time", "id", context.packageName)
                    val phaseId = context.resources.getIdentifier("widget_medium_${key}_phase", "id", context.packageName)
                    val timerId = context.resources.getIdentifier("widget_medium_${key}_timer", "id", context.packageName)
                    if (timeId != 0) views.setTextViewText(timeId, "--:-- – --:--")
                    if (phaseId != 0) views.setTextViewText(phaseId, "Konum izni bekleniyor")
                    if (timerId != 0) views.setTextViewText(timerId, "--:--:--")
                }
                // Konum izni kaldırılırsa önceki konuma ait 17 vakit kartı
                // widget üzerinde görünmeye devam etmemeli.
                prayerWidgetSlotKeys.forEach { key ->
                    val tileId = context.resources.getIdentifier("widget_tile_${key}", "id", context.packageName)
                    if (tileId != 0) views.setViewVisibility(tileId, View.GONE)
                }
            } else {
                val itemByName = PrayerTimeEngine.dailyDisplayItems(state, System.currentTimeMillis()).associateBy { it.name }
                val items = PrayerScheduleOrder.load(context).mapNotNull { itemByName[it] }
                views.setTextViewText(
                    R.id.widget_status,
                    "ŞU AN: ${prayerWidgetDisplayName(context, state.currentName).uppercase()} • ${PrayerTimeEngine.formatDuration(state.remainingMillis)} kaldı • SONRAKİ: ${prayerWidgetDisplayName(context, state.nextName).uppercase()} ${PrayerTimeEngine.formatClock(state.nextMillis)}"
                )
                views.setTextViewText(
                    R.id.widget_small_current,
                    "${prayerWidgetDisplayName(context, state.currentName).uppercase()} • ${PrayerTimeEngine.formatDuration(state.remainingMillis)}"
                )
                views.setTextViewText(
                    R.id.widget_small_next,
                    "SONRAKİ: ${prayerWidgetDisplayName(context, state.nextName).uppercase()} • ${PrayerTimeEngine.formatClock(state.nextMillis)}"
                )
                val now = System.currentTimeMillis()
                scheduleNextKerahatBoundary(
                    context,
                    PrayerTimeEngine.kerahatPeriods(state.sunriseMillis, state.dhuhrMillis, state.maghribMillis),
                    now
                )
                val kerahatItems = items.filter { it.isKerahat }
                val mediumKerahatIds = mapOf(
                    "GÜNEŞ" to "gunes",
                    "ÖĞLEN KERAHATİ" to "oglen",
                    "AKŞAM KERAHATİ" to "aksam"
                )
                kerahatItems.forEach { item ->
                    val key = mediumKerahatIds[item.name] ?: return@forEach
                    val nameId = context.resources.getIdentifier("widget_medium_${key}_name", "id", context.packageName)
                    val timeId = context.resources.getIdentifier("widget_medium_${key}_time", "id", context.packageName)
                    val phaseId = context.resources.getIdentifier("widget_medium_${key}_phase", "id", context.packageName)
                    val timerId = context.resources.getIdentifier("widget_medium_${key}_timer", "id", context.packageName)
                    val detailId = context.resources.getIdentifier("widget_medium_${key}_detail", "id", context.packageName)
                    if (nameId != 0) views.setTextViewText(nameId, prayerWidgetDisplayName(context, item.name))
                    if (detailId != 0) views.setTextViewText(detailId, item.detailText)
                    if (timeId != 0) views.setTextViewText(timeId, item.timeText)
                    val start = item.startMillis ?: now
                    val end = item.endMillis ?: now
                    val timerState = kerahatWidgetTimerState(start, end, now)
                    if (phaseId != 0) views.setTextViewText(phaseId, timerState.phaseText)
                    if (timerId != 0) {
                        if (timerState.showTimer) {
                            views.setChronometer(timerId, SystemClock.elapsedRealtime() + timerState.remainingMillis, "%s", true)
                            views.setViewVisibility(timerId, View.VISIBLE)
                        } else {
                            // Chronometer count-up mode after the end would show elapsed device uptime.
                            // Hide it and keep a stable 00:00:00 result in the phase label instead.
                            views.setViewVisibility(timerId, View.GONE)
                        }
                    }
                }
                prayerWidgetSlotKeys.forEachIndexed { index, key ->
                    val item = items.getOrNull(index)
                    val tileId = context.resources.getIdentifier("widget_tile_${key}", "id", context.packageName)
                    val nameId = context.resources.getIdentifier("widget_item_${key}_name", "id", context.packageName)
                    val timeId = context.resources.getIdentifier("widget_item_${key}_time", "id", context.packageName)
                    val detailId = context.resources.getIdentifier("widget_item_${key}_detail", "id", context.packageName)
                    val phaseId = context.resources.getIdentifier("widget_item_${key}_phase", "id", context.packageName)
                    val timerId = context.resources.getIdentifier("widget_item_${key}_timer", "id", context.packageName)
                    if (item == null) {
                        if (tileId != 0) views.setViewVisibility(tileId, View.GONE)
                        return@forEachIndexed
                    }
                    if (tileId != 0) {
                        views.setViewVisibility(tileId, View.VISIBLE)
                        views.setInt(tileId, "setBackgroundColor", if (item.isKerahat) 0xFFFFEBEE.toInt() else palette[1])
                    }
                    val textColor = if (item.isKerahat) 0xFFC62828.toInt() else palette[4]
                    if (nameId != 0) {
                        views.setTextViewText(nameId, prayerWidgetDisplayName(context, item.name))
                        views.setTextColor(nameId, textColor)
                    }
                    if (timeId != 0) {
                        views.setTextViewText(timeId, item.timeText)
                        views.setTextColor(timeId, textColor)
                    }
                    if (detailId != 0) {
                        views.setTextViewText(detailId, item.detailText)
                        views.setTextColor(detailId, palette[3])
                    }
                    if (phaseId != 0) views.setViewVisibility(phaseId, View.GONE)
                    if (timerId != 0) views.setViewVisibility(timerId, View.GONE)
                    if (item.isKerahat && phaseId != 0 && timerId != 0) {
                        val start = item.startMillis ?: now
                        val end = item.endMillis ?: now
                        val timerState = kerahatWidgetTimerState(start, end, now)
                        views.setTextViewText(phaseId, timerState.phaseText)
                        views.setTextColor(phaseId, textColor)
                        views.setViewVisibility(phaseId, View.VISIBLE)
                        if (timerState.showTimer) {
                            views.setChronometer(timerId, SystemClock.elapsedRealtime() + timerState.remainingMillis, "%s", true)
                            views.setTextColor(timerId, textColor)
                            views.setViewVisibility(timerId, View.VISIBLE)
                        } else {
                            // Keep the ended state fixed at zero instead of switching to count-up.
                            views.setViewVisibility(timerId, View.GONE)
                        }
                    }
                }
            }
            manager.updateAppWidget(widgetId, views)
        }

    }
}
