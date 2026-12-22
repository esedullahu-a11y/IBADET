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
    val decision: String = "BEKLIYOR",
    val decisionAt: Long = 0L,
    val applied: Boolean = false
)

data class WidgetActionDecision(
    val actionId: String,
    val decision: String,
    val timestamp: Long
)

internal fun widgetCounterValueAfterUndo(current: Int, before: Int, after: Int, operation: String): Int {
    if (current == after) return before
    return when (operation) {
        "ZIKIR_PLUS", "COUNTER_PLUS" -> (current - 1).coerceAtLeast(0)
        "ZIKIR_MINUS", "COUNTER_MINUS" -> current + 1
        else -> current
    }
}

internal fun widgetTrackValueAfterUndo(currentPresent: Boolean, beforePresent: Boolean, afterPresent: Boolean): Boolean? =
    if (currentPresent == afterPresent) beforePresent else null

object WidgetActionStore {
    private const val PREFS = "ibadet_widget_actions"
    private const val KEY_IDS = "pending_ids"
    private const val KEY_AUDIT = "decision_audit"
    private val lock = Any()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun appendDecision(
        editor: android.content.SharedPreferences.Editor,
        existingAudit: Set<String>,
        id: String,
        decision: String,
        timestamp: Long
    ) {
        val audit = existingAudit.toMutableSet()
        audit.add("$timestamp|$id|$decision")
        editor.putStringSet(KEY_AUDIT, audit.toSet())
            .putLong("action_${id}_decision_at", timestamp)
            .putString("action_${id}_decision", decision)
    }

    private fun persist(editor: android.content.SharedPreferences.Editor) {
        check(editor.commit()) { "Widget işlem kaydı diske yazılamadı." }
    }

    fun enqueue(context: Context, section: String, operation: String, item: String = ""): String =
        synchronized(lock) {
            val id = UUID.randomUUID().toString()
            val p = prefs(context)
            val ids = p.getStringSet(KEY_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            ids.add(id)
            val now = System.currentTimeMillis()
            val editor = p.edit()
                .putStringSet(KEY_IDS, ids.toSet())
                .putString("action_${id}_section", section)
                .putString("action_${id}_operation", operation)
                .putString("action_${id}_item", item)
                .putLong("action_${id}_created", now)
                .putLong("action_${id}_decision_at", 0L)
                .putString("action_${id}_decision", "BEKLIYOR")
            appendDecision(editor, p.getStringSet(KEY_AUDIT, emptySet()).orEmpty(), id, "BEKLIYOR", now)
            persist(editor)
            id
        }

    private fun readAction(context: Context, id: String): PendingWidgetAction? {
        val p = prefs(context)
        val section = p.getString("action_${id}_section", null) ?: return null
        return PendingWidgetAction(
            id = id,
            section = section,
            operation = p.getString("action_${id}_operation", "") ?: "",
            item = p.getString("action_${id}_item", "") ?: "",
            createdAt = p.getLong("action_${id}_created", 0L),
            decision = p.getString("action_${id}_decision", "BEKLIYOR") ?: "BEKLIYOR",
            decisionAt = p.getLong("action_${id}_decision_at", 0L),
            applied = p.getBoolean("action_${id}_applied", false)
        )
    }

    fun pending(context: Context): List<PendingWidgetAction> {
        val p = prefs(context)
        return p.getStringSet(KEY_IDS, emptySet()).orEmpty().mapNotNull { id ->
            readAction(context, id)?.takeIf { it.decision == "BEKLIYOR" }
        }.sortedBy { it.createdAt }
    }

    fun history(context: Context): List<PendingWidgetAction> {
        val p = prefs(context)
        return p.getStringSet(KEY_IDS, emptySet()).orEmpty().mapNotNull { readAction(context, it) }
            .sortedByDescending { it.decisionAt.takeIf { time -> time > 0L } ?: it.createdAt }
    }

    fun auditLog(context: Context): List<WidgetActionDecision> =
        prefs(context).getStringSet(KEY_AUDIT, emptySet()).orEmpty().mapNotNull { row ->
            val parts = row.split("|", limit = 3)
            if (parts.size != 3) null else WidgetActionDecision(
                actionId = parts[1],
                decision = parts[2],
                timestamp = parts[0].toLongOrNull() ?: 0L
            )
        }.sortedBy { it.timestamp }

    fun decide(context: Context, id: String, decision: String) {
        require(decision in setOf("ONAYLANDI", "REDDEDILDI", "GERI_ALINDI"))
        synchronized(lock) {
            val action = readAction(context, id) ?: error("Widget işlemi bulunamadı.")
            val p = prefs(context)
            when (decision) {
                "ONAYLANDI", "REDDEDILDI" -> require(action.decision == "BEKLIYOR") {
                    "Bu widget işlemi daha önce karara bağlanmış."
                }
                "GERI_ALINDI" -> require(action.applied && action.decision == "ONAYLANDI") {
                    "Yalnızca uygulanmış ve onaylanmış işlem geri alınabilir."
                }
            }
            val now = System.currentTimeMillis()
            val editor = p.edit()
            if (decision == "GERI_ALINDI") editor.putBoolean("action_${id}_applied", false)
            appendDecision(editor, p.getStringSet(KEY_AUDIT, emptySet()).orEmpty(), id, decision, now)
            persist(editor)
        }
    }

    fun reopen(context: Context, id: String) {
        synchronized(lock) {
            val action = readAction(context, id) ?: error("Widget işlemi bulunamadı.")
            require(action.decision == "REDDEDILDI" || action.decision == "GERI_ALINDI") {
                "Yalnızca reddedilen veya geri alınan işlem yeniden değerlendirilebilir."
            }
            require(!action.applied) { "Uygulanmış işlem önce geri alınmalıdır." }
            val p = prefs(context)
            val now = System.currentTimeMillis()
            val editor = p.edit()
            appendDecision(editor, p.getStringSet(KEY_AUDIT, emptySet()).orEmpty(), id, "BEKLIYOR", now)
            persist(editor)
        }
    }

    fun action(context: Context, id: String): PendingWidgetAction? = readAction(context, id)

    fun markApplied(context: Context, id: String, beforeValue: String, afterValue: String, recordKey: String = "") {
        synchronized(lock) {
            val p = prefs(context)
            val action = readAction(context, id) ?: error("Widget işlemi bulunamadı.")
            require(action.decision == "BEKLIYOR") { "Widget işlemi zaten karara bağlanmış." }
            val now = System.currentTimeMillis()
            val editor = p.edit()
                .putString("action_${id}_before", beforeValue)
                .putString("action_${id}_after", afterValue)
                .putString("action_${id}_record_key", recordKey)
                .putBoolean("action_${id}_applied", true)
            appendDecision(editor, p.getStringSet(KEY_AUDIT, emptySet()).orEmpty(), id, "ONAYLANDI", now)
            persist(editor)
        }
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
