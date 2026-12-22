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
        val operation = when (intent.action) {
            ACTION_PLUS -> "ZIKIR_PLUS"
            ACTION_MINUS -> "ZIKIR_MINUS"
            else -> return
        }
        WidgetActionStore.enqueue(context, "Zikirlerim", operation, "Allah")
        val open = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_SECTION, "Zikirlerim")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(open)
        refreshAll(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        updateOne(context, manager, appWidgetId)
    }

    companion object {
        private const val ACTION_PLUS = "com.ibadet.app.action.ALLAH_DHIKR_PLUS"
        private const val ACTION_MINUS = "com.ibadet.app.action.ALLAH_DHIKR_MINUS"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, AllahDhikrWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        fun refreshWidget(context: Context, id: Int) {
            updateOne(context, AppWidgetManager.getInstance(context), id)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_allah)
            val prefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
            val count = prefs.getInt("dhikr_Allah", ALLAH_DHIKR_BASELINE)
            val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
            val section = widgetPrefs.getString("widget_${id}_section", "Zikirlerim") ?: "Zikirlerim"
            val appPrefs = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            val scale = appPrefs.getFloat("text_scale", 1f).coerceIn(0.8f, 1.5f)
            val imageScale = appPrefs.getFloat("image_scale", 1f).coerceIn(0.85f, 1.3f)
            val density = context.resources.displayMetrics.density
            views.setViewPadding(R.id.allah_widget_root, (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt(), (12 * imageScale * density).toInt())
            views.setTextViewTextSize(R.id.allah_widget_title, TypedValue.COMPLEX_UNIT_SP, 13f * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_name, TypedValue.COMPLEX_UNIT_SP, 22f * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_count, TypedValue.COMPLEX_UNIT_SP, 19f * scale * imageScale)
            views.setTextViewText(R.id.allah_widget_count, if (section == "Zikirlerim") java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr", "TR")).format(count) else "Bölümü açmak için dokun")
            val pendingCount = WidgetActionStore.pending(context).size
            views.setTextViewText(R.id.allah_widget_title, if (pendingCount > 0) "İBADET • $pendingCount ONAY BEKLİYOR" else "ﷲ • İBADET ZİKİR WIDGET'I")
            val open = PendingIntent.getActivity(context, id + 7000, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val sectionOpen = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_SECTION, if (section == "Vakitler") null else section)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val sectionPending = PendingIntent.getActivity(context, id + 7000, sectionOpen, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.allah_widget_root, sectionPending)
            views.setViewVisibility(R.id.allah_widget_controls, if (section == "Zikirlerim") android.view.View.VISIBLE else android.view.View.GONE)
            views.setOnClickPendingIntent(R.id.allah_widget_plus, actionIntent(context, ACTION_PLUS, id + 7100))
            views.setOnClickPendingIntent(R.id.allah_widget_minus, actionIntent(context, ACTION_MINUS, id + 7200))
            val configure = Intent(context, ProgressWidgetConfigureActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            val configurePending = PendingIntent.getActivity(context, id + 7300, configure, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.allah_widget_title, configurePending)
            manager.updateAppWidget(id, views)
        }

        private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, AllahDhikrWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
