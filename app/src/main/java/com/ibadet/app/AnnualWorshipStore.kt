package com.ibadet.app

import android.content.Context

internal data class AnnualTrack(
    val id: String,
    val label: String,
    val category: String? = null,
    val scope: Set<String>? = null
) {
    fun includes(year: Int) = scope == null || year.toString() in scope
}

/** Shares the existing year and daily keys with the original tracking screens. */
internal class AnnualWorshipStore(private val context: Context, val section: String) {
    val fasting = section == "Oruçlarım"
    val prefs = context.getSharedPreferences(
        if (fasting) "ibadet_fasting_years" else "ibadet_dhikr_years", Context.MODE_PRIVATE
    )
    val categories = if (fasting) listOf("RAMAZAN", "KAZA", "NAFİLE")
        else listOf("TESBİH", "SALAVAT", "İSTİĞFAR", "DİĞER")

    fun years() = ((1995..2030).toList() + prefs.getStringSet("extra", null).orEmpty()
        .mapNotNull { it.toIntOrNull() }).distinct().sorted()

    fun addYear(year: Int): Boolean {
        if (year !in 1..9999 || year in years()) return false
        val extra = prefs.getStringSet("extra", null).orEmpty()
        prefs.edit().putStringSet("extra", extra + year.toString()).apply()
        return true
    }

    private fun entries() = prefs.getStringSet("annual_entries", null).orEmpty()

    fun tracks(): List<AnnualTrack> {
        val existing = if (fasting) listOf(AnnualTrack("", "YILLIK ORUÇLARIM")) else {
            PersonalizationStore.builtinCounterNames(context, section).map { name ->
                AnnualTrack(name, PersonalizationStore.counterLabel(context, section, name))
            } + PersonalizationStore.counters(context).filter { it.section == section }.map {
                AnnualTrack("custom:" + it.id, it.name)
            }
        }
        val added = entries().sorted().map { name ->
            AnnualTrack("annual:$name", name, prefs.getString("category:$name", null),
                prefs.getStringSet("scope:$name", null))
        }
        return existing + added.sortedBy { categories.indexOf(it.category.orEmpty()) }
    }

    fun addEntry(input: String, group: Int, years: Set<Int>?): Boolean {
        val name = input.trim()
        if (name.isEmpty() || group !in categories.indices) return false
        if (years != null && (years.isEmpty() || !this.years().containsAll(years))) return false
        val label = upperTr(name)
        if (fasting && label in listOf("RAMAZAN ORUÇLARIM", "ÖZEL SAYAÇLAR")) return false
        val existing = tracks().firstOrNull { upperTr(it.label) == label }
        val category = categories[group]
        if (existing != null && (existing.category != category || existing.scope == null)) return false
        val key = existing?.label ?: name
        val editor = prefs.edit().putStringSet("annual_entries", entries() + key)
            .putString("category:$key", category)
        if (years == null) {
            editor.remove("scope:$key")
        } else {
            val combined = existing?.scope.orEmpty() + years.map(Int::toString)
            if (combined == existing?.scope) return false
            editor.putStringSet("scope:$key", combined)
        }
        editor.apply()
        return true
    }

    fun monthKey(id: String, year: Int, month: Int): String {
        val key = annualMonthKey(year, month)
        return when {
            !fasting -> "dhikr:$id:$key"
            id.isEmpty() -> key
            else -> "fast:$id:$key"
        }
    }

    fun monthDone(id: String, year: Int, month: Int): Boolean {
        val days = 1..annualDayCount(fasting)
        if (fasting) {
            val marks = prefs.getStringSet(monthKey(id, year, month), null).orEmpty()
            return days.all { it.toString() in marks }
        }
        return days.all { day ->
            val marks = prefs.getStringSet(dhikrDayKey(id, year, month, day), null).orEmpty()
            marks.size >= 100 && normalizeDhikrDayMarks(marks).size == 100
        }
    }

    fun trackDone(id: String, year: Int) = (0..11).all { monthDone(id, year, it) }

    fun yearDone(year: Int): Boolean {
        val active = tracks().filter { it.includes(year) }
        return active.isNotEmpty() && active.all { trackDone(it.id, year) }
    }
}
