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
    fun sunriseNotificationUsesExactSunriseAndEveryTimedPrayerHasOneEvent() {
        val fajr = 1_000_000L
        val sunrise = 2_000_000L
        val dhuhr = 20_000_000L
        val asr = 30_000_000L
        val maghrib = 40_000_000L
        val isha = 50_000_000L
        val tomorrowFajr = 70_000_000L

        val events = PrayerAlarmScheduler.prayerEventsForTimes(
            fajr, sunrise, dhuhr, asr, maghrib, isha, tomorrowFajr
        )

        assertEquals(PrayerAlarmScheduler.timedPrayerNames(), events.map { it.first })
        assertEquals(sunrise, events.single { it.first == "GÜNEŞ" }.second)
        assertEquals(sunrise, events.single { it.first == "GÜNEŞ KERAHATİ" }.second)
        assertEquals(17, events.size)
        assertEquals(17, events.map { it.first }.toSet().size)

        val byName = events.toMap()
        assertEquals(sunrise, byName.getValue("GÜNEŞ KERAHATİ"))
        assertEquals(sunrise + 60L * 60_000L, byName.getValue("İŞRAK"))
        assertEquals(dhuhr - 60L * 60_000L, byName.getValue("ÖĞLEN ÖNCESİ KERAHATİ"))
        assertEquals(dhuhr, byName.getValue("ÖĞLEN"))
        assertEquals(maghrib - 60L * 60_000L, byName.getValue("AKŞAM ÖNCESİ KERAHATİ"))
        assertEquals(maghrib, byName.getValue("AKŞAM"))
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
