package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerScheduleOrderTest {
    @Test
    fun defaultOrderMatchesTheUsersExactFifteenEntrySequence() {
        assertEquals(
            listOf(
                "SEHER", "İMSAK", "SABAH", "GÜNEŞ", "İŞRAK",
                "ÖĞLEN KERAHATİ", "ÖĞLEN", "İKİNDİ",
                "AKŞAM KERAHATİ", "AKŞAM", "EVVABİN",
                "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
            ),
            PrayerScheduleOrder.defaultOrder
        )
        assertEquals(15, PrayerScheduleOrder.defaultOrder.distinct().size)
    }

    @Test
    fun notificationOrderRetainsAllKerahatAlarmEventsAndSupportingNotifications() {
        assertTrue(PrayerScheduleOrder.notificationOrder.contains("GÜNEŞ KERAHATİ"))
        assertTrue(PrayerScheduleOrder.notificationOrder.contains("SAHUR"))
        assertTrue(PrayerScheduleOrder.notificationOrder.contains("İFTAR"))
        assertEquals(18, PrayerScheduleOrder.notificationOrder.size)
    }

    @Test
    fun normalizeRestoresTheExactRequiredOrderAndRemovesDuplicatesAndUnknownNames() {
        val normalized = PrayerScheduleOrder.normalize(
            listOf("TEHECCÜD", "SABAH", "SABAH", "BOGUS", "SEHER")
        )
        assertEquals(PrayerScheduleOrder.defaultOrder, normalized)
        assertEquals(15, normalized.distinct().size)
    }

    @Test
    fun legacySavedOrderIsMigratedToTheExactRequiredSequence() {
        val legacy = listOf("TEHECCÜD", "SEHER", "GÜNEŞ", "İMSAK", "SABAH")
        assertEquals(PrayerScheduleOrder.defaultOrder, PrayerScheduleOrder.normalize(legacy))
    }
    @Test
    fun defaultScheduleContainsFifteenItemsWhichRenderAsSevenSevenAndOne() {
        assertEquals(15, PrayerScheduleOrder.defaultOrder.size)
        assertEquals(listOf(7, 7, 1), PrayerScheduleOrder.defaultOrder.chunked(7).map { it.size })
    }

}
