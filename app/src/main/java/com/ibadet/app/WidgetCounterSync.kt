package com.ibadet.app

import android.content.Context

/**
 * Applies an explicitly approved widget counter action to the same preferences
 * used by the app screens, then refreshes every universal widget instance.
 */
internal fun applyApprovedWidgetCounterAction(
    context: Context,
    action: PendingWidgetAction
): Boolean {
    if (WidgetActionStore.action(context, action.id)?.decision != "BEKLIYOR") return false

    val target = when (action.operation) {
        "ZIKIR_PLUS", "ZIKIR_MINUS" ->
            context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE) to
                ("dhikr_" + action.item)
        "COUNTER_PLUS", "COUNTER_MINUS" ->
            context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", Context.MODE_PRIVATE) to
                ("counter_" + action.item)
        else -> return false
    }
    val (prefs, key) = target
    val isDhikr = action.operation.startsWith("ZIKIR_")
    val before = prefs.getInt(key, if (isDhikr) ALLAH_DHIKR_BASELINE else 0)
    val increment = action.operation.endsWith("_PLUS")
    val after = if (increment) before + 1 else (before - 1).coerceAtLeast(0)

    check(prefs.edit().putInt(key, after).commit()) {
        "Widget sayacı uygulama verisine kaydedilemedi."
    }
    WidgetActionStore.markApplied(context, action.id, before.toString(), after.toString(), key)
    val section = if (action.operation.startsWith("ZIKIR_")) "Zikirlerim" else "Farz Namazlarımın Tesbihatları"
    CounterHistoryStore.recordChange(context, section, action.item, before, after, source = "WIDGET")
    AllahDhikrWidgetProvider.refreshAll(context)
    return true
}
