package com.ibadet.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class WorshipNavigationTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun trackingAndLocalSettings() {
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
        rule.onNodeWithTag("section-Namazlarım").performClick()
        rule.onNodeWithTag("tracking-thirty-grid").assertExists()
        rule.onNodeWithTag("tracking-number-1").assertExists()
        rule.onNodeWithTag("tracking-number-31").assertDoesNotExist()
        rule.onNodeWithTag("section-settings").performClick()
        rule.onNodeWithTag("worship-settings").assertExists()
        rule.onNodeWithTag("settings-choice-hedef").assertExists().performClick()
        rule.onNodeWithTag("worship-goal-settings").assertExists()
        rule.onNodeWithTag("settings-choice-FARZ").assertExists()
        rule.onNodeWithTag("worship-goal-Farz • Sabah").assertExists()
        rule.onNodeWithTag("worship-save-all").assertIsDisplayed()
    }
    @Test fun currentCounterIsIndependentAndCanReset() {
        CurrentWorshipCounts.clear()
        CurrentWorshipCounts.record("Zikirlerim","Allah",2)
        CurrentWorshipCounts.record("Zikirlerim","Allahu Ekber",1)
        assertEquals(2,CurrentWorshipCounts.get("Zikirlerim","Allah"))
        assertEquals(1,CurrentWorshipCounts.get("Zikirlerim","Allahu Ekber"))
        CurrentWorshipCounts.clear()
        assertEquals(0,CurrentWorshipCounts.get("Zikirlerim","Allah"))
    }
}
