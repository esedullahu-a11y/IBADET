package com.ibadet.app

import android.content.Context

/**
 * Applies approved checklist and Ramadan widget operations to the exact stores
 * used by the app screens. Every change is written to the shared history log.
 */
internal fun applyApprovedWidgetTrackingAction(context: Context, action: PendingWidgetAction): Boolean {
    if (WidgetActionStore.action(context, action.id)?.decision != "BEKLIYOR") return false

    if (action.operation == "RAMADAN_PLUS" || action.operation == "RAMADAN_MINUS") {
        val prefs = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
        val days = prefs.getStringSet("days", emptySet()).orEmpty().toMutableSet()
        val number = if (action.operation == "RAMADAN_PLUS") {
            (1..30).firstOrNull { it.toString() !in days }
        } else {
            days.mapNotNull { it.toIntOrNull() }.maxOrNull()
        }
        if (number == null) {
            WidgetActionStore.decide(context, action.id, "REDDEDILDI")
            return true
        }
        val dayKey = number.toString()
        val wasPresent = dayKey in days
        if (action.operation == "RAMADAN_PLUS") days.add(dayKey) else days.remove(dayKey)
        check(prefs.edit().putStringSet("days", days.toSet()).commit())
        WidgetActionStore.markApplied(
            context, action.id,
            if (wasPresent) "PRESENT" else "ABSENT",
            if (dayKey in days) "PRESENT" else "ABSENT",
            "day:$dayKey"
        )
        val after = days.size
        val before = if (dayKey in days) after - 1 else after + 1
        CounterHistoryStore.recordChange(
            context, "Ramazanlarım", "Genel", before, after, source = "WIDGET",
            movement = if (dayKey in days) 1 else -1
        )
        AllahDhikrWidgetProvider.refreshAll(context)
        return true
    }

    if (action.operation != "TRACK_PLUS" && action.operation != "TRACK_MINUS") return false

    val sectionKey = when (action.section) {
        "Namazlarım" -> if (action.item == "Genel" || action.item.isBlank()) "Namazlarım" else "Namazlarım • ${action.item}"
        "Hatimlerim" -> HatimProgress.activeKey(context)
        else -> action.section
    }
    val prefs = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
    val current = prefs.getStringSet("completed", emptySet()).orEmpty().toMutableSet()
    val existingNumbers = current.mapNotNull { entry ->
        if (entry.startsWith("$sectionKey:")) entry.substringAfterLast(":").toIntOrNull() else null
    }
    val number = if (action.operation == "TRACK_PLUS") {
        val limit = if (action.section == "Hatimlerim") HatimProgress.total(sectionKey==HatimProgress.TURKEY) else 100000
        (1..limit).firstOrNull { "$sectionKey:$it" !in current }
    } else existingNumbers.maxOrNull()
    if (number == null) {
        WidgetActionStore.decide(context, action.id, "REDDEDILDI")
        return true
    }
    val recordKey = "$sectionKey:$number"
    val wasPresent = recordKey in current
    if (action.operation == "TRACK_PLUS") current.add(recordKey) else current.remove(recordKey)
    check(prefs.edit().putStringSet("completed", current.toSet()).commit())
    WidgetActionStore.markApplied(
        context, action.id,
        if (wasPresent) "PRESENT" else "ABSENT",
        if (recordKey in current) "PRESENT" else "ABSENT",
        recordKey
    )
    val historyPrefs = context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE)
    val history = historyPrefs.getStringSet("entries", emptySet()).orEmpty().toMutableSet()
    val label = if (recordKey in current) "Tamamlandı" else "İşaret kaldırıldı"
    history.add("${System.currentTimeMillis()}|$sectionKey • $number • $label")
    historyPrefs.edit().putStringSet("entries", history.toSet()).commit()
    val after = current.count { it.startsWith("$sectionKey:") }
    val before = if (recordKey in current) after - 1 else after + 1
    CounterHistoryStore.recordChange(
        context, sectionKey, "Genel", before, after, source = "WIDGET",
        movement = if (recordKey in current) 1 else -1
    )
    if (action.section == "Hatimlerim" && action.operation == "TRACK_PLUS") HatimProgress.setLast(context,sectionKey,number)
    AllahDhikrWidgetProvider.refreshAll(context)
    return true
}
