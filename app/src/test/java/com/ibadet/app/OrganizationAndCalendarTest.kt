package com.ibadet.app

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class OrganizationAndCalendarTest {
    @Test fun allSectionsAppearExactlyOnce() {
        val grouped = HomeOrganization.groups.values.flatten()
        assertEquals(grouped.size, grouped.distinct().size)
        assertEquals(HomeOrganization.sections.keys, grouped.toSet())
    }
    @Test fun invalidOrdersPreserveExistingSectionsAndFifteenCards() {
        val defaults = HomeOrganization.groups.keys.toList()
        assertEquals(defaults, HomeOrganization.normalize(listOf("unknown"), defaults))
        assertEquals(defaults.reversed(), HomeOrganization.normalize(defaults.reversed() + defaults, defaults))
        val original = PrayerCardThemes.displayOrder
        assertEquals(15, original.size)
        assertEquals(original, PrayerScheduleOrder.normalizeDashboard(emptyList()))
        val moved = PrayerScheduleOrder.moveDashboard(original, 0, 1)
        assertEquals(original[0], moved[1])
        assertEquals(original.toSet(), moved.toSet())
    }
    @Test fun fastingMonthsHaveThirtyDaysAndIgnoreLegacyDayThirtyOne() {
        assertEquals(30, annualDayCount(true))
        assertEquals(31, annualDayCount(false))
        assertEquals(setOf("1","15","30"), normalizeAnnualMarks(setOf("1","15","30","31","0","x"),30))
        assertEquals(setOf("1","30","31"), normalizeAnnualMarks(setOf("1","30","31"),31))
    }
    @Test fun calendarsAndDuration() {
        val date = LocalDate.of(2026, 12, 25)
        assertEquals("25 Aralık 2026", DualCalendar.gregorian(date))
        assertTrue(DualCalendar.hijri(date).endsWith("1448"))
        assertEquals("01:01:01", PrayerTimeEngine.formatDuration(3661000L))
    }
}
