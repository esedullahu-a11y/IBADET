package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerAlarmSchedulerTest {
    @Test
    fun timedAlarmNamesExcludeBedtimeOnlyPrayer() {
        val names = PrayerAlarmScheduler.timedPrayerNames()
        assertEquals(17, names.size)
        assertEquals(names.size, names.toSet().size)
        assertTrue("KABİR NUR" !in names)
        assertEquals(PrayerAlarmScheduler.prayerNames().size - 1, names.size)
    }

    @Test
    fun allPrayerSettingsEntriesHaveStableUniqueAlarmIdsPerDate() {
        val date = LocalDate.of(2026, 12, 22)
        val names = PrayerAlarmScheduler.prayerNames()
        val ids = names.map { PrayerAlarmScheduler.eventRequestCode(it, date) }

        assertEquals(18, names.size)
        assertTrue(names.contains("GÜNEŞ"))
        assertTrue(names.contains("KABİR NUR"))
        assertEquals(names.size, ids.toSet().size)
        assertTrue(
            ids.zip(names.map { PrayerAlarmScheduler.eventRequestCode(it, date.plusDays(1)) })
                .all { (today, tomorrow) -> today != tomorrow }
        )
    }
}
