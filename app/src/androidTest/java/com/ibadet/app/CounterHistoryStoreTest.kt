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
    @Test
    fun separateCountersKeepIndependentSessionsAndBaselines() {
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allahu Ekber", 100, 105)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Estağfirullah", 20, 24)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allahu Ekber", 105, 103)

        val allahuEkber = CounterHistoryStore.session(context, "Zikirlerim", "Allahu Ekber")!!
        val estagfirullah = CounterHistoryStore.session(context, "Zikirlerim", "Estağfirullah")!!
        assertEquals(100, allahuEkber.startValue)
        assertEquals(103, allahuEkber.currentValue)
        assertEquals(5, allahuEkber.plusTotal)
        assertEquals(2, allahuEkber.minusTotal)
        assertEquals(20, estagfirullah.startValue)
        assertEquals(24, estagfirullah.currentValue)
        assertEquals(4, estagfirullah.plusTotal)
        assertEquals(0, estagfirullah.minusTotal)
    }

    @Test
    fun resumingAnAlreadyActiveSessionDoesNotResetItsTotals() {
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Genel", 40, 45)
        val original = CounterHistoryStore.session(context, "Hatimlerim", "Genel")!!
        val resumed = CounterHistoryStore.startSession(context, "Hatimlerim", "Genel", 45)

        assertEquals(original.startedAt, resumed.startedAt)
        assertEquals(original.startValue, resumed.startValue)
        assertEquals(original.plusTotal, resumed.plusTotal)
        assertEquals(original.currentValue, resumed.currentValue)
        assertEquals(original.active, resumed.active)
    }

    @Test
    fun sameValueChecklistSwapStillCountsBothMovements() {
        CounterHistoryStore.recordChange(context, "Namazlarım", "Sabah", 3, 3, movement = 1)
        CounterHistoryStore.recordChange(context, "Namazlarım", "Sabah", 3, 3, movement = -1)

        val session = CounterHistoryStore.session(context, "Namazlarım", "Sabah")!!
        assertEquals(3, session.startValue)
        assertEquals(3, session.currentValue)
        assertEquals(1, session.plusTotal)
        assertEquals(1, session.minusTotal)
        assertEquals(2, CounterHistoryStore.history(context, "Namazlarım", "Sabah")
            .count { it.source != "SESSION_START" })
    }

    @Test
    fun resetChangesCurrentValueWithoutInflatingPlusOrMinusTotals() {
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Sübhanallah", 0, 12)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Sübhanallah", 12, 0, source = "RESET")

        val session = CounterHistoryStore.session(context, "Zikirlerim", "Sübhanallah")!!
        assertEquals(0, session.currentValue)
        assertEquals(12, session.plusTotal)
        assertEquals(0, session.minusTotal)
        assertTrue(CounterHistoryStore.history(context, "Zikirlerim", "Sübhanallah")
            .any { it.source == "RESET" && it.before == 12 && it.after == 0 })
    }

    @Test
    fun historyUsesInclusiveStartAndExclusiveEndAndPreservesTurkishNames() {
        val start = 1_800_000_000_000L
        CounterHistoryStore.recordChange(context, "İbadet • Özel", "Şükür", 0, 1, timestamp = start)
        CounterHistoryStore.recordChange(context, "İbadet • Özel", "Şükür", 1, 2, timestamp = start + 999)
        CounterHistoryStore.recordChange(context, "İbadet • Özel", "Şükür", 2, 3, timestamp = start + 1_000)

        val selectedDay = CounterHistoryStore.history(
            context, "İbadet • Özel", "Şükür", start, start + 1_000
        ).filter { it.source != "SESSION_START" }
        assertEquals(2, selectedDay.size)
        assertTrue(selectedDay.all { it.section == "İbadet • Özel" && it.item == "Şükür" })
        assertTrue(selectedDay.all { it.timestamp < start + 1_000 })
    }

}
