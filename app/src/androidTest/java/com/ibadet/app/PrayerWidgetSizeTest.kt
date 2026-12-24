package com.ibadet.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
    fun launcherSizesFromOneByOneThroughFiveByFiveSelectResponsiveLayouts() {
        assertEquals(
            PrayerWidgetLayoutMode.COMPACT,
            prayerWidgetLayoutModeForSize(70, 70) // 1x1
        )
        assertEquals(
            PrayerWidgetLayoutMode.MEDIUM,
            prayerWidgetLayoutModeForSize(140, 140) // 2x2
        )
        assertEquals(
            PrayerWidgetLayoutMode.MEDIUM,
            prayerWidgetLayoutModeForSize(210, 140) // 3x2
        )
        assertEquals(
            PrayerWidgetLayoutMode.MEDIUM,
            prayerWidgetLayoutModeForSize(210, 210) // 3x3
        )
        assertEquals(
            PrayerWidgetLayoutMode.SCHEDULE,
            prayerWidgetLayoutModeForSize(280, 280) // 4x4
        )
        assertEquals(
            PrayerWidgetLayoutMode.SCHEDULE,
            prayerWidgetLayoutModeForSize(350, 350) // 5x5
        )
    }

    @Test
    fun widgetLayoutContainsAllPrayerAndKerahatFields() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.widget_prayer, null, false)
        val keys = prayerWidgetSlotKeys
        assertEquals(15, keys.size)
        assertEquals(15, keys.distinct().size)
        keys.forEach { key ->
            val tileId = context.resources.getIdentifier("widget_tile_${key}", "id", context.packageName)
            assertTrue("Missing tile wrapper for $key", tileId != 0)
            val nameId = context.resources.getIdentifier("widget_item_${key}_name", "id", context.packageName)
            val timeId = context.resources.getIdentifier("widget_item_${key}_time", "id", context.packageName)
            assertTrue("Missing name field for $key", nameId != 0)
            assertTrue("Missing time field for $key", timeId != 0)
            assertNotNull("Name view not inflated for $key", root.findViewById<TextView>(nameId))
            assertNotNull("Time view not inflated for $key", root.findViewById<TextView>(timeId))
        }
        listOf("gunes_vakti", "oglen_kerahat", "aksam_kerahat").forEach { key ->
            val phaseId = context.resources.getIdentifier("widget_item_${key}_phase", "id", context.packageName)
            val timerId = context.resources.getIdentifier("widget_item_${key}_timer", "id", context.packageName)
            assertTrue("Missing kerahat phase for $key", phaseId != 0)
            assertTrue("Missing kerahat timer for $key", timerId != 0)
            assertNotNull(root.findViewById<TextView>(phaseId))
            assertNotNull(root.findViewById<TextView>(timerId))
            val chronometer = root.findViewById<android.widget.Chronometer>(timerId)
            assertNotNull("Kerahat timer must be an Android Chronometer for live seconds: $key", chronometer)
            assertTrue("Kerahat timer must count down, not up: $key", chronometer.isCountDown)
        }
        listOf("gunes", "oglen", "aksam").forEach { key ->
            val mediumDetailId = context.resources.getIdentifier("widget_medium_" + key + "_detail", "id", context.packageName)
            assertTrue("Missing medium widget six-line kerahat detail for " + key, mediumDetailId != 0)
            val mediumDetail = root.findViewById<TextView>(mediumDetailId)
            assertNotNull(mediumDetail)
            assertTrue("Medium widget detail must allow six lines: $key", mediumDetail.maxLines >= 6)
            val mediumDetailParent = mediumDetail.parent as? ViewGroup
            assertNotNull("Medium detail must be outside the horizontal timer row: $key", mediumDetailParent)
            assertTrue("Medium detail must be in a vertical section: $key", mediumDetailParent is android.widget.LinearLayout && (mediumDetailParent as android.widget.LinearLayout).orientation == android.widget.LinearLayout.VERTICAL)
            assertTrue("Medium detail text must be readable (at least 8sp): $key", mediumDetail.textSize / context.resources.displayMetrics.scaledDensity >= 8f)
            val mediumTimerId = context.resources.getIdentifier("widget_medium_" + key + "_timer", "id", context.packageName)
            val mediumPhaseId = context.resources.getIdentifier("widget_medium_" + key + "_phase", "id", context.packageName)
            assertTrue("Missing medium widget kerahat phase for " + key, mediumPhaseId != 0)
            assertTrue("Missing medium widget kerahat timer for " + key, mediumTimerId != 0)
            assertNotNull(root.findViewById<TextView>(mediumPhaseId))
            val mediumChronometer = root.findViewById<android.widget.Chronometer>(mediumTimerId)
            assertNotNull(mediumChronometer)
            assertTrue("Medium kerahat timer must count down: $key", mediumChronometer.isCountDown)
        }
    }

    @Test
    fun scheduleWidgetPlacesAllFifteenTilesInTheExactRequestedOrder() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.widget_prayer, null, false)
        val schedule = root.findViewById<ViewGroup>(R.id.widget_schedule_container)
        val found = mutableListOf<String>()
        fun visit(group: ViewGroup) {
            for (index in 0 until group.childCount) {
                val child = group.getChildAt(index)
                if (child.id != View.NO_ID) {
                    val resourceName = runCatching { context.resources.getResourceEntryName(child.id) }.getOrNull()
                    if (resourceName != null && resourceName.startsWith("widget_tile_")) {
                        val key = resourceName.removePrefix("widget_tile_")
                        if (key in prayerWidgetSlotKeys) found += key
                    }
                }
                if (child is ViewGroup) visit(child)
            }
        }
        visit(schedule)
        assertEquals(prayerWidgetSlotKeys, found)
        listOf("gunes_vakti", "oglen_kerahat", "aksam_kerahat").forEach { key ->
            val detailId = context.resources.getIdentifier("widget_item_${key}_detail", "id", context.packageName)
            assertTrue("Missing six-line schedule kerahat detail for $key", detailId != 0)
            val detail = root.findViewById<TextView>(detailId)
            assertNotNull(detail)
            assertTrue("Schedule kerahat detail must allow all six requested lines: $key", detail.maxLines >= 6)
        }
    }

    @Test
    fun customPrayerNamesAreUsedByTheSharedRendererForEveryWidgetSize() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val canonicalNames = listOf(
            "SEHER", "İMSAK", "SABAH", "GÜNEŞ", "İŞRAK",
            "ÖĞLEN KERAHATİ", "ÖĞLEN", "İKİNDİ", "AKŞAM KERAHATİ",
            "AKŞAM", "EVVABİN", "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
        )
        val originals = canonicalNames.associateWith { PrayerScheduleOrder.displayName(context, it) }
        try {
            canonicalNames.forEachIndexed { index, canonical ->
                val custom = "ÖZEL VAKİT ${index + 1}"
                PrayerScheduleOrder.saveDisplayName(context, canonical, custom)
                assertEquals(custom, prayerWidgetDisplayName(context, canonical))
                assertEquals(custom, prayerWidgetDisplayName(context, canonical.lowercase(java.util.Locale("tr", "TR"))))
            }
        } finally {
            canonicalNames.forEach { canonical ->
                PrayerScheduleOrder.saveDisplayName(context, canonical, originals.getValue(canonical))
            }
        }
    }

    @Test
    fun widgetKerahatCountdownUsesTheSameStartActiveAndEndedPhases() {
        val start = 1_000_000L
        val end = start + 60L * 60_000L
        val before = PrayerTimeEngine.kerahatCountdown(start, end, start - 10_000L)
        val active = PrayerTimeEngine.kerahatCountdown(start, end, start + 10_000L)
        val ended = PrayerTimeEngine.kerahatCountdown(start, end, end)

        assertEquals("Başlamasına", before.phaseText)
        assertEquals(10_000L, before.remainingMillis)
        assertTrue(before.isCounting)
        assertEquals("Bitişine", active.phaseText)
        assertEquals(59L * 60_000L + 50_000L, active.remainingMillis)
        assertTrue(active.isCounting)
        assertEquals("Kerahat vakti sona erdi.", ended.phaseText)
        assertEquals(0L, ended.remainingMillis)
        assertEquals(false, ended.isCounting)
    }

    @Test
    fun widgetKerahatTimerFreezesAtZeroAfterThePeriodEnds() {
        val start = 1_000_000L
        val end = start + 60L * 60_000L
        val before = kerahatWidgetTimerState(start, end, start - 10_000L)
        val active = kerahatWidgetTimerState(start, end, start + 10_000L)
        val ended = kerahatWidgetTimerState(start, end, end)

        assertEquals("Başlamasına", before.phaseText)
        assertTrue(before.showTimer)
        assertEquals(10_000L, before.remainingMillis)

        assertEquals("Bitişine", active.phaseText)
        assertTrue(active.showTimer)
        assertEquals(59L * 60_000L + 50_000L, active.remainingMillis)

        assertEquals("Kerahat sona erdi • 00:00:00", ended.phaseText)
        assertEquals(false, ended.showTimer)
        assertEquals(0L, ended.remainingMillis)
    }

    @Test
    fun dailyScheduleKeepsAllFifteenEntriesAndSixtyMinuteKerahatPeriods() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 22, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val items = PrayerTimeEngine.dailyDisplayItems(state, now)

        assertEquals(15, items.size)
        assertEquals("SEHER", items.first().name)
        assertEquals(PrayerTimeEngine.formatClock(state.sunriseMillis), items.first { it.name == "GÜNEŞ" }.timeText)
        val sunriseDetail = items.first { it.name == "GÜNEŞ" }.detailText
        assertTrue(sunriseDetail.contains("KERAHAT VAKTİ ZAMANI"))
        assertTrue(sunriseDetail.contains("KERAHAT VAKTİNE KALAN ZAMAN"))
        assertTrue(sunriseDetail.contains("KERAHAT VAKTİ BAŞLANGICI"))
        assertTrue(sunriseDetail.contains("KERAHAT VAKTİ BİTİŞİ"))
        assertTrue(sunriseDetail.contains("ŞU ANKİ VAKİT"))
        assertTrue(sunriseDetail.contains("GEÇEN ZAMAN"))
        assertEquals(
            listOf("GÜNEŞ", "ÖĞLEN KERAHATİ", "AKŞAM KERAHATİ"),
            items.filter { it.isKerahat }.map { it.name }
        )
        items.filter { it.isKerahat }.forEach { item ->
            assertNotNull("${item.name} start missing", item.startMillis)
            assertNotNull("${item.name} end missing", item.endMillis)
            val expectedDuration = when (item.name) {
                "GÜNEŞ" -> 60L * 60_000L
                "ÖĞLEN KERAHATİ" -> 60L * 60_000L
                "AKŞAM KERAHATİ" -> 60L * 60_000L
                else -> error("Unexpected kerahat item: ${item.name}")
            }
            assertEquals("${item.name} duration", expectedDuration, item.endMillis!! - item.startMillis!!)
        }
        assertEquals("Güneş kerahatinin bitiminden sonra", items.first { it.name == "İŞRAK" }.detailText)
        assertEquals(PrayerTimeEngine.formatClock(state.sunriseMillis + 60L * 60_000L), items.first { it.name == "İŞRAK" }.timeText)
    }
    @Test
    fun editablePrayerNamesUpdateDisplayOnlyAndLeaveTimesAndCanonicalOrderUntouched() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val originalOrder = PrayerScheduleOrder.load(context)
        val state = PrayerTimeEngine.calculate(
            41.0082,
            28.9784,
            ZoneId.of("Europe/Istanbul"),
            ZonedDateTime.of(2026, 12, 22, 12, 0, 0, 0, ZoneId.of("Europe/Istanbul")).toInstant().toEpochMilli()
        )
        val originalSunrise = PrayerTimeEngine.formatClock(state.sunriseMillis)

        try {
            PrayerScheduleOrder.saveDisplayName(context, "GÜNEŞ", "DOĞUŞ VAKTİ")
            assertEquals("DOĞUŞ VAKTİ", PrayerScheduleOrder.displayName(context, "GÜNEŞ"))
            assertEquals(originalOrder, PrayerScheduleOrder.load(context))
            assertEquals(originalSunrise, PrayerTimeEngine.formatClock(state.sunriseMillis))
        } finally {
            PrayerScheduleOrder.saveDisplayName(context, "GÜNEŞ", "GÜNEŞ")
        }
        assertEquals("GÜNEŞ", PrayerScheduleOrder.displayName(context, "GÜNEŞ"))
    }

    @Test
    fun prayerWidgetPaletteMatchesAllSixAppThemes() {
        val ids = listOf("emerald", "mint", "night", "purple", "gold", "ocean")
        val palettes = ids.map { prayerWidgetPaletteFor(it).toList() }
        assertEquals(6, palettes.distinct().size)
        assertEquals(prayerWidgetPaletteFor("emerald").toList(), prayerWidgetPaletteFor("unknown").toList())
        assertEquals(0xFF101B2A.toInt(), prayerWidgetPaletteFor("night")[0])
        assertEquals(0xFF1B2A3D.toInt(), prayerWidgetPaletteFor("night")[1])
        assertEquals(0xFFEAF1FA.toInt(), prayerWidgetPaletteFor("night")[4])
        assertEquals(0xFFF5F0E4.toInt(), prayerWidgetPaletteFor("gold")[4])
    }


    @Test
    fun androidLauncherDiscoversBothWidgetProvidersAndTheirLayouts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        val providers = manager.getInstalledProvidersForPackage(
            context.packageName,
            android.os.Process.myUserHandle()
        ).associateBy { it.provider.className }

        val prayer = providers["com.ibadet.app.PrayerWidgetProvider"]
        val universal = providers["com.ibadet.app.AllahDhikrWidgetProvider"]
        assertNotNull("Prayer widget must be discoverable by Android launcher", prayer)
        assertNotNull("Universal tracking widget must be discoverable by Android launcher", universal)
        assertEquals(R.layout.widget_prayer, prayer!!.initialLayout)
        assertEquals(R.layout.widget_allah, universal!!.initialLayout)

        val packageManager = context.packageManager
        val prayerReceiver = packageManager.getReceiverInfo(prayer.provider, 0)
        val universalReceiver = packageManager.getReceiverInfo(universal.provider, 0)
        assertTrue("Prayer widget receiver must be enabled", prayerReceiver.enabled)
        assertTrue("Universal widget receiver must be enabled", universalReceiver.enabled)

        val configure = packageManager.getActivityInfo(
            android.content.ComponentName(context, ProgressWidgetConfigureActivity::class.java),
            0
        )
        assertTrue("Widget configuration activity must be enabled", configure.enabled)
        assertTrue("Widget configuration activity must be exported for the launcher", configure.exported)
        assertEquals(context.packageName, universal.configure.packageName)
        assertEquals(
            ".ProgressWidgetConfigureActivity",
            universal.configure.className
        )
    }

}
