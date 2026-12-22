package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetActionStoreTest {
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearWidgetActionData() {
        context.getSharedPreferences("ibadet_widget_actions", 0).edit().clear().commit()
    }

    @Test
    fun allDivineNamesAreAvailableForWidgetSelection() {
        val names = widgetAllahNameOptions()
        assertTrue(names.contains("Allah"))
        assertTrue(names.size > 99)
        assertEquals(names.size, names.distinct().size)
    }

    @Test
    fun rejectedActionIsKeptInHistoryAndDoesNotRemainPending() {
        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")

        assertEquals(1, WidgetActionStore.pending(context).size)
        WidgetActionStore.decide(context, id, "REDDEDILDI")

        assertTrue(WidgetActionStore.pending(context).isEmpty())
        val history = WidgetActionStore.history(context).single()
        assertEquals("REDDEDILDI", history.decision)
        assertTrue(history.decisionAt > 0L)
        assertTrue(WidgetActionStore.auditLog(context).any {
            it.actionId == id && it.decision == "REDDEDILDI"
        })
    }

    @Test
    fun rejectedActionCanBeReopenedForReview() {
        val id = WidgetActionStore.enqueue(context, "Namazlarım", "TRACK_PLUS", "Genel")
        WidgetActionStore.decide(context, id, "REDDEDILDI")
        WidgetActionStore.reopen(context, id)

        assertEquals(id, WidgetActionStore.pending(context).single().id)
        assertTrue(WidgetActionStore.auditLog(context).any { it.actionId == id && it.decision == "BEKLIYOR" })
    }

    @Test
    fun approvedActionStoresBeforeAndAfterValuesAndCanBeUndone() {
        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, id, "10", "11", "dhikr_Allah")

        assertTrue(WidgetActionStore.action(context, id)?.applied == true)
        assertEquals("10" to "11", WidgetActionStore.rollback(context, id))

        WidgetActionStore.decide(context, id, "GERI_ALINDI")

        assertFalse(WidgetActionStore.action(context, id)?.applied ?: true)
        assertEquals("GERI_ALINDI", WidgetActionStore.history(context).single().decision)
        assertTrue(WidgetActionStore.auditLog(context).any { it.actionId == id && it.decision == "ONAYLANDI" })
        assertTrue(WidgetActionStore.auditLog(context).any { it.actionId == id && it.decision == "GERI_ALINDI" })
    }

    @Test
    fun anActionCannotBeApprovedOrRejectedTwice() {
        val approvedId = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, approvedId, "4", "5", "dhikr_Allah")
        var duplicateApprovalBlocked = false
        try {
            WidgetActionStore.markApplied(context, approvedId, "5", "6", "dhikr_Allah")
        } catch (_: IllegalArgumentException) {
            duplicateApprovalBlocked = true
        }
        assertTrue(duplicateApprovalBlocked)
        assertEquals("5", WidgetActionStore.rollback(context, approvedId)?.second)

        val rejectedId = WidgetActionStore.enqueue(context, "Namazlarım", "TRACK_PLUS", "Genel")
        WidgetActionStore.decide(context, rejectedId, "REDDEDILDI")
        var duplicateRejectionBlocked = false
        try {
            WidgetActionStore.decide(context, rejectedId, "REDDEDILDI")
        } catch (_: IllegalArgumentException) {
            duplicateRejectionBlocked = true
        }
        assertTrue(duplicateRejectionBlocked)
        assertEquals("REDDEDILDI", WidgetActionStore.action(context, rejectedId)?.decision)
    }

    @Test
    fun undoPreservesLaterCounterChangesAndDoesNotOverwriteChangedTrackingRecord() {
        assertEquals(12, widgetCounterValueAfterUndo(13, 10, 11, "ZIKIR_PLUS"))
        assertEquals(8, widgetCounterValueAfterUndo(7, 10, 9, "COUNTER_MINUS"))
        assertEquals(10, widgetCounterValueAfterUndo(11, 10, 11, "COUNTER_PLUS"))

        assertTrue(widgetTrackValueAfterUndo(true, false, true) == false)
        assertTrue(widgetTrackValueAfterUndo(false, true, false) == true)
        assertTrue(widgetTrackValueAfterUndo(false, false, true) == null)
        assertTrue(widgetTrackValueAfterUndo(true, true, false) == null)
    }

    @Test
    fun onlyRejectedOrUndoneActionsCanBeReopened() {
        val pendingId = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        var pendingBlocked = false
        try {
            WidgetActionStore.reopen(context, pendingId)
        } catch (_: IllegalArgumentException) {
            pendingBlocked = true
        }
        assertTrue(pendingBlocked)

        val rejectedId = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.decide(context, rejectedId, "REDDEDILDI")
        WidgetActionStore.reopen(context, rejectedId)
        assertEquals("BEKLIYOR", WidgetActionStore.action(context, rejectedId)?.decision)

        val approvedId = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, approvedId, "1", "2", "dhikr_Allah")
        var approvedBlocked = false
        try {
            WidgetActionStore.reopen(context, approvedId)
        } catch (_: IllegalArgumentException) {
            approvedBlocked = true
        }
        assertTrue(approvedBlocked)
    }

    @Test
    fun undoIsRejectedForActionsThatWereNotApplied() {
        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        var blocked = false
        try {
            WidgetActionStore.decide(context, id, "GERI_ALINDI")
        } catch (_: IllegalArgumentException) {
            blocked = true
        }
        assertTrue(blocked)
        assertEquals("BEKLIYOR", WidgetActionStore.action(context, id)?.decision)
    }

    @Test
    fun pendingApprovedAndRejectedRecordsSurviveFreshContextReload() {
        val pendingId = WidgetActionStore.enqueue(context, "Hatimlerim", "TRACK_PLUS", "Hatim 1")
        val approvedId = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, approvedId, "20", "21", "dhikr_Allah")
        val rejectedId = WidgetActionStore.enqueue(context, "Namazlarım", "TRACK_PLUS", "Sabah")
        WidgetActionStore.decide(context, rejectedId, "REDDEDILDI")

        // A new Context instance simulates reopening the app and re-reading disk-backed preferences.
        val reopenedContext = context.createPackageContext(context.packageName, 0)

        val pendingAfterReload = WidgetActionStore.pending(reopenedContext)
        val historyAfterReload = WidgetActionStore.history(reopenedContext)
        assertTrue(pendingAfterReload.any { it.id == pendingId && it.decision == "BEKLIYOR" })
        assertFalse(pendingAfterReload.any { it.id == approvedId || it.id == rejectedId })
        assertEquals("ONAYLANDI", historyAfterReload.single { it.id == approvedId }.decision)
        assertTrue(historyAfterReload.single { it.id == approvedId }.applied)
        assertEquals("20" to "21", WidgetActionStore.rollback(reopenedContext, approvedId))
        assertEquals("REDDEDILDI", historyAfterReload.single { it.id == rejectedId }.decision)
        assertTrue(WidgetActionStore.auditLog(reopenedContext).any { it.actionId == approvedId && it.decision == "ONAYLANDI" })
        assertTrue(WidgetActionStore.auditLog(reopenedContext).any { it.actionId == rejectedId && it.decision == "REDDEDILDI" })
        assertTrue(WidgetActionStore.auditLog(reopenedContext).any { it.actionId == pendingId && it.decision == "BEKLIYOR" })
    }

    @Test
    fun actionCanBeReopenedAfterUndo() {
        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, id, "10", "11", "dhikr_Allah")
        WidgetActionStore.decide(context, id, "GERI_ALINDI")
        WidgetActionStore.reopen(context, id)

        assertNotNull(WidgetActionStore.pending(context).singleOrNull())
        assertFalse(WidgetActionStore.action(context, id)?.applied ?: true)
    }
}
