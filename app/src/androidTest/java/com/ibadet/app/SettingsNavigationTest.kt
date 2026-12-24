package com.ibadet.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.espresso.Espresso.pressBack
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun hardwareBackReturnsThroughSettingsAndKeepsSelectedColor() {
        val context = compose.activity
        val oldColor = PrayerCardColors.load(context)
        try {
            // A pending widget approval is not discarded when returning home.
            if (compose.onAllNodesWithTag("home-sections-list").fetchSemanticsNodes().isEmpty()) pressBack()
            val home = compose.onNodeWithTag("home-sections-list")
            home.assertIsDisplayed()
            home.performScrollToNode(hasTestTag("section-Ayarlarım"))
            compose.onNodeWithTag("section-Ayarlarım").performClick()
            compose.onNodeWithText("VAKİT KARTLARI ARAYÜZ AYARI").assertIsDisplayed().performClick()
            compose.onNodeWithText("Kart Tasarımı").assertIsDisplayed().performClick()
            compose.onNodeWithText("VAKİT KARTLARIN TASARIMI").assertIsDisplayed()
            compose.onAllNodesWithText("Tema 2", substring = true).assertCountEquals(0)
            compose.onNodeWithTag("prayer-color-settings").performScrollToNode(hasTestTag("prayer-color-sun"))
            compose.onNodeWithTag("prayer-color-sun").performClick()
            compose.waitForIdle()
            assertEquals("sun", PrayerCardColors.load(context))
            pressBack()
            compose.onNodeWithText("Kart Tasarımı").assertIsDisplayed()
            pressBack()
            compose.onNodeWithText("AD DÜZENLEME").assertIsDisplayed().performClick()
            compose.onNodeWithText("Vakit Adları").assertIsDisplayed().performClick()
            compose.onNodeWithTag("prayer-name-settings").assertIsDisplayed()
            pressBack()
            compose.onNodeWithText("Vakit Adları").assertIsDisplayed()
            pressBack()
            compose.onNodeWithText("SAYAÇ DÜZENLEME").assertIsDisplayed().performClick()
            compose.onNodeWithText("Namazlarım").assertIsDisplayed()
            pressBack()
            compose.onNodeWithText("Ayarlarım").assertIsDisplayed()
            pressBack()
            home.assertIsDisplayed()
            compose.onNodeWithTag("section-Ayarlarım").assertIsDisplayed()
            pressBack()
            home.assertIsDisplayed()
        } finally {
            PrayerCardColors.save(context, oldColor)
        }
    }
}
