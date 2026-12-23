package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterHistoryStoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearHistory() {
        context.getSharedPreferences("ibadet_counter_history", 0).edit().clear().commit()
    }

    @Test
    fun sessionPersistsAcrossDaysAndTracksPlusMinusSeparately() {
        val firstDay = 1_800_000_000_000L
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allahu Ekber", 150, 160, timestamp = firstDay)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allahu Ekber", 160, 158, timestamp = firstDay + 86_400_000L)

        val session = CounterHistoryStore.session(context, "Zikirlerim", "Allahu Ekber")
        assertNotNull(session)
        assertEquals(150, session!!.startValue)
        assertEquals(158, session.currentValue)
        assertEquals(10, session.plusTotal)
        assertEquals(2, session.minusTotal)
        assertEquals(2, CounterHistoryStore.history(context, "Zikirlerim", "Allahu Ekber").count { it.source != "SESSION_START" })
    }

    @Test
    fun finishingSessionAndStartingAgainCreatesFreshBaseline() {
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Genel", 20, 21)
        assertTrue(CounterHistoryStore.finishSession(context, "Hatimlerim", "Genel"))
        assertNull(CounterHistoryStore.session(context, "Hatimlerim", "Genel"))

        val next = CounterHistoryStore.startSession(context, "Hatimlerim", "Genel", 21)
        assertEquals(21, next.startValue)
        assertEquals(0, next.plusTotal)
        assertEquals(0, next.minusTotal)
        assertTrue(next.active)
        val lifecycle = CounterHistoryStore.history(context, "Hatimlerim", "Genel")
        assertTrue(lifecycle.any { it.source == "SESSION_START" })
        assertTrue(lifecycle.any { it.source == "SESSION_FINISH" })
    }

    @Test
    fun historyCanBeFilteredByDayAndTotals() {
        val day = 1_800_000_000_000L
        CounterHistoryStore.recordChange(context, "Namazlarım", "Genel", 4, 5, timestamp = day)
        CounterHistoryStore.recordChange(context, "Namazlarım", "Genel", 5, 3, timestamp = day + 1_000L)
        CounterHistoryStore.recordChange(context, "Namazlarım", "Genel", 3, 4, timestamp = day + 86_400_000L)

        val totals = CounterHistoryStore.dailyTotals(context, "Namazlarım", "Genel", day, day + 86_400_000L)
        assertEquals(1, totals.first)
        assertEquals(2, totals.second)
        assertEquals(2, CounterHistoryStore.history(context, from = day, until = day + 86_400_000L).count { it.source != "SESSION_START" })
    }
}
