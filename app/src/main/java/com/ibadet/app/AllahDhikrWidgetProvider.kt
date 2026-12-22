package com.ibadet.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews

class AllahDhikrWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
        val current = prefs.getInt("dhikr_Allah", ALLAH_DHIKR_BASELINE)
        when (intent.action) {
            ACTION_PLUS -> prefs.edit().putInt("dhikr_Allah", current + 1).apply()
            ACTION_MINUS -> prefs.edit().putInt("dhikr_Allah", (current - 1).coerceAtLeast(0)).apply()
            else -> return
        }
        refreshAll(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        private const val ACTION_PLUS = "com.ibadet.app.action.ALLAH_DHIKR_PLUS"
        private const val ACTION_MINUS = "com.ibadet.app.action.ALLAH_DHIKR_MINUS"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, AllahDhikrWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_allah)
            val prefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
            val count = prefs.getInt("dhikr_Allah", ALLAH_DHIKR_BASELINE)
            val appPrefs = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            val scale = appPrefs.getFloat("text_scale", 1f).coerceIn(0.8f, 1.5f)
            val imageScale = appPrefs.getFloat("image_scale", 1f).coerceIn(0.85f, 1.3f)
            val density = context.resources.displayMetrics.density
            views.setViewPadding(R.id.allah_widget_root, (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt())
            views.setTextViewTextSize(R.id.allah_widget_title, TypedValue.COMPLEX_UNIT_SP, 13f * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_name, TypedValue.COMPLEX_UNIT_SP, 22f * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_count, TypedValue.COMPLEX_UNIT_SP, 19f * scale * imageScale)
            views.setTextViewText(R.id.allah_widget_count, java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr", "TR")).format(count))
            val open = PendingIntent.getActivity(context, id + 7000, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.allah_widget_root, open)
            views.setOnClickPendingIntent(R.id.allah_widget_plus, actionIntent(context, ACTION_PLUS, id + 7100))
            views.setOnClickPendingIntent(R.id.allah_widget_minus, actionIntent(context, ACTION_MINUS, id + 7200))
            manager.updateAppWidget(id, views)
        }

        private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, AllahDhikrWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
