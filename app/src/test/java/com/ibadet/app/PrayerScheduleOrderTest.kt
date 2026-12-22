package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerScheduleOrderTest {
    @Test
    fun defaultOrderContainsEveryDisplayedEntryIncludingKerahatWindows() {
        assertEquals(17, PrayerScheduleOrder.defaultOrder.size)
        assertEquals("İMSAK", PrayerScheduleOrder.defaultOrder.first())
        assertEquals(
            listOf("GÜNEŞ KERAHATİ", "ÖĞLEN ÖNCESİ KERAHATİ", "AKŞAM ÖNCESİ KERAHATİ"),
            PrayerScheduleOrder.defaultOrder.filter { it.contains("KERAHATİ") }
        )
        assertEquals(1, PrayerScheduleOrder.defaultOrder.count { it == "KABİR NUR" })
    }

    @Test
    fun movingEntryChangesOrderWithoutLosingOrDuplicatingItems() {
        val moved = PrayerScheduleOrder.move(PrayerScheduleOrder.defaultOrder, 3, -1)
        assertEquals("İŞRAK", moved[2])
        assertEquals(PrayerScheduleOrder.defaultOrder.size, moved.size)
        assertEquals(PrayerScheduleOrder.defaultOrder.toSet(), moved.toSet())
        assertEquals(PrayerScheduleOrder.defaultOrder, PrayerScheduleOrder.normalize(moved))
    }

    @Test
    fun normalizeRestoresMissingItemsAndRemovesDuplicates() {
        val normalized = PrayerScheduleOrder.normalize(listOf("İMSAK", "SABAH", "SABAH", "BOGUS"))
        assertEquals(17, normalized.size)
        assertEquals(17, normalized.toSet().size)
        assertEquals("İMSAK", normalized.first())
    }
}
