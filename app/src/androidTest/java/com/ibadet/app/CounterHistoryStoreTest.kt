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
    fun visitsKeepPreviousAndCurrentCountsAcrossPageAndAppReentry() {
        CounterHistoryStore.beginVisit(context, "Zikirlerim", "Allah")
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allah", 0, 10)
        assertEquals(0, CounterHistoryStore.visit(context, "Zikirlerim", "Allah").currentVisitCount)
        CounterHistoryStore.recordVisitChange(context, "Zikirlerim", "Allah", 10)
        val firstVisit = CounterHistoryStore.visit(context, "Zikirlerim", "Allah")
        assertEquals(0, firstVisit.previousVisitCount)
        assertEquals(10, firstVisit.currentVisitCount)

        // Re-entering the same page archives only the visit count.
        CounterHistoryStore.beginVisit(context, "Zikirlerim", "Allah")
        val secondVisitStart = CounterHistoryStore.visit(context, "Zikirlerim", "Allah")
        assertEquals(10, secondVisitStart.previousVisitCount)
        assertEquals(0, secondVisitStart.currentVisitCount)

        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allah", 10, 15)
        assertEquals(0, CounterHistoryStore.visit(context, "Zikirlerim", "Allah").currentVisitCount)
        CounterHistoryStore.recordVisitChange(context, "Zikirlerim", "Allah", 5)
        val secondVisit = CounterHistoryStore.visit(context, "Zikirlerim", "Allah")
        assertEquals(10, secondVisit.previousVisitCount)
        assertEquals(5, secondVisit.currentVisitCount)
        assertEquals(15, CounterHistoryStore.session(context, "Zikirlerim", "Allah")!!.currentValue)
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

    @Test
    fun unchangedValueDoesNotCreateHistoryOrStartSession() {
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Allah", 7, 7)
        assertNull(CounterHistoryStore.session(context, "Zikirlerim", "Allah"))
        assertTrue(CounterHistoryStore.history(context, "Zikirlerim", "Allah").isEmpty())
        assertFalse(CounterHistoryStore.finishSession(context, "Zikirlerim", "Allah"))
    }

    @Test
    fun finishingAnInactiveSessionIsIdempotentAndNextSessionGetsNewIdentity() {
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Genel", 10, 11)
        val firstMovement = CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .first { it.source == "APP" }
        assertTrue(CounterHistoryStore.finishSession(context, "Hatimlerim", "Genel"))
        assertFalse(CounterHistoryStore.finishSession(context, "Hatimlerim", "Genel"))

        CounterHistoryStore.startSession(context, "Hatimlerim", "Genel", 11)
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Genel", 11, 12)
        val secondMovement = CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .first { it.source == "APP" }

        assertTrue(firstMovement.sessionId != secondMovement.sessionId)
        assertEquals(2, CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .count { it.source == "SESSION_START" })
        assertEquals(1, CounterHistoryStore.history(context, "Hatimlerim", "Genel")
            .count { it.source == "SESSION_FINISH" })
    }

    @Test
    fun concurrentChangesDoNotLoseHistoryOrSessionMovements() {
        val workers = 40
        val ready = java.util.concurrent.CountDownLatch(workers)
        val start = java.util.concurrent.CountDownLatch(1)
        val done = java.util.concurrent.CountDownLatch(workers)

        repeat(workers) {
            Thread {
                ready.countDown()
                try {
                    start.await()
                    CounterHistoryStore.recordChange(
                        context, "Zikirlerim", "Eşzamanlı", 0, 1, source = "APP"
                    )
                } finally {
                    done.countDown()
                }
            }.start()
        }

        assertTrue("İş parçacıkları zamanında hazır olmadı", ready.await(5, java.util.concurrent.TimeUnit.SECONDS))
        start.countDown()
        assertTrue("İşlemler zamanında tamamlanmadı", done.await(10, java.util.concurrent.TimeUnit.SECONDS))

        val session = CounterHistoryStore.session(context, "Zikirlerim", "Eşzamanlı")!!
        assertEquals(workers, session.plusTotal)
        assertEquals(workers, CounterHistoryStore.history(context, "Zikirlerim", "Eşzamanlı")
            .count { it.source == "APP" })
    }

    @Test
    fun malformedStoredRowsAreIgnoredAndHistoryIsNewestFirst() {
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Sübhanallah", 0, 1, timestamp = 100L)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Sübhanallah", 1, 2, timestamp = 200L)
        val prefs = context.getSharedPreferences("ibadet_counter_history", 0)
        val raw = prefs.getStringSet("entries", emptySet()).orEmpty().toMutableSet()
        raw.add("bozuk-kayıt")
        raw.add("300|not-base64!|not-base64!|x|2|1|x|session|v1|unique")
        assertTrue(prefs.edit().putStringSet("entries", raw).commit())

        val movements = CounterHistoryStore.history(context, "Zikirlerim", "Sübhanallah")
            .filter { it.source == "APP" }
        assertEquals(listOf(200L, 100L), movements.map { it.timestamp })
        assertEquals(listOf(2, 1), movements.map { it.after })
    }

    @Test
    fun historyCanBeFilteredBySectionAndItemWithoutCrossContamination() {
        CounterHistoryStore.recordChange(context, "Namazlarım", "Sabah", 0, 1, timestamp = 1_000L)
        CounterHistoryStore.recordChange(context, "Namazlarım", "Öğlen", 0, 2, timestamp = 2_000L)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Sabah", 0, 3, timestamp = 3_000L)

        val prayerMorning = CounterHistoryStore.history(context, "Namazlarım", "Sabah")
            .filter { it.source == "APP" }
        assertEquals(1, prayerMorning.size)
        assertEquals(1, prayerMorning.single().after)
        assertEquals(2, CounterHistoryStore.history(context, "Namazlarım")
            .count { it.source == "APP" })
        // Item-only filtering intentionally includes both sections that contain "Sabah".
        assertEquals(2, CounterHistoryStore.history(context, item = "Sabah")
            .count { it.source == "APP" })
    }


    @Test
    fun repeatedCounterMovementsAreStoredOncePerCallWithDistinctIdentities() {
        val time = 1_900_000_300_000L
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tekbir", 10, 11, timestamp = time)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tekbir", 11, 12, timestamp = time + 1)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tekbir", 12, 13, timestamp = time + 2)

        val movements = CounterHistoryStore.history(context, "Zikirlerim", "Tekbir")
            .filter { it.source == "APP" }
        assertEquals(3, movements.size)
        assertEquals(1, movements.map { it.sessionId }.distinct().size)
        assertEquals(3, movements.map { it.after }.distinct().size)
        assertEquals(listOf(11, 12, 13), movements.sortedBy { it.timestamp }.map { it.after })
    }

    @Test
    fun equalTimestampMovementsAreAllRetainedWithoutSetCollision() {
        val time = 1_900_000_400_000L
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tesbih", 0, 1, timestamp = time)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tesbih", 1, 2, timestamp = time)
        CounterHistoryStore.recordChange(context, "Zikirlerim", "Tesbih", 2, 3, timestamp = time)

        val movements = CounterHistoryStore.history(context, "Zikirlerim", "Tesbih")
            .filter { it.source == "APP" }
        assertEquals(3, movements.size)
        assertEquals(setOf(1, 2, 3), movements.map { it.after }.toSet())
        assertEquals(1, movements.map { it.sessionId }.distinct().size)
    }

    @Test
    fun activeSessionSnapshotMatchesItsCompleteMovementHistory() {
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Yasin", 20, 25, timestamp = 1_900_000_500_001L)
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Yasin", 25, 22, timestamp = 1_900_000_500_002L)
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Yasin", 22, 30, timestamp = 1_900_000_500_003L)
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Yasin", 30, 0, source = "RESET", timestamp = 1_900_000_500_004L)

        val snapshot = CounterHistoryStore.session(context, "Hatimlerim", "Yasin")!!
        val sessionEntries = CounterHistoryStore.history(context, "Hatimlerim", "Yasin")
            .filter { it.sessionId == CounterHistoryStore.history(context, "Hatimlerim", "Yasin")
                .first { entry -> entry.source == "APP" }.sessionId }
        val movements = sessionEntries.filter { it.source != "SESSION_START" && it.source != "SESSION_FINISH" }
            .sortedBy { it.timestamp }

        assertEquals(20, snapshot.startValue)
        assertEquals(0, snapshot.currentValue)
        assertEquals(13, snapshot.plusTotal)
        assertEquals(3, snapshot.minusTotal)
        assertEquals(4, movements.size)
        assertEquals(snapshot.currentValue, movements.last().after)
        assertEquals(snapshot.plusTotal, movements.filter { it.source != "RESET" }
            .sumOf { it.delta.coerceAtLeast(0) })
        assertEquals(snapshot.minusTotal, movements.filter { it.source != "RESET" }
            .sumOf { (-it.delta).coerceAtLeast(0) })
        assertEquals(snapshot.startedAt, sessionEntries.first { it.source == "SESSION_START" }.timestamp)
    }

    @Test
    fun eachFinishedAndResumedSessionHasSeparateHistoryIdentity() {
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Fatiha", 0, 1, timestamp = 1_900_000_600_001L)
        val firstSessionId = CounterHistoryStore.history(context, "Hatimlerim", "Fatiha")
            .first { it.source == "APP" }.sessionId
        assertTrue(CounterHistoryStore.finishSession(context, "Hatimlerim", "Fatiha"))

        CounterHistoryStore.startSession(context, "Hatimlerim", "Fatiha", 1)
        CounterHistoryStore.recordChange(context, "Hatimlerim", "Fatiha", 1, 2, timestamp = 1_900_000_600_002L)
        val entries = CounterHistoryStore.history(context, "Hatimlerim", "Fatiha")
        val secondSessionId = entries.first { it.source == "APP" }.sessionId

        assertTrue(firstSessionId != secondSessionId)
        assertEquals(2, entries.count { it.source == "SESSION_START" })
        assertEquals(1, entries.count { it.source == "SESSION_FINISH" })
        assertEquals(1, entries.count { it.source == "APP" && it.sessionId == firstSessionId })
        assertEquals(1, entries.count { it.source == "APP" && it.sessionId == secondSessionId })
    }

}
