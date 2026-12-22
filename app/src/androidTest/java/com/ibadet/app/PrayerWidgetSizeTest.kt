package com.ibadet.app

import android.view.LayoutInflater
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class PrayerWidgetSizeTest {
    @Test
    fun allFourLauncherSizesSelectTheExpectedWidgetLayout() {
        assertEquals(
            PrayerWidgetProvider.WidgetLayoutMode.COMPACT,
            PrayerWidgetProvider.layoutModeForSize(70, 70) // 1x1
        )
        assertEquals(
            PrayerWidgetProvider.WidgetLayoutMode.MEDIUM,
            PrayerWidgetProvider.layoutModeForSize(140, 140) // 2x2
        )
        assertEquals(
            PrayerWidgetProvider.WidgetLayoutMode.MEDIUM,
            PrayerWidgetProvider.layoutModeForSize(210, 140) // 3x2
        )
        assertEquals(
            PrayerWidgetProvider.WidgetLayoutMode.SCHEDULE,
            PrayerWidgetProvider.layoutModeForSize(280, 280) // 4x4
        )
    }

    @Test
    fun widgetLayoutContainsAllPrayerAndKerahatFields() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.widget_prayer, null, false)
        val keys = listOf(
            "imsak", "sabah", "gunes", "israk", "oglen_kerahat", "oglen",
            "ikindi", "aksam_kerahat", "aksam", "evvabin", "yatsi", "vitr",
            "kabir_nur", "teheccud", "seher", "sahur", "iftar"
        )
        keys.forEach { key ->
            val nameId = context.resources.getIdentifier("widget_item_${key}_name", "id", context.packageName)
            val timeId = context.resources.getIdentifier("widget_item_${key}_time", "id", context.packageName)
            assertTrue("Missing name field for $key", nameId != 0)
            assertTrue("Missing time field for $key", timeId != 0)
            assertNotNull("Name view not inflated for $key", root.findViewById<TextView>(nameId))
            assertNotNull("Time view not inflated for $key", root.findViewById<TextView>(timeId))
        }
        listOf("gunes", "oglen_kerahat", "aksam_kerahat").forEach { key ->
            val phaseId = context.resources.getIdentifier("widget_item_${key}_phase", "id", context.packageName)
            val timerId = context.resources.getIdentifier("widget_item_${key}_timer", "id", context.packageName)
            assertTrue("Missing kerahat phase for $key", phaseId != 0)
            assertTrue("Missing kerahat timer for $key", timerId != 0)
            assertNotNull(root.findViewById<TextView>(phaseId))
            assertNotNull(root.findViewById<TextView>(timerId))
        }
    }

    @Test
    fun dailyScheduleKeepsAllSeventeenEntriesAndThreeSixtyMinuteKerahatPeriods() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 22, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val items = PrayerTimeEngine.dailyDisplayItems(state, now)

        assertEquals(17, items.size)
        assertEquals(
            listOf("GÜNEŞ KERAHATİ", "ÖĞLEN ÖNCESİ KERAHATİ", "AKŞAM ÖNCESİ KERAHATİ"),
            items.filter { it.isKerahat }.map { it.name }
        )
        items.filter { it.isKerahat }.forEach { item ->
            assertNotNull("${item.name} start missing", item.startMillis)
            assertNotNull("${item.name} end missing", item.endMillis)
            assertEquals(
                "${item.name} must remain 60 minutes",
                60L * 60_000L,
                item.endMillis!! - item.startMillis!!
            )
        }
        assertEquals("Güneşten 20 dakika sonra", items.first { it.name == "İŞRAK" }.detailText)
    }
}
