package com.ibadet.app

import android.content.Context
import java.util.Base64

/**
 * Shared, append-only activity log and resumable sessions for every tracked item.
 * Sessions survive date changes and app/widget restarts until explicitly finished.
 */
data class CounterSessionSnapshot(
    val section: String,
    val item: String,
    val startedAt: Long,
    val startValue: Int,
    val currentValue: Int,
    val plusTotal: Int,
    val minusTotal: Int,
    val active: Boolean
)

data class CounterVisitSnapshot(
    val previousVisitCount: Int,
    val currentVisitCount: Int,
    val visitNumber: Int
)

data class CounterHistoryEntry(
    val timestamp: Long,
    val section: String,
    val item: String,
    val before: Int,
    val after: Int,
    val delta: Int,
    val source: String,
    val sessionId: String
)

object CounterHistoryStore {
    private const val PREFS = "ibadet_counter_history"
    private const val ENTRIES = "entries"
    private const val SESSION_PREFIX = "session_"
    private const val VISIT_PREFIX = "visit_"
    private val lock = Any()

    private fun key(section: String, item: String) =
        java.util.UUID.nameUUIDFromBytes("$section\u0000$item".toByteArray()).toString()

    private fun enc(value: String) = Base64.getUrlEncoder().withoutPadding()
        .encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun dec(value: String) = runCatching {
        String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
    }.getOrDefault("")

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun decodeEntry(raw: String): CounterHistoryEntry? {
        val p = raw.split("|")
        if (p.size != 10) return null
        return runCatching {
            CounterHistoryEntry(p[0].toLong(), dec(p[1]), dec(p[2]), p[3].toInt(),
                p[4].toInt(), p[5].toInt(), dec(p[6]), p[7])
        }.getOrNull()
    }

    private fun sessionSnapshot(p: android.content.SharedPreferences, section: String, item: String): CounterSessionSnapshot? {
        val id = key(section, item)
        if (!p.getBoolean(SESSION_PREFIX + id + "_active", false)) return null
        return CounterSessionSnapshot(
            section, item,
            p.getLong(SESSION_PREFIX + id + "_started", 0L),
            p.getInt(SESSION_PREFIX + id + "_start", 0),
            p.getInt(SESSION_PREFIX + id + "_current", 0),
            p.getInt(SESSION_PREFIX + id + "_plus", 0),
            p.getInt(SESSION_PREFIX + id + "_minus", 0),
            true
        )
    }

    private fun sessionEventEntry(
        snapshot: CounterSessionSnapshot, source: String, sessionId: String,
        timestamp: Long = System.currentTimeMillis()
    ): String = listOf(
        timestamp.toString(), enc(snapshot.section), enc(snapshot.item),
        snapshot.currentValue.toString(), snapshot.currentValue.toString(), "0",
        enc(source), sessionId, "v1", java.util.UUID.randomUUID().toString()
    ).joinToString("|")

    /**
     * Starts a new visit for one tracked counter. If the previous visit was left open
     * (for example because Android killed the app), its count is safely archived first.
     * Overall counter values are never reset by starting a visit.
     */
    fun beginVisit(context: Context, section: String, item: String): CounterVisitSnapshot {
        synchronized(lock) {
            val p = prefs(context)
            val prefix = VISIT_PREFIX + key(section, item)
            val wasActive = p.getBoolean(prefix + "_active", false)
            val previous = if (wasActive) p.getInt(prefix + "_current", 0)
                else p.getInt(prefix + "_previous", 0)
            val visitNumber = p.getInt(prefix + "_number", 0) + 1
            val saved = p.edit()
                .putInt(prefix + "_previous", previous)
                .putInt(prefix + "_current", 0)
                .putInt(prefix + "_number", visitNumber)
                .putBoolean(prefix + "_active", true)
                .commit()
            check(saved) { "Ziyaret geçmişi diske kaydedilemedi." }
            return CounterVisitSnapshot(previous, 0, visitNumber)
        }
    }

    /** Returns the persisted previous and current visit counts for a counter. */
    fun visit(context: Context, section: String, item: String): CounterVisitSnapshot {
        val p = prefs(context)
        val prefix = VISIT_PREFIX + key(section, item)
        return CounterVisitSnapshot(
            p.getInt(prefix + "_previous", 0),
            p.getInt(prefix + "_current", 0),
            p.getInt(prefix + "_number", 0)
        )
    }

    /** Records one or more spoken/manual counter movements in the current visit. */
    fun recordVisitChange(context: Context, section: String, item: String, delta: Int) {
        if (delta == 0) return
        synchronized(lock) {
            val p = prefs(context)
            val prefix = VISIT_PREFIX + key(section, item)
            if (!p.getBoolean(prefix + "_active", false)) {
                val started = p.edit().putBoolean(prefix + "_active", true)
                    .putInt(prefix + "_number", p.getInt(prefix + "_number", 0) + 1)
                    .commit()
                check(started) { "Ziyaret başlatılamadı." }
            }
            val next = (p.getInt(prefix + "_current", 0) + delta).coerceAtLeast(0)
            check(p.edit().putInt(prefix + "_current", next).commit()) {
                "Ziyaret sayacı diske kaydedilemedi."
            }
        }
    }

