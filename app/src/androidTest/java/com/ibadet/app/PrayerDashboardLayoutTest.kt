package com.ibadet.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PrayerDashboardLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fiveByThreeCardsKeepAllTextVisibleOnNarrowScreen() {
        val start = 1_700_000_000_000L
        val schedule = PrayerCardThemes.displayOrder.map { name ->
            val kerahat = name.contains("KERAHAT")
            if (name == "KABİR NUR") PrayerDisplayItem(name, "UYUMADAN ÖNCE")
            else PrayerDisplayItem(name, "", isKerahat = kerahat,
                startMillis = start, endMillis = start + 3_600_000L)
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                MaterialTheme {
                    Box(Modifier.width(320.dp)) {
                        PrayerScheduleCards(schedule, PrayerCardThemes.SOFT, start + 1_800_000L)
                    }
                }
            }
        }
        val cards = schedule.map {
            compose.onNodeWithTag("prayer-card-${it.name}", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertEquals(15, cards.size)
        for (row in 0..2) {
            val slice = cards.subList(row * 5, row * 5 + 5)
            slice.forEach {
                assertEquals(slice.first().top, it.top, 1f)
                assertEquals(cards.first().height, it.height, 1f)
                assertEquals(cards.first().width, it.width, 2f)
            }
            slice.zipWithNext().forEach { (a,b) -> assertTrue(a.right <= b.left) }
        }
        assertTrue(cards[0].bottom < cards[5].top)
        assertTrue(cards[5].bottom < cards[10].top)
        compose.onNodeWithText("UYUMADAN\nÖNCE", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithText("BAŞLANGIÇ\nSAATİ", useUnmergedTree = true).assertCountEquals(14)
        compose.onAllNodesWithText("BİTİŞ\nSAATİ", useUnmergedTree = true).assertCountEquals(14)
        compose.onAllNodesWithText("GEÇEN ZAMAN", useUnmergedTree = true).assertCountEquals(11)
        compose.onAllNodesWithText("SÜRE", useUnmergedTree = true).assertCountEquals(3)
        compose.onAllNodesWithText("KALAN ZAMAN", useUnmergedTree = true).assertCountEquals(14)
        compose.onAllNodesWithText("01:00:00", useUnmergedTree = true).assertCountEquals(3)
        compose.onAllNodesWithText("00:30:00", useUnmergedTree = true).assertCountEquals(25)
        compose.onAllNodesWithText("🕌", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("🌙", useUnmergedTree = true).assertCountEquals(0)
        val texts = compose.onAllNodesWithTag("prayer-fit-text", useUnmergedTree = true)
        texts.assertCountEquals(14 * 9 + 2)
        for (index in 0 until 14 * 9 + 2) {
            val layouts = mutableListOf<TextLayoutResult>()
            texts[index].assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                assertTrue(action(layouts))
            }
            assertTrue(layouts.isNotEmpty())
            layouts.forEach { layout ->
                assertFalse("Overflow: ${layout.layoutInput.text}", layout.hasVisualOverflow)
                for (line in 0 until layout.lineCount) {
                    assertTrue(layout.getLineLeft(line) >= -1f)
                    assertTrue(layout.getLineRight(line) <= layout.size.width + 1f)
                }
            }
        }
    }
}
