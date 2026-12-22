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
    fun actionCanBeReopenedAfterUndo() {
        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", "Allah")
        WidgetActionStore.markApplied(context, id, "10", "11", "dhikr_Allah")
        WidgetActionStore.decide(context, id, "GERI_ALINDI")
        WidgetActionStore.reopen(context, id)

        assertNotNull(WidgetActionStore.pending(context).singleOrNull())
        assertFalse(WidgetActionStore.action(context, id)?.applied ?: true)
    }
}
