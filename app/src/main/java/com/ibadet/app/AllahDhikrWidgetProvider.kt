package com.ibadet.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews

internal data class UniversalWidgetPalette(
    val background: Int,
    val surface: Int,
    val primary: Int,
    val secondary: Int,
    val onSurface: Int
)

internal fun universalWidgetPaletteFor(themeId: String): UniversalWidgetPalette = when (themeId) {
    DEFAULT_APP_THEME -> UniversalWidgetPalette(0xFFF4FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFF186A48.toInt(), 0xFF2374A7.toInt(), 0xFF173B49.toInt())
    "mint" -> UniversalWidgetPalette(0xFFF1F8F6.toInt(), 0xFFFFFFFF.toInt(), 0xFF318878.toInt(), 0xFF75BDAE.toInt(), 0xFF24443E.toInt())
    "night" -> UniversalWidgetPalette(0xFF101B2A.toInt(), 0xFF1B2A3D.toInt(), 0xFF315C91.toInt(), 0xFF6D9BCB.toInt(), 0xFFEAF1FA.toInt())
    "purple" -> UniversalWidgetPalette(0xFFF7F4FA.toInt(), 0xFFFFFFFF.toInt(), 0xFF7651A6.toInt(), 0xFFA78BCB.toInt(), 0xFF352746.toInt())
    "gold" -> UniversalWidgetPalette(0xFF171717.toInt(), 0xFF242424.toInt(), 0xFFB38A36.toInt(), 0xFFD4B56B.toInt(), 0xFFF5F0E4.toInt())
    "ocean" -> UniversalWidgetPalette(0xFFF1F8F9.toInt(), 0xFFFFFFFF.toInt(), 0xFF087F91.toInt(), 0xFF4DB7C2.toInt(), 0xFF173B42.toInt())
    else -> UniversalWidgetPalette(0xFFF5F9F7.toInt(), 0xFFFFFFFF.toInt(), 0xFF087F68.toInt(), 0xFF39A995.toInt(), 0xFF173B35.toInt())
}

internal data class UniversalWidgetSize(val compact: Boolean, val tiny: Boolean)

internal fun universalWidgetSizeFor(minWidthDp: Int, minHeightDp: Int): UniversalWidgetSize =
    UniversalWidgetSize(
        compact = minWidthDp < 115 || minHeightDp < 100,
        tiny = minWidthDp < 85 || minHeightDp < 80
    )

internal fun widgetOperationFor(section: String, action: String?): String? {
    val operation = when (action) {
        "com.ibadet.app.action.ALLAH_DHIKR_PLUS" -> when (section) {
            "Zikirlerim", "Allah" -> "ZIKIR_PLUS"
            "Farz Namazlarımın Tesbihatları" -> "COUNTER_PLUS"
            "Namazlarım", "Hatimlerim", "Oruçlarım" -> "TRACK_PLUS"
            "Ramazanlarım" -> "RAMADAN_PLUS"
            else -> null
        }
        "com.ibadet.app.action.ALLAH_DHIKR_MINUS" -> when (section) {
            "Zikirlerim", "Allah" -> "ZIKIR_MINUS"
            "Farz Namazlarımın Tesbihatları" -> "COUNTER_MINUS"
            "Namazlarım", "Hatimlerim", "Oruçlarım" -> "TRACK_MINUS"
            "Ramazanlarım" -> "RAMADAN_MINUS"
            else -> null
        }
        else -> null
    }
    return operation
}

internal fun widgetSectionOpenTarget(section: String): String? =
    if (section == "Vakitler") null else section

class AllahDhikrWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
        val section = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) widgetPrefs.getString("widget_${widgetId}_section", "Zikirlerim") ?: "Zikirlerim" else "Zikirlerim"
        val item = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) widgetPrefs.getString("widget_${widgetId}_item", "Allah") ?: "Allah" else "Allah"
        if (intent.action == ACTION_SESSION_FINISH) {
            val sessionSection = when (section) {
                "Allah" -> "Zikirlerim"
                "Namazlarım" -> if (item.isNotBlank() && item != "Genel") "Namazlarım • $item" else "Namazlarım"
                else -> section
            }
            val sessionItem = if (sessionSection in setOf("Namazlarım", "Hatimlerim", "Oruçlarım", "Ramazanlarım")) "Genel" else item
            CounterHistoryStore.finishSession(context, sessionSection, sessionItem)
            refreshAll(context)
            val open = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_SECTION, section)
                putExtra(MainActivity.EXTRA_OPEN_ITEM, item)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(open)
            return
        }
        val operation = widgetOperationFor(section, intent.action) ?: return
        WidgetActionStore.enqueue(context, section, operation, item)
        val open = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_SECTION, section)
            putExtra(MainActivity.EXTRA_OPEN_ITEM, item)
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
        private const val ACTION_SESSION_FINISH = "com.ibadet.app.action.ALLAH_SESSION_FINISH"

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
            val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
            val section = widgetPrefs.getString("widget_${id}_section", "Zikirlerim") ?: "Zikirlerim"
            val item = widgetPrefs.getString("widget_${id}_item", "Allah") ?: "Allah"
            val appPrefs = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            val themeId = appPrefs.getString("theme_id", DEFAULT_APP_THEME) ?: DEFAULT_APP_THEME
            val palette = universalWidgetPaletteFor(themeId)
            val scale = appPrefs.getFloat("text_scale", 1f).coerceIn(0.8f, 1.5f)
            val imageScale = appPrefs.getFloat("image_scale", 1f).coerceIn(0.85f, 1.3f)
            val density = context.resources.displayMetrics.density
            val options = manager.getAppWidgetOptions(id)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val sizePolicy = universalWidgetSizeFor(minWidth, minHeight)
            val compact = sizePolicy.compact
            val tiny = sizePolicy.tiny
            val padding = if (tiny) 4 else if (compact) 7 else 12
            views.setViewPadding(R.id.allah_widget_root, (padding * imageScale * density).toInt(), (padding * imageScale * density).toInt(), (padding * imageScale * density).toInt(), (padding * imageScale * density).toInt())
            views.setInt(R.id.allah_widget_root, "setBackgroundColor", palette.background)
            views.setTextColor(R.id.allah_widget_heading_text, palette.primary)
            views.setTextColor(R.id.allah_widget_title, palette.primary)
            views.setTextColor(R.id.allah_widget_name, palette.onSurface)
            views.setTextColor(R.id.allah_widget_count, palette.primary)
            views.setTextColor(R.id.allah_widget_session, palette.secondary)
            views.setInt(R.id.allah_widget_minus, "setBackgroundColor", palette.surface)
            views.setInt(R.id.allah_widget_plus, "setBackgroundColor", palette.primary)
            views.setTextColor(R.id.allah_widget_minus, palette.primary)
            views.setTextColor(R.id.allah_widget_plus, 0xFFFFFFFF.toInt())
            views.setViewPadding(R.id.allah_widget_name, 0, if (tiny) 0 else (5 * density).toInt(), 0, 0)
            views.setViewPadding(R.id.allah_widget_count, 0, (2 * density).toInt(), 0, (2 * density).toInt())
            views.setTextViewTextSize(R.id.allah_widget_title, TypedValue.COMPLEX_UNIT_SP, (if (compact) 9f else 13f) * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_name, TypedValue.COMPLEX_UNIT_SP, (if (tiny) 13f else if (compact) 17f else 22f) * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_count, TypedValue.COMPLEX_UNIT_SP, (if (tiny) 11f else if (compact) 14f else 19f) * scale * imageScale)
            views.setTextViewTextSize(R.id.allah_widget_session, TypedValue.COMPLEX_UNIT_SP, (if (tiny) 6f else if (compact) 8f else 9f) * scale)
            views.setViewVisibility(R.id.allah_widget_title, if (tiny) android.view.View.GONE else android.view.View.VISIBLE)
            val supportsCounter = section in setOf("Zikirlerim", "Allah", "Namazlarım", "Hatimlerim", "Oruçlarım", "Ramazanlarım", "Farz Namazlarımın Tesbihatları")
            views.setViewVisibility(R.id.allah_widget_controls, if (supportsCounter) android.view.View.VISIBLE else android.view.View.GONE)
            views.setTextViewTextSize(R.id.allah_widget_plus, TypedValue.COMPLEX_UNIT_SP, if (tiny) 14f else if (compact) 16f else 20f)
            views.setTextViewTextSize(R.id.allah_widget_minus, TypedValue.COMPLEX_UNIT_SP, if (tiny) 14f else if (compact) 16f else 20f)
            val genericItems = setOf("Genel içerik", "Oruç günleri", "Ramazan günleri", "Kur’an sayfaları (1–604)")
            views.setTextViewText(R.id.allah_widget_name, if (item in genericItems) PersonalizationStore.label(context,section) else PersonalizationStore.counterLabel(context,section,item))
            views.setTextViewText(R.id.allah_widget_count, widgetSummaryFor(context, section, item))
            val sessionSnapshot = widgetSessionFor(context, section, item)
            val sessionSummary = widgetSessionSummaryFor(context, section, item)
            val visibleSessionSummary = if (tiny) {
                sessionSnapshot?.let { "Oturum +${it.plusTotal}/−${it.minusTotal}" }
                    ?: sessionSummary?.substringAfterLast("\n")
            } else sessionSummary
            views.setTextViewText(R.id.allah_widget_session, visibleSessionSummary.orEmpty())
            views.setViewVisibility(R.id.allah_widget_session,
                if (!visibleSessionSummary.isNullOrBlank()) android.view.View.VISIBLE else android.view.View.GONE)
            val pendingCount = WidgetActionStore.pending(context).size
            val appearancePrefs = context.getSharedPreferences("ibadet_heading_appearance", Context.MODE_PRIVATE)
            val appearanceMode = appearancePrefs.getString("mode_$section", "default") ?: "default"
            val headingText = appearancePrefs.getString("text_$section", "").orEmpty()
            val headingImage = appearancePrefs.getString("image_$section", null)
            views.setViewVisibility(R.id.allah_widget_heading_image, android.view.View.GONE)
            views.setViewVisibility(R.id.allah_widget_heading_text, android.view.View.GONE)
            when (appearanceMode) {
                "image" -> {
                    val uri = headingImage?.let { android.net.Uri.parse(it) }
                    val bitmap = uri?.let { imageUri ->
                        runCatching {
                            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            context.contentResolver.openInputStream(imageUri)?.use {
                                android.graphics.BitmapFactory.decodeStream(it, null, bounds)
                            }
                            val sample = if (bounds.outWidth > 192 || bounds.outHeight > 192) 4 else 1
                            val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                            context.contentResolver.openInputStream(imageUri)?.use {
                                android.graphics.BitmapFactory.decodeStream(it, null, options)
                            }
                        }.getOrNull()
                    }
                    if (bitmap != null) {
                        views.setImageViewBitmap(R.id.allah_widget_heading_image, bitmap)
                        views.setViewVisibility(R.id.allah_widget_heading_image, android.view.View.VISIBLE)
                    } else {
                        views.setTextViewText(R.id.allah_widget_heading_text, defaultHeadingSymbol(section))
                        views.setViewVisibility(R.id.allah_widget_heading_text, android.view.View.VISIBLE)
                    }
                }
                "text" -> {
                    views.setTextViewText(R.id.allah_widget_heading_text, headingText.ifBlank { section.take(5).uppercase(java.util.Locale("tr", "TR")) })
                    views.setViewVisibility(R.id.allah_widget_heading_text, android.view.View.VISIBLE)
                }
                else -> {
                    views.setTextViewText(R.id.allah_widget_heading_text, defaultHeadingSymbol(section))
                    views.setViewVisibility(R.id.allah_widget_heading_text, android.view.View.VISIBLE)
                }
            }
            views.setTextViewText(R.id.allah_widget_title, PersonalizationStore.label(context,section))
            views.setTextViewTextSize(R.id.allah_widget_title, TypedValue.COMPLEX_UNIT_SP, (if (compact) 9f else 13f) * scale)
            views.setTextViewTextSize(R.id.allah_widget_heading_text, TypedValue.COMPLEX_UNIT_SP, if (compact) 8f else 10f)
            views.setViewVisibility(R.id.allah_widget_title, if (tiny) android.view.View.GONE else android.view.View.VISIBLE)
            if (pendingCount > 0) {
                views.setTextViewText(R.id.allah_widget_count, "Onay bekleyen: $pendingCount • " + widgetSummaryFor(context, section, item))
            }
            val sectionOpen = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_SECTION, widgetSectionOpenTarget(section))
                putExtra(MainActivity.EXTRA_OPEN_ITEM, item)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val sectionPending = PendingIntent.getActivity(context, id + 7000, sectionOpen, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.allah_widget_root, sectionPending)
            views.setOnClickPendingIntent(R.id.allah_widget_name, sectionPending)
            views.setOnClickPendingIntent(R.id.allah_widget_plus, actionIntent(context, ACTION_PLUS, id + 7100, id))
            views.setOnClickPendingIntent(R.id.allah_widget_minus, actionIntent(context, ACTION_MINUS, id + 7200, id))
            val sessionPending = if (widgetSessionFor(context, section, item) != null)
                actionIntent(context, ACTION_SESSION_FINISH, id + 7300, id) else sectionPending
            views.setOnClickPendingIntent(R.id.allah_widget_count, sectionPending)
            views.setOnClickPendingIntent(R.id.allah_widget_session, sessionPending)
            views.setOnClickPendingIntent(R.id.allah_widget_title, sectionPending)
            manager.updateAppWidget(id, views)
        }

        private fun defaultHeadingSymbol(section: String): String = when (section) {
            "Namazlarım" -> "۞"
            "Oruçlarım" -> "☾"
            "Zikirlerim", "Farz Namazlarımın Tesbihatları" -> "ت"
            "Hatimlerim" -> "۝"
            "Kur’an-ı Kerim" -> "ق"
            "Peygamberlerimiz" -> "✧"
            "Allah" -> "ALLAH"
            "Canlı Yayın" -> "▶"
            "Notlarım" -> "✎"
            "Geçmişlerim" -> "↶"
            "Ramazanlarım" -> "☪"
            "Takvimim" -> "▦"
            "Ayarlarım" -> "⚙"
            "Vakitler" -> "☀"
            else -> "•"
        }

        private fun widgetSessionSection(section: String, item: String): String = when (section) {
            "Allah" -> "Zikirlerim"
            "Namazlarım" -> if (item.isNotBlank() && item != "Genel") "Namazlarım • $item" else "Namazlarım"
            else -> section
        }

        private fun widgetSessionItem(section: String, item: String): String =
            if (section in setOf("Namazlarım", "Hatimlerim", "Oruçlarım", "Ramazanlarım")) "Genel" else item

        internal fun widgetSessionFor(context: Context, section: String, item: String): CounterSessionSnapshot? {
            val sessionSection = widgetSessionSection(section, item)
            val sessionItem = widgetSessionItem(section, item)
            return CounterHistoryStore.session(context, sessionSection, sessionItem)
        }

        internal fun widgetSessionSummaryFor(context: Context, section: String, item: String): String? {
            val sessionSection = widgetSessionSection(section, item)
            val sessionItem = widgetSessionItem(section, item)
            val session = widgetSessionFor(context, section, item)
            val calendar = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val dayStart = calendar.timeInMillis
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            val (plus, minus) = CounterHistoryStore.dailyTotals(
                context, sessionSection, sessionItem, dayStart, calendar.timeInMillis
            )
            val lines = mutableListOf<String>()
            if (session != null) {
                lines.add("Oturum: ${session.startValue} → ${session.currentValue} • +${session.plusTotal} / −${session.minusTotal} • Bitir")
            }
            if (plus > 0 || minus > 0) lines.add("Bugün: +$plus / −$minus")
            return lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
        }

        internal fun widgetSummaryFor(context: Context, section: String, item: String): String {
            val zikirCount = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
                .getInt("dhikr_" + item, ALLAH_DHIKR_BASELINE)
            return widgetSummary(context, section, item, zikirCount)
        }

        private fun widgetSummary(context: Context, section: String, item: String, zikirCount: Int): String {
            val tracking = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            val completed = tracking.getStringSet("completed", emptySet()).orEmpty()
            val numberFormat = java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr", "TR"))
            return when (section) {
                "Zikirlerim", "Allah" -> numberFormat.format(zikirCount)
                "Namazlarım", "Hatimlerim", "Oruçlarım" -> {
                    val prefix = if (section == "Namazlarım" && item != "Genel") "Namazlarım • $item:" else "$section:"
                    val count = if (section == "Namazlarım" && item == "Genel") {
                        completed.count { it.startsWith("Namazlarım:") || it.startsWith("Namazlarım •") }
                    } else completed.count { it.startsWith(prefix) }
                    val target = if (section == "Hatimlerim") " / 604" else ""
                    "Tamamlanan: ${numberFormat.format(count)}$target"
                }
                "Farz Namazlarımın Tesbihatları" -> {
                    val p = context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", Context.MODE_PRIVATE)
                    "Tamamlanan: ${numberFormat.format(p.getInt("counter_" + item, 0))}"
                }
                "Ramazanlarım" -> {
                    val p = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
                    "Kayıt: ${p.getStringSet("days", emptySet()).orEmpty().size}"
                }
                "Notlarım" -> {
                    val p = context.getSharedPreferences("ibadet_feature_Notlarım", Context.MODE_PRIVATE)
                    val latest = p.getStringSet("items", emptySet()).orEmpty()
                        .maxByOrNull { it.substringBefore("|").toLongOrNull() ?: 0L }
                    if (latest == null) "Henüz not yok" else "Son not: ${latest.substringAfter("|", latest).take(42)}"
                }
                "Geçmişlerim" -> {
                    val p = context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE)
                    val legacyCount = p.getStringSet("entries", emptySet()).orEmpty().size
                    val counterCount = CounterHistoryStore.history(context).size
                    "Kayıt: ${legacyCount + counterCount}"
                }
                "Vakitler" -> "17 vakit • 3 kerahat"
                "Kur’an-ı Kerim" -> {
                    val quran = context.getSharedPreferences("ibadet_quran", Context.MODE_PRIVATE)
                    val location = quran.getString("last_location", "Sayfalar:1") ?: "Sayfalar:1"
                    "Kaldığın yer: ${location.replace(":", " ")}"
                }
                "Peygamberlerimiz" -> "Peygamberlerin hayatı ve kıssaları"
                "Canlı Yayın" -> "Mekke • Medine"
                "Takvimim" -> {
                    val today = java.time.LocalDate.now()
                    val gregorian = today.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM", java.util.Locale("tr", "TR")))
                    val hijri = java.time.chrono.HijrahDate.now()
                    "$gregorian • Hicrî ${hijri.get(java.time.temporal.ChronoField.DAY_OF_MONTH)}/${hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)}"
                }
                "Ayarlarım" -> {
                    val theme = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
                        .getString("theme_id", "emerald") ?: "emerald"
                    "Tema: $theme"
                }
                else -> "Bölümü açmak için dokun"
            }
        }

        private fun actionIntent(context: Context, action: String, requestCode: Int, widgetId: Int): PendingIntent {
            val intent = Intent(context, AllahDhikrWidgetProvider::class.java).setAction(action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
