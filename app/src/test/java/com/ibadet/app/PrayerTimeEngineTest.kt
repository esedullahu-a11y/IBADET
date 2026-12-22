package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class PrayerTimeEngineTest {
    @Test
    fun istanbulPrayerTimesAreChronologicalAndCurrentIntervalContainsNow() {
        val now = Instant.parse("2026-06-01T11:00:00Z").toEpochMilli()
        val state = PrayerTimeEngine.calculate(
            latitude = 41.0082,
            longitude = 28.9784,
            zoneId = ZoneId.of("Europe/Istanbul"),
            nowMillis = now
        )

        assertTrue(state.fajrMillis < state.sunriseMillis)
        assertTrue(state.sunriseMillis < state.dhuhrMillis)
        assertTrue(state.dhuhrMillis < state.asrMillis)
        assertTrue(state.asrMillis < state.maghribMillis)
        assertTrue(state.maghribMillis < state.ishaMillis)
        assertTrue(state.ishaMillis < state.tomorrowFajrMillis)
        assertTrue(state.currentStartMillis <= now)
        assertTrue(state.currentEndMillis > now)
        assertTrue(state.elapsedMillis >= 0L)
        assertTrue(state.remainingMillis > 0L)
    }

    @Test
    fun durationUsesHoursMinutesAndSeconds() {
        assertEquals("01:01:01", PrayerTimeEngine.formatDuration(3_661_000L))
        assertEquals("00:00:00", PrayerTimeEngine.formatDuration(-1L))
    }
}
