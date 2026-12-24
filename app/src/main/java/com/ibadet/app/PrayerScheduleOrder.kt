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
        "İMSAK", "SABAH", "GÜNEŞ KERAHATİ", "İŞRAK",
        "ÖĞLEN ÖNCESİ KERAHATİ", "ÖĞLEN", "İKİNDİ",
        "AKŞAM ÖNCESİ KERAHATİ", "AKŞAM", "EVVABİN",
        "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD",
        "SEHER", "SAHUR", "İFTAR"
    )

    const val DASHBOARD_KEY = "dashboard_prayer_order"
    fun normalizeDashboard(order: List<String>): List<String> =
        order.filter { it in PrayerCardThemes.displayOrder }.distinct() + PrayerCardThemes.displayOrder.filter { it !in order }
    fun loadDashboard(context: Context): List<String> = normalizeDashboard(
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(DASHBOARD_KEY, "").orEmpty().split("|")
    )
    fun saveDashboard(context: Context, order: List<String>) {
        val fixed = normalizeDashboard(order)
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(DASHBOARD_KEY, fixed.joinToString("|")).apply()
        save(context, fixed + load(context).filter { it !in fixed })
    }
    fun moveDashboard(order: List<String>, from: Int, delta: Int): List<String> =
        HomeOrganization.move(normalizeDashboard(order), from, delta)

    fun normalize(order: List<String>): List<String> =
        (order.filter { it in defaultOrder }.distinct() + defaultOrder.filter { it !in order })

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
