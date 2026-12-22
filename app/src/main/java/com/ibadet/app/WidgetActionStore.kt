package com.ibadet.app

import android.content.Context
import java.util.UUID

/**
 * Widget changes are staged here. They never alter the app's source data until
 * the user explicitly approves them in MainActivity.
 */
data class PendingWidgetAction(
    val id: String,
    val section: String,
    val operation: String,
    val item: String,
    val createdAt: Long,
    val decision: String = "BEKLIYOR"
)

object WidgetActionStore {
    private const val PREFS = "ibadet_widget_actions"
    private const val KEY_IDS = "pending_ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enqueue(context: Context, section: String, operation: String, item: String = ""): String {
        val id = UUID.randomUUID().toString()
        val p = prefs(context)
        val ids = p.getStringSet(KEY_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        ids.add(id)
        p.edit()
            .putStringSet(KEY_IDS, ids)
            .putString("action_${id}_section", section)
            .putString("action_${id}_operation", operation)
            .putString("action_${id}_item", item)
            .putLong("action_${id}_created", System.currentTimeMillis())
            .putString("action_${id}_decision", "BEKLIYOR")
            .apply()
        return id
    }

    fun pending(context: Context): List<PendingWidgetAction> {
        val p = prefs(context)
        return p.getStringSet(KEY_IDS, emptySet()).orEmpty().mapNotNull { id ->
            val decision = p.getString("action_${id}_decision", "BEKLIYOR") ?: "BEKLIYOR"
            if (decision != "BEKLIYOR") null else PendingWidgetAction(
                id = id,
                section = p.getString("action_${id}_section", "") ?: "",
                operation = p.getString("action_${id}_operation", "") ?: "",
                item = p.getString("action_${id}_item", "") ?: "",
                createdAt = p.getLong("action_${id}_created", 0L),
                decision = decision
            )
        }.sortedBy { it.createdAt }
    }

    fun history(context: Context): List<PendingWidgetAction> {
        val p = prefs(context)
        return p.getStringSet(KEY_IDS, emptySet()).orEmpty().mapNotNull { id ->
            val section = p.getString("action_${id}_section", null) ?: return@mapNotNull null
            PendingWidgetAction(
                id = id,
                section = section,
                operation = p.getString("action_${id}_operation", "") ?: "",
                item = p.getString("action_${id}_item", "") ?: "",
                createdAt = p.getLong("action_${id}_created", 0L),
                decision = p.getString("action_${id}_decision", "BEKLIYOR") ?: "BEKLIYOR"
            )
        }.sortedByDescending { it.createdAt }
    }

    fun decide(context: Context, id: String, decision: String) {
        require(decision in setOf("ONAYLANDI", "REDDEDILDI", "GERI_ALINDI"))
        prefs(context).edit().putString("action_${id}_decision", decision).apply()
    }

    fun reopen(context: Context, id: String) {
        prefs(context).edit()
            .putBoolean("action_${id}_applied", false)
            .putString("action_${id}_decision", "BEKLIYOR")
            .apply()
    }

    fun action(context: Context, id: String): PendingWidgetAction? {
        val p = prefs(context)
        val section = p.getString("action_${id}_section", null) ?: return null
        return PendingWidgetAction(
            id, section,
            p.getString("action_${id}_operation", "") ?: "",
            p.getString("action_${id}_item", "") ?: "",
            p.getLong("action_${id}_created", 0L),
            p.getString("action_${id}_decision", "BEKLIYOR") ?: "BEKLIYOR"
        )
    }

    fun markApplied(context: Context, id: String, beforeValue: String, afterValue: String, recordKey: String = "") {
        prefs(context).edit()
            .putString("action_${id}_before", beforeValue)
            .putString("action_${id}_after", afterValue)
            .putString("action_${id}_record_key", recordKey)
            .putBoolean("action_${id}_applied", true)
            .putString("action_${id}_decision", "ONAYLANDI")
            .apply()
    }

    fun recordKey(context: Context, id: String): String =
        prefs(context).getString("action_${id}_record_key", "") ?: ""

    fun rollback(context: Context, id: String): Pair<String, String>? {
        val p = prefs(context)
        if (!p.getBoolean("action_${id}_applied", false)) return null
        val before = p.getString("action_${id}_before", null) ?: return null
        val after = p.getString("action_${id}_after", null) ?: return null
        return before to after
    }
}
