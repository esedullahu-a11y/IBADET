package com.ibadet.app

import android.content.Context

/**
 * Tek vakit sırası kaynağı: uygulama cetveli, widget ve bildirim ayarları.
 * Kullanıcı sıralamayı değiştirdiğinde bilinmeyen/eksik adlar güvenli biçimde tamamlanır.
 */
object PrayerScheduleOrder {
    const val PREFERENCES = "ibadet_preferences"
    const val KEY = "prayer_display_order"

    val defaultOrder = listOf(
        "SEHER", "İMSAK", "SABAH", "GÜNEŞ", "İŞRAK",
        "ÖĞLEN KERAHATİ", "ÖĞLEN", "İKİNDİ",
        "AKŞAM KERAHATİ", "AKŞAM", "EVVABİN",
        "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
    )

    val notificationOrder = listOf(
        "SEHER", "GÜNEŞ", "İMSAK", "SABAH", "GÜNEŞ KERAHATİ", "İŞRAK",
        "ÖĞLEN ÖNCESİ KERAHATİ", "ÖĞLEN", "İKİNDİ",
        "AKŞAM ÖNCESİ KERAHATİ", "AKŞAM", "EVVABİN",
        "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD", "SAHUR", "İFTAR"
    )

    private const val DISPLAY_NAME_PREFIX = "prayer_display_name_"\n    private const val VISIBLE_NAMES_KEY = "prayer_visible_names"

    fun displayName(context: Context, canonicalName: String): String =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(DISPLAY_NAME_PREFIX + canonicalName, null)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: canonicalName

    fun saveDisplayName(context: Context, canonicalName: String, displayName: String) {
        val value = displayName.trim().take(24)
        val editor = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
        if (value.isEmpty() || value == canonicalName) editor.remove(DISPLAY_NAME_PREFIX + canonicalName)
        else editor.putString(DISPLAY_NAME_PREFIX + canonicalName, value)
        editor.apply()
        PrayerWidgetProvider.refreshAll(context)
    }

    fun visibleItems(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val stored = prefs.getString(VISIBLE_NAMES_KEY, null) ?: return defaultOrder
        val visible = stored.split("|").filter { it in defaultOrder }.toSet()
        return defaultOrder.filter { it in visible }
    }

    fun isVisible(context: Context, name: String): Boolean = name in visibleItems(context)

    fun setVisible(context: Context, name: String, visible: Boolean) {
        require(name in defaultOrder)
        val updated = visibleItems(context).toMutableSet()
        if (visible) updated.add(name) else updated.remove(name)
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
            .putString(VISIBLE_NAMES_KEY, defaultOrder.filter { it in updated }.joinToString("|"))
            .apply()
        PrayerWidgetProvider.refreshAll(context)
    }

    fun restoreAllVisible(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().remove(VISIBLE_NAMES_KEY).apply()
        PrayerWidgetProvider.refreshAll(context)
    }

    fun normalize(order: List<String>): List<String> {
        val normalized = order.filter { it in defaultOrder }.distinct().toMutableList()
        defaultOrder.forEachIndexed { index, item ->
            if (item !in normalized) {
                val nextExisting = defaultOrder.drop(index + 1).firstOrNull { it in normalized }
                val insertAt = nextExisting?.let(normalized::indexOf) ?: normalized.size
                normalized.add(insertAt, item)
            }
        }
        // SEHER is the user's required first item, including for existing saved orders.
        return defaultOrder.filter { it in normalized }
    }

    fun load(context: Context): List<String> {
        val stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY, null)
            ?.split("|")
            .orEmpty()
        return normalize(stored)
    }

    fun save(context: Context, order: List<String>) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, normalize(order).joinToString("|"))
            .apply()
        PrayerWidgetProvider.refreshAll(context)
    }

    fun move(order: List<String>, from: Int, delta: Int): List<String> {
        val result = normalize(order).toMutableList()
        val to = from + delta
        if (from !in result.indices || to !in result.indices) return result
        val item = result.removeAt(from)
        result.add(to, item)
        return result
    }
}
