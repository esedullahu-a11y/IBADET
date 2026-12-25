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
        val catalog=rule.onNodeWithTag("prayer-category-list")
        catalog.assertIsDisplayed()
        rule.onNodeWithTag("tracking-prayer-grid").assertDoesNotExist()
        rule.onNodeWithTag("prayer-category-Genel").assertDoesNotExist()
        rule.onNodeWithTag("prayer-group-GENEL").performClick()
        catalog.performScrollToNode(hasTestTag("prayer-category-Genel"))
        rule.onNodeWithTag("prayer-category-Genel").performClick()
        val grid=rule.onNodeWithTag("tracking-prayer-grid")
        grid.assertIsDisplayed()
        rule.onNodeWithTag("tracking-category-Genel").assertExists()
        rule.onNodeWithTag("tracking-number-1").assertExists()
        grid.performScrollToIndex(34)
        rule.onNodeWithTag("tracking-number-35").assertIsDisplayed()
        rule.onNodeWithTag("tracking-number-36").assertDoesNotExist()
        rule.onNodeWithTag("tracking-back").performClick()
        catalog.assertIsDisplayed()
        rule.onNodeWithTag("prayer-group-FARZ NAMAZLAR").performClick()
        catalog.performScrollToNode(hasTestTag("prayer-category-Farz • Sabah"))
        rule.onNodeWithTag("prayer-category-Farz • Sabah").performClick()
        rule.onNodeWithTag("tracking-category-Farz • Sabah").assertExists()
        grid.assertIsDisplayed()
        rule.onNodeWithTag("tracking-number-1").assertExists()
        rule.onNodeWithTag("section-settings").performClick()
        rule.onNodeWithTag("worship-settings").assertExists()
        rule.onNodeWithTag("settings-choice-hedef").assertExists().performClick()
        rule.onNodeWithTag("worship-goal-settings").assertExists()
        rule.onNodeWithTag("settings-choice-FARZ").assertExists()
        listOf(100,300,500,700,1000).forEach { rule.onNodeWithTag("goal-preset-"+it).assertExists() }
        rule.onNodeWithTag("goal-preset-30").assertDoesNotExist()
        rule.onNodeWithText("FARZ • SABAH").performClick()
        rule.onNodeWithTag("worship-goal-Farz • Sabah").assertExists()
        rule.onNodeWithTag("worship-save-all").assertIsDisplayed()
        val context=rule.activity
        val other=WorshipGoals.target(context,"Namazlarım","Farz • Öğle")
        val original=WorshipGoals.target(context,"Namazlarım","Farz • Sabah")
        try {
            rule.onNodeWithTag("goal-preset-700").performClick()
            rule.onNodeWithTag("worship-save-all").performClick()
            rule.onNodeWithText("KAYDEDİLDİ").assertIsDisplayed()
            assertEquals(700,WorshipGoals.target(context,"Namazlarım","Farz • Sabah"))
            assertEquals(other,WorshipGoals.target(context,"Namazlarım","Farz • Öğle"))
        } finally { WorshipGoals.save(context,"Namazlarım","Farz • Sabah",original) }
        sendHardwareBack()
        rule.onNodeWithTag("worship-settings").assertIsDisplayed()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-ad"))
        rule.onNodeWithTag("settings-choice-ad").performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-Farz • Sabah"))
        rule.onNodeWithTag("settings-choice-Farz • Sabah").assertExists().performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasText("KAYDET"))
        rule.onNodeWithText("KAYDET").assertIsDisplayed()
        sendHardwareBack()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-sira"))
        rule.onNodeWithTag("settings-choice-sira").performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-Farz • Sabah"))
        rule.onNodeWithTag("settings-choice-Farz • Sabah").assertExists().performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasText("SIRA NUMARASI"))
        rule.onNodeWithText("SIRA NUMARASI").assertIsDisplayed()
        sendHardwareBack()
        sendHardwareBack()
        rule.onNodeWithTag("tracking-category-Farz • Sabah").assertIsDisplayed()
        sendHardwareBack()
        catalog.assertIsDisplayed()
        sendHardwareBack()
        rule.onNodeWithTag("home-sections-list").assertIsDisplayed()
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
