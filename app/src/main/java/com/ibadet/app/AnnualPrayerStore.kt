package com.ibadet.app

import android.content.Context

internal val prayerMonths = listOf("OCAK","ŞUBAT","MART","NİSAN","MAYIS","HAZİRAN","TEMMUZ","AĞUSTOS","EYLÜL","EKİM","KASIM","ARALIK")
private const val prayerAnnualPrefs = "ibadet_prayer_yearly"
internal fun prayerAnnualKey(prayer:String,year:Int,month:Int) = "done:$prayer:$year:$month"
internal const val TESBIHAT_SECTION = "Farz Namazlarımın Tesbihatları"
internal const val TESBIHAT_SETTINGS = "FARZ NAMAZLARIMIN TESBİHATLARI AYARLARI"

internal fun prayerAnnualYears(context: Context) = AnnualPrayerStore(context).years()
internal fun prayerAnnualMarks(context: Context, prayer: String, year: Int, month: Int) =
    AnnualPrayerStore(context).marks(prayer, year, month)

internal data class AnnualPrayerGroup(val title: String, val names: List<String>)

internal fun prayerAnnualNames(context: Context) =
    AnnualPrayerStore(context).groups(null).flatMap { it.names }.distinct()

internal class AnnualPrayerStore(context: Context, private val tesbihat: Boolean = false) {
    // Legacy undated counters use counter_* and tesbihat_marks_* in this same backed-up file.
    private val prefs = context.getSharedPreferences(
        if (tesbihat) "ibadet_feature_$TESBIHAT_SECTION" else prayerAnnualPrefs, Context.MODE_PRIVATE
    )
    private val catalog = if (tesbihat) {
        PersonalizationStore.builtinCounterNames(context, TESBIHAT_SECTION).map {
            AnnualPrayerGroup(upperTr(it), listOf(upperTr(it)))
        }
    } else prayerCatalogGroups(widgetPrayerCategories).map { (title, names) ->
        AnnualPrayerGroup(title, names.map(::prayerCatalogLabel))
    }

    fun years() = ((1995..2030).toList() + prefs.getStringSet("extra_years", null).orEmpty()
        .mapNotNull { it.toIntOrNull() }).distinct().sorted()

    fun marks(prayer: String, year: Int, month: Int): Set<Int> =
        prefs.getStringSet(prayerAnnualKey(prayer, year, month), null).orEmpty()
            .mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 1..30 } }.toSet()

    private fun customNames() = prefs.getStringSet("custom_prayers", emptySet()).orEmpty()

    // A missing scope is the old, global format. An empty scope never means all years.
    fun groups(year: Int?): List<AnnualPrayerGroup> {
        val extras = customNames().filter { name ->
            year == null || prefs.getStringSet("scope:$name", null)?.contains(year.toString()) != false
        }.groupBy { name -> prefs.getInt("group:$name", catalog.lastIndex) }
        return catalog.mapIndexed { index, group ->
            group.copy(names = (group.names + extras[index].orEmpty().sorted()).distinct())
        }
    }

    fun addYear(year: Int): Boolean {
        if (year !in 2031..9999 || year in years()) return false
        val extra = prefs.getStringSet("extra_years", emptySet()).orEmpty()
        prefs.edit().putStringSet("extra_years", extra + year.toString()).apply()
        return true
    }

    fun addPrayer(input: String, group: Int, years: Set<Int>?): Boolean {
        if (input.isBlank() || group !in catalog.indices) return false
        val name = if (tesbihat) catalog[group].title + " • " + input.trim() else input.trim()
        if (years != null && (years.isEmpty() || !this.years().containsAll(years))) return false
        if (catalog.any { g -> g.names.any { upperTr(it) == upperTr(name) } }) return false
        val custom = customNames()
        val existing = custom.firstOrNull { upperTr(it) == upperTr(name) }
        val key = existing ?: name
        val previous = prefs.getStringSet("scope:$key", null)
        if (existing != null && (previous == null || prefs.getInt("group:$key", catalog.lastIndex) != group)) return false
        val editor = prefs.edit().putStringSet("custom_prayers", custom + key).putInt("group:$key", group)
        if (years == null) {
            editor.remove("scope:$key")
        } else {
            val scope = previous.orEmpty() + years.map(Int::toString)
            if (scope == previous) return false
            editor.putStringSet("scope:$key", scope)
        }
        editor.apply()
        return true
    }

    fun saveMarks(name: String, year: Int, month: Int, marks: Set<Int>) {
        prefs.edit().putStringSet(prayerAnnualKey(name, year, month), marks.map(Int::toString).toSet()).apply()
    }

    fun monthDone(name: String, year: Int, month: Int) =
        marks(name, year, month).size == 30

    fun prayerDone(name: String, year: Int) = prayerMonths.indices.all { monthDone(name, year, it) }

    fun groupDone(group: AnnualPrayerGroup, year: Int) =
        group.names.isNotEmpty() && group.names.all { prayerDone(it, year) }

    fun yearDone(year: Int) = groups(year).all { groupDone(it, year) }
}
