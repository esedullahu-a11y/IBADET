package com.ibadet.app

import org.junit.Assert.*
import org.junit.Test

class PrayerSettingsOptionsTest {
    @Test fun allFifteenColorsAreDistinctAndKerahatRemainsRed() {
        assertEquals(15, PrayerCardColors.options.size)
        assertEquals(15, PrayerCardColors.options.map { it.id }.toSet().size)
        assertEquals(15, PrayerCardColors.options.map { Triple(it.header,it.background,it.metric) }.toSet().size)
        for (option in PrayerCardColors.options) {
            assertEquals(option, PrayerCardColors.forCard(option.id, false))
            assertEquals(PrayerCardColors.kerahat, PrayerCardColors.forCard(option.id, true))
        }
        assertEquals(PrayerCardColors.DEFAULT, PrayerCardColors.find("invalid").id)
        assertEquals("white_green_blue", PrayerCardColors.DEFAULT)
        assertEquals("white_green_blue", DEFAULT_APP_THEME)
        assertEquals(1, PrayerCardThemes.options.size)
        assertEquals(15, PrayerCardThemes.displayOrder.size)
    }

    @Test fun customNamesUseTurkishUppercaseAndWholeWords() {
        assertEquals("İŞRAK NAMAZI", PrayerCardNames.normalize("  işrak  namazı "))
        assertEquals("KABİR NUR\nNAMAZI", PrayerCardNames.lines("KABİR NUR NAMAZI"))
        assertEquals("SEHER", PrayerCardNames.lines("SEHER"))
    }
}