    /** Records movement, session creation, and their history markers in one disk commit. */
    fun recordChange(
        context: Context, section: String, item: String, before: Int, after: Int,
        source: String = "APP", timestamp: Long = System.currentTimeMillis(),
        movement: Int? = null
    ) {
        if (before == after && movement == null) return
        synchronized(lock) {
            val p = prefs(context)
            val id = key(section, item)
            val prefix = SESSION_PREFIX + id
            val active = p.getBoolean(prefix + "_active", false)
            val sessionId = if (active) p.getString(prefix + "_id", null) ?: java.util.UUID.randomUUID().toString()
                else java.util.UUID.randomUUID().toString()
            val start = if (active) p.getInt(prefix + "_start", before) else before
            val plus = if (active) p.getInt(prefix + "_plus", 0) else 0
            val minus = if (active) p.getInt(prefix + "_minus", 0) else 0
            val delta = movement ?: (after - before)
            val nextPlus = if (source == "RESET") plus else plus + delta.coerceAtLeast(0)
            val nextMinus = if (source == "RESET") minus else minus + (-delta).coerceAtLeast(0)
            val entry = listOf(timestamp.toString(), enc(section), enc(item), before.toString(),
                after.toString(), delta.toString(), enc(source), sessionId, "v1", java.util.UUID.randomUUID().toString()).joinToString("|")
            val all = p.getStringSet(ENTRIES, emptySet()).orEmpty().toMutableSet()
            all.add(entry)
            if (!active) {
                val newSnapshot = CounterSessionSnapshot(
                    section, item, timestamp, start, after, nextPlus, nextMinus, true
                )
                all.add(sessionEventEntry(newSnapshot, "SESSION_START", sessionId, timestamp))
            }
            val visitPrefix = VISIT_PREFIX + id
            val visitActive = p.getBoolean(visitPrefix + "_active", false)
            val visitCurrent = p.getInt(visitPrefix + "_current", 0)
            val editor = p.edit()
                .putStringSet(ENTRIES, all)
                .putBoolean(prefix + "_active", true)
                .putString(prefix + "_id", sessionId)
                .putLong(prefix + "_started", if (active) p.getLong(prefix + "_started", timestamp) else timestamp)
                .putInt(prefix + "_start", start)
                .putInt(prefix + "_current", after)
                .putInt(prefix + "_plus", nextPlus)
                .putInt(prefix + "_minus", nextMinus)
            if (!visitActive) {
                editor.putBoolean(visitPrefix + "_active", true)
                    .putInt(visitPrefix + "_number", p.getInt(visitPrefix + "_number", 0) + 1)
            }
            editor.putInt(visitPrefix + "_current", (visitCurrent + delta).coerceAtLeast(0))
            val saved = editor.commit()
            check(saved) { "Sayaç geçmişi ve oturum diske kaydedilemedi." }
        }
    }

    fun session(context: Context, section: String, item: String): CounterSessionSnapshot? =
        sessionSnapshot(prefs(context), section, item)

    fun finishSession(context: Context, section: String, item: String): Boolean {
        synchronized(lock) {
            val p = prefs(context)
            val prefix = SESSION_PREFIX + key(section, item)
            if (!p.getBoolean(prefix + "_active", false)) return false
            val snapshot = sessionSnapshot(p, section, item) ?: return false
            val sessionId = p.getString(prefix + "_id", "") ?: ""
            val all = p.getStringSet(ENTRIES, emptySet()).orEmpty().toMutableSet()
            all.add(sessionEventEntry(snapshot, "SESSION_FINISH", sessionId))
            return p.edit().putBoolean(prefix + "_active", false)
                .putStringSet(ENTRIES, all).commit()
        }
    }

    /** Resumes a finished item as a new session, using its current stored value. */
    fun startSession(context: Context, section: String, item: String, currentValue: Int): CounterSessionSnapshot {
        synchronized(lock) {
            val p = prefs(context)
            val prefix = SESSION_PREFIX + key(section, item)
            if (p.getBoolean(prefix + "_active", false)) return sessionSnapshot(p, section, item)!!
            val now = System.currentTimeMillis()
            val sessionId = java.util.UUID.randomUUID().toString()
            val snapshot = CounterSessionSnapshot(
                section, item, now, currentValue, currentValue, 0, 0, true
            )
            val all = p.getStringSet(ENTRIES, emptySet()).orEmpty().toMutableSet()
            all.add(sessionEventEntry(snapshot, "SESSION_START", sessionId, now))
            val saved = p.edit().putBoolean(prefix + "_active", true)
                .putString(prefix + "_id", sessionId)
                .putLong(prefix + "_started", now).putInt(prefix + "_start", currentValue)
                .putInt(prefix + "_current", currentValue).putInt(prefix + "_plus", 0)
                .putInt(prefix + "_minus", 0).putStringSet(ENTRIES, all).commit()
            check(saved) { "Oturum diske kaydedilemedi." }
            return snapshot
        }
    }

    fun history(context: Context, section: String? = null, item: String? = null, from: Long = Long.MIN_VALUE, until: Long = Long.MAX_VALUE): List<CounterHistoryEntry> =
        prefs(context).getStringSet(ENTRIES, emptySet()).orEmpty().mapNotNull(::decodeEntry)
            .filter { (section == null || it.section == section) && (item == null || it.item == item) &&
                it.timestamp >= from && it.timestamp < until }
            .sortedByDescending { it.timestamp }

    fun dailyTotals(context: Context, section: String, item: String, dayStart: Long, nextDayStart: Long): Pair<Int, Int> {
        val entries = history(context, section, item, dayStart, nextDayStart)
        val movements = entries.filter { it.source != "RESET" }
        return movements.sumOf { it.delta.coerceAtLeast(0) } to movements.sumOf { (-it.delta).coerceAtLeast(0) }
    }
}
