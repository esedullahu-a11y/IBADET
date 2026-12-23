package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerScheduleOrderTest {
    @Test
    fun defaultOrderContainsEveryDisplayedEntryIncludingKerahatWindows() {
        assertEquals(18, PrayerScheduleOrder.defaultOrder.size)
        assertEquals("SEHER", PrayerScheduleOrder.defaultOrder.first())
        assertEquals("GÜNEŞ", PrayerScheduleOrder.defaultOrder[1])
        assertEquals(
            listOf("GÜNEŞ KERAHATİ", "ÖĞLEN ÖNCESİ KERAHATİ", "AKŞAM ÖNCESİ KERAHATİ"),
            PrayerScheduleOrder.defaultOrder.filter { it.contains("KERAHATİ") }
        )
        assertEquals(1, PrayerScheduleOrder.defaultOrder.count { it == "KABİR NUR" })
    }

    @Test
    fun movingEntryChangesOrderWithoutLosingOrDuplicatingItems() {
        val moved = PrayerScheduleOrder.move(PrayerScheduleOrder.defaultOrder, 5, -1)
        assertEquals("İŞRAK", moved[4])
        assertEquals(PrayerScheduleOrder.defaultOrder.size, moved.size)
        assertEquals(PrayerScheduleOrder.defaultOrder.toSet(), moved.toSet())
        assertEquals(moved, PrayerScheduleOrder.normalize(moved))
    }

    @Test
    fun legacySavedOrderMovesSeherToFirstAndKeepsOtherItemsInTheirRelativeOrder() {
        val legacy = PrayerScheduleOrder.defaultOrder.filterNot { it == "SEHER" } + "SEHER"
        val normalized = PrayerScheduleOrder.normalize(legacy)

        assertEquals("SEHER", normalized.first())
        assertEquals(legacy.filterNot { it == "SEHER" }, normalized.drop(1))
        assertEquals(18, normalized.distinct().size)
    }

    @Test
    fun normalizeRestoresMissingItemsAndRemovesDuplicates() {
        val normalized = PrayerScheduleOrder.normalize(listOf("İMSAK", "SABAH", "SABAH", "BOGUS"))
        assertEquals(18, normalized.size)
        assertEquals(18, normalized.toSet().size)
        assertEquals("SEHER", normalized.first())
    }
}
