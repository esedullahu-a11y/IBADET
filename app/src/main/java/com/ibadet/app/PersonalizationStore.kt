package com.ibadet.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

internal const val DEFAULT_APP_THEME = "white_green_blue"

/** Stable identifiers are never renamed: only the visible labels change. */
internal object PersonalizationStore {
    val sections = listOf(
        "Vakitler", "Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim",
        "Kur’an-ı Kerim", "Peygamberlerimiz", "Allah", "Canlı Yayın",
        "Notlarım", "Geçmişlerim", "Ramazanlarım", "Farz Namazlarımın Tesbihatları",
        "Takvimim", "Ayarlarım", "Başlık Görünümleri", "Widget İşlem Geçmişi", "Kart Tasarımı"
    )
    val counterScopes = sections + PrayerCardThemes.displayOrder.map { "Vakit: $it" }
    private fun prefs(context: Context) = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
    private fun nameKey(key: String) = "personal_label_" + key
    fun label(context: Context, key: String, fallback: String = key): String =
        prefs(context).getString(nameKey(key), null)?.takeIf { it.isNotBlank() } ?: fallback
    fun saveLabel(context: Context, key: String, text: String) {
        val cleaned = text.trim().replace(Regex("\\s+"), " ").take(64)
        val editor = prefs(context).edit()
        if (cleaned.isBlank()) editor.remove(nameKey(key)) else editor.putString(nameKey(key), cleaned)
        editor.apply()
        PrayerWidgetProvider.refreshAll(context)
        AllahDhikrWidgetProvider.refreshAll(context)
    }
    fun counterKey(section: String, item: String) = "counter:$section:$item"
    fun counterLabel(context: Context, section: String, item: String) = label(context, counterKey(section,item), if(section=="Namazlarım") prayerCatalogLabel(item) else item)
    fun scopeLabel(context: Context, section: String): String =
        if (section.startsWith("Vakit: ")) {
            val name = section.removePrefix("Vakit: ")
            PrayerCardNames.load(context, name) ?: prayerDashboardTitle(name).replace('\n', ' ')
        } else label(context, section)

    fun builtinCounterNames(context: Context, section: String): List<String> = when (section) {
        "Zikirlerim" -> (
            context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
                .getString("dhikr_names", null)?.split("\n")?.filter { it.isNotBlank() }
                ?: listOf("Allah", "Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
            ).plus("Allah").distinct()
        "Farz Namazlarımın Tesbihatları" -> listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
        "Allah" -> widgetAllahNameOptions()
        "Namazlarım", "Oruçlarım", "Hatimlerim", "Ramazanlarım" -> listOf("Genel")
        else -> emptyList()
    }
    private const val COUNTERS = "personal_counters_json"
    data class Counter(val id: String, val section: String, val name: String, val value: Int, val target: Int)
    @Synchronized fun counters(context: Context): List<Counter> {
        val raw = prefs(context).getString(COUNTERS, "[]") ?: "[]"
        val array = JSONArray(raw)
        return (0 until array.length()).map { index ->
            val row = array.getJSONObject(index)
            Counter(row.getString("id"),row.getString("section"), row.getString("name"),
                row.getInt("value").coerceAtLeast(0),row.getInt("target").coerceAtLeast(0))
        }
    }
    private fun write(context: Context, counters: List<Counter>) {
        val array = JSONArray()
        counters.forEach { c ->
            array.put(JSONObject().put("id", c.id).put("section", c.section).put("name", c.name).put("value",c.value).put("target",c.target))
        }
        check(prefs(context).edit().putString(COUNTERS, array.toString()).commit())
    }
    @Synchronized fun add(context: Context, section: String, name: String, target: Int, value: Int = 0): Counter {
        require(section in counterScopes)
        val clean = name.trim().take(64)
        require(clean.isNotBlank())
        val row = Counter(UUID.randomUUID().toString(),section,clean,value.coerceAtLeast(0),target.coerceAtLeast(0))
        write(context, counters(context) + row)
        return row
    }
    @Synchronized fun edit(context: Context, id: String, name: String, target: Int, value: Int) {
        val clean = name.trim().take(64)
        require(clean.isNotBlank())
        write(context, counters(context).map { if (it.id == id) it.copy(name = clean,target = target.coerceAtLeast(0),value = value.coerceAtLeast(0)) else it })
    }
    @Synchronized fun adjust(context: Context, id: String, delta: Int) {
        write(context, counters(context).map { if (it.id == id) it.copy(value = (it.value.toLong() + delta).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()) else it })
    }
    @Synchronized fun remove(context: Context, id: String) = write(context,counters(context).filterNot { it.id == id })
}
