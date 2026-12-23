package com.ibadet.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.appwidget.AppWidgetManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetTrackingSyncTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearTrackingState() {
        listOf("ibadet_widget_actions", "ibadet_tracking", "ibadet_feature_Ramazanlarım",
            "ibadet_counter_history", "ibadet_history").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun approvedWidgetTrackActionUpdatesNamazHatimAndOruçAppRecordsAndHistory() {
        listOf("Namazlarım", "Hatimlerim", "Oruçlarım").forEach { section ->
            val id = WidgetActionStore.enqueue(context, section, "TRACK_PLUS", "Genel")
            val action = WidgetActionStore.action(context, id)!!
            assertTrue(applyApprovedWidgetTrackingAction(context, action))
            val stored = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
                .getStringSet("completed", emptySet()).orEmpty()
            assertTrue(stored.any { it.startsWith("$section:") })
            assertEquals("ONAYLANDI", WidgetActionStore.action(context, id)?.decision)
            val session = CounterHistoryStore.session(context, section, "Genel")
            assertEquals(1, session?.currentValue)
            assertEquals(1, session?.plusTotal)
        }
    }

    @Test
    fun approvedWidgetRamadanActionsUpdateSameDaysAsAppAndRecordUndoableHistory() {
        val id = WidgetActionStore.enqueue(context, "Ramazanlarım", "RAMADAN_PLUS", "Genel")
        val action = WidgetActionStore.action(context, id)!!
        assertTrue(applyApprovedWidgetTrackingAction(context, action))

        val prefs = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
        assertEquals(setOf("1"), prefs.getStringSet("days", emptySet()))
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, id)?.decision)
        assertEquals(1, CounterHistoryStore.session(context, "Ramazanlarım", "Genel")?.plusTotal)
        assertTrue(CounterHistoryStore.history(context, "Ramazanlarım", "Genel").isNotEmpty())
        val widgetSummary = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Ramazanlarım", "Genel")
        assertTrue(widgetSummary.contains("Kayıt: 1"))
        assertTrue(widgetSummary.contains("Kayıt: 1"))
        assertTrue(AllahDhikrWidgetProvider.widgetSessionSummaryFor(context, "Ramazanlarım", "Genel")!!.contains("Oturum: 0 → 1"))

        val minusId = WidgetActionStore.enqueue(context, "Ramazanlarım", "RAMADAN_MINUS", "Genel")
        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, minusId)!!))
        assertTrue(prefs.getStringSet("days", emptySet()).orEmpty().isEmpty())
        val session = CounterHistoryStore.session(context, "Ramazanlarım", "Genel")
        assertEquals(1, session?.plusTotal)
        assertEquals(1, session?.minusTotal)
        assertTrue(AllahDhikrWidgetProvider.widgetSessionSummaryFor(context, "Ramazanlarım", "Genel")!!.contains("Bugün: +1 / −1"))
    }

    @Test
    fun prayerCategoryWidgetAndAppShareTheSameSession() {
        val id = WidgetActionStore.enqueue(context, "Namazlarım", "TRACK_PLUS", "Sabah")
        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        val session = CounterHistoryStore.session(context, "Namazlarım • Sabah", "Genel")
        assertEquals(1, session?.currentValue)
        val summary = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Namazlarım", "Sabah")
        assertTrue(summary.contains("Tamamlanan: 1"))
        assertTrue(AllahDhikrWidgetProvider.widgetSessionSummaryFor(context, "Namazlarım", "Sabah")!!.contains("Oturum: 0 → 1"))
    }

    private class RecordingContext(base: Context) : ContextWrapper(base) {
        var startedIntent: Intent? = null
        override fun startActivity(intent: Intent) { startedIntent = Intent(intent) }
    }

    @Test
    fun widgetSessionFinishUpdatesSharedSessionAndHistory() {
        val widgetId = 919
        val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
        widgetPrefs.edit().putString("widget_${widgetId}_section", "Zikirlerim")
            .putString("widget_${widgetId}_item", "Allah").commit()
        CounterHistoryStore.startSession(context, "Zikirlerim", "Allah", 12)

        val recordingContext = RecordingContext(context)
        AllahDhikrWidgetProvider().onReceive(
            recordingContext,
            Intent(context, AllahDhikrWidgetProvider::class.java)
                .setAction("com.ibadet.app.action.ALLAH_SESSION_FINISH")
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        )

        assertEquals(null, CounterHistoryStore.session(context, "Zikirlerim", "Allah"))
        assertTrue(CounterHistoryStore.history(context, "Zikirlerim", "Allah").any { it.source == "SESSION_FINISH" })
        assertTrue(recordingContext.startedIntent != null)
    }

    @Test
    fun checklistReplacementWithSameTotalStillRecordsBothMovements() {
        CounterHistoryStore.recordChange(context, "Namazlarım", "Genel", 3, 4, movement = 1)
        CounterHistoryStore.recordChange(context, "Namazlarım", "Genel", 4, 4, movement = -1)

        val session = CounterHistoryStore.session(context, "Namazlarım", "Genel")!!
        assertEquals(4, session.currentValue)
        assertEquals(1, session.plusTotal)
        assertEquals(1, session.minusTotal)
        assertEquals(2, CounterHistoryStore.history(context, "Namazlarım", "Genel").count { it.source != "SESSION_START" })
    }
    @Test
    fun approvedWidgetTrackingActionCannotBeAppliedTwice() {
        val id = WidgetActionStore.enqueue(context, "Hatimlerim", "TRACK_PLUS", "Genel")
        val action = WidgetActionStore.action(context, id)!!

        assertTrue(applyApprovedWidgetTrackingAction(context, action))
        assertTrue(!applyApprovedWidgetTrackingAction(context, action))

        val completed = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty()
        assertEquals(1, completed.count { it.startsWith("Hatimlerim:") })
        assertEquals(1, CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .count { it.source == "WIDGET" })
        assertEquals(1, CounterHistoryStore.session(context, "Hatimlerim", "Genel")?.plusTotal)
    }

    @Test
    fun rejectedWidgetTrackingActionDoesNotChangeAppDataOrCounterHistory() {
        val id = WidgetActionStore.enqueue(context, "Oruçlarım", "TRACK_PLUS", "Genel")
        WidgetActionStore.decide(context, id, "REDDEDILDI")

        assertTrue(!applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertTrue(context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty().isEmpty())
        assertTrue(CounterHistoryStore.history(context, "Oruçlarım", "Genel").isEmpty())
    }

    @Test
    fun repeatedRamadanWidgetApprovalDoesNotDuplicateDayOrHistory() {
        val id = WidgetActionStore.enqueue(context, "Ramazanlarım", "RAMADAN_PLUS", "Genel")
        val action = WidgetActionStore.action(context, id)!!

        assertTrue(applyApprovedWidgetTrackingAction(context, action))
        assertTrue(!applyApprovedWidgetTrackingAction(context, action))

        val days = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
            .getStringSet("days", emptySet()).orEmpty()
        assertEquals(setOf("1"), days)
        assertEquals(1, CounterHistoryStore.history(context, "Ramazanlarım", "Genel")
            .count { it.source == "WIDGET" })
    }

    @Test
    fun widgetMinusAtZeroIsRejectedWithoutCreatingNegativeProgress() {
        val id = WidgetActionStore.enqueue(context, "Oruçlarım", "TRACK_MINUS", "Genel")
        val action = WidgetActionStore.action(context, id)!!

        assertTrue(applyApprovedWidgetTrackingAction(context, action))
        assertEquals("REDDEDILDI", WidgetActionStore.action(context, id)?.decision)
        assertTrue(context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty().isEmpty())
        assertTrue(CounterHistoryStore.history(context, "Oruçlarım", "Genel").isEmpty())
        assertEquals(null, CounterHistoryStore.session(context, "Oruçlarım", "Genel"))
    }

    @Test
    fun hatimWidgetCannotExceed604PageLimit() {
        val completed = (1..604).map { "Hatimlerim:$it" }.toSet()
        context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE).edit()
            .putStringSet("completed", completed).commit()
        val id = WidgetActionStore.enqueue(context, "Hatimlerim", "TRACK_PLUS", "Genel")

        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertEquals("REDDEDILDI", WidgetActionStore.action(context, id)?.decision)
        assertEquals(completed, context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()))
        assertTrue(CounterHistoryStore.history(context, "Hatimlerim", "Genel").isEmpty())
    }

    @Test
    fun ramadanWidgetRejectsPlusWhenAllThirtyDaysAreAlreadyMarked() {
        val allDays = (1..30).map { it.toString() }.toSet()
        val prefs = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("days", allDays).commit()
        val id = WidgetActionStore.enqueue(context, "Ramazanlarım", "RAMADAN_PLUS", "Genel")

        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertEquals("REDDEDILDI", WidgetActionStore.action(context, id)?.decision)
        assertEquals(allDays, prefs.getStringSet("days", emptySet()))
        assertTrue(CounterHistoryStore.history(context, "Ramazanlarım", "Genel").isEmpty())
    }

    @Test
    fun ramadanWidgetRejectsMinusWhenNoDayIsMarked() {
        val prefs = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("days", emptySet()).commit()
        val id = WidgetActionStore.enqueue(context, "Ramazanlarım", "RAMADAN_MINUS", "Genel")

        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertEquals("REDDEDILDI", WidgetActionStore.action(context, id)?.decision)
        assertTrue(prefs.getStringSet("days", emptySet()).orEmpty().isEmpty())
        assertTrue(CounterHistoryStore.history(context, "Ramazanlarım", "Genel").isEmpty())
    }

    @Test
    fun rejectedWidgetActionCanBeReopenedAndApprovedOnlyOnce() {
        val id = WidgetActionStore.enqueue(context, "Hatimlerim", "TRACK_PLUS", "Genel")
        WidgetActionStore.decide(context, id, "REDDEDILDI")
        WidgetActionStore.reopen(context, id)

        assertEquals("BEKLIYOR", WidgetActionStore.action(context, id)?.decision)
        assertEquals(1, WidgetActionStore.pending(context).count { it.id == id })
        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertTrue(!applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, id)?.decision)
        assertEquals(1, context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty().count { it.startsWith("Hatimlerim:") })
        assertEquals(1, CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .count { it.source == "WIDGET" })
    }

    @Test
    fun pendingWidgetActionCannotBeReopenedBeforeADecision() {
        val id = WidgetActionStore.enqueue(context, "Oruçlarım", "TRACK_PLUS", "Genel")
        val result = runCatching { WidgetActionStore.reopen(context, id) }

        assertTrue(result.isFailure)
        assertEquals("BEKLIYOR", WidgetActionStore.action(context, id)?.decision)
        assertEquals(1, WidgetActionStore.pending(context).count { it.id == id })
    }

    @Test
    fun alreadyApprovedWidgetActionCannotBeApprovedAgain() {
        val id = WidgetActionStore.enqueue(context, "Hatimlerim", "TRACK_PLUS", "Genel")
        assertTrue(applyApprovedWidgetTrackingAction(context, WidgetActionStore.action(context, id)!!))

        val duplicateDecision = runCatching { WidgetActionStore.decide(context, id, "ONAYLANDI") }
        assertTrue(duplicateDecision.isFailure)
        assertEquals(1, context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty().count { it.startsWith("Hatimlerim:") })
        assertEquals(1, CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .count { it.source == "WIDGET" })
    }

    @Test
    fun unknownWidgetActionCannotMutateTrackingData() {
        val unknown = PendingWidgetAction(
            id = "missing-action-id", section = "Hatimlerim", operation = "TRACK_PLUS",
            item = "Genel", createdAt = 0L
        )

        assertTrue(!applyApprovedWidgetTrackingAction(context, unknown))
        assertTrue(context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            .getStringSet("completed", emptySet()).orEmpty().isEmpty())
        assertTrue(CounterHistoryStore.history(context).isEmpty())
    }

}
