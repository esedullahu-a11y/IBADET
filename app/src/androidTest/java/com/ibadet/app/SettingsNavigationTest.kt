package com.ibadet.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

// Inject the actual Android BACK key without Espresso's root-focus picker.
// Each caller still checks the destination; a missed or wrong BACK fails the test.
internal fun sendHardwareBack() {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input keyevent 4")).use { it.readBytes() }
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    // BACK delivery and Compose recomposition are asynchronous on API 35.
    android.os.SystemClock.sleep(350)
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
}

class SettingsNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun hardwareBackReturnsThroughSettingsAndKeepsSelectedColor() {
        val context = compose.activity
        val oldColor = PrayerCardColors.load(context)
        val oldStyle = SettingsMenuStyle.load(context)
        SettingsMenuStyle.save(context,SettingsMenuStyle.GROUPED)
        fun choice(id: String) = compose.onNodeWithTag("settings-choice-$id")
        fun pressBack() {
            compose.waitForIdle()
            sendHardwareBack()
            compose.waitForIdle()
        }
        try {
            if (compose.onAllNodesWithTag("home-sections-list").fetchSemanticsNodes().isEmpty()) pressBack()
            val home = compose.onNodeWithTag("home-sections-list")
            home.assertIsDisplayed()
            home.performScrollToNode(hasTestTag("section-Ayarlarım"))
            compose.onNodeWithTag("section-Ayarlarım").performClick()
            compose.onNodeWithTag("settings-menu-grouped").assertExists()
            val firstRows = settingsGroups.take(3).map { choice(it.first).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
            firstRows.forEach { assertEquals(firstRows.first().width,it.width,2f) }
            firstRows.zipWithNext().forEach { (a,b) -> assertTrue(a.bottom<=b.top) }
            choice("AYAR MENÜSÜ TASARIMI").performClick()
            choice("cards").performClick()
            pressBack()
            compose.onNodeWithTag("settings-menu-cards").assertExists()
            choice("AYAR MENÜSÜ TASARIMI").performClick()
            choice("tiles").performClick()
            pressBack()
            compose.onNodeWithTag("settings-menu-tiles").assertExists()
            choice("AYAR MENÜSÜ TASARIMI").performClick()
            choice("grouped").performClick()
            pressBack()
            compose.onNodeWithTag("settings-menu-grouped").assertExists()
            assertEquals(SettingsMenuStyle.GROUPED,SettingsMenuStyle.load(context))
            choice("VAKİT KARTLARI ARAYÜZ AYARI").performClick()
            choice("Kart Tasarımı").assertIsDisplayed().performClick()
            compose.onNodeWithTag("card-settings-menu").assertIsDisplayed()
            choice("VAKİT KARTLARIN TASARIMI").assertIsDisplayed().performClick()
            compose.onNodeWithTag("prayer-design-settings").assertIsDisplayed()
            compose.onAllNodesWithText("Tema 2", substring = true).assertCountEquals(0)
            pressBack()
            choice("VAKİT KARTLARIN RENKLERİ").assertIsDisplayed().performClick()
            compose.onNodeWithTag("prayer-color-settings").assertIsDisplayed()
            val colors=PrayerCardColors.options.take(5).map { choice("prayer-color-${it.id}").assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
            colors.forEach { assertEquals(colors.first().top,it.top,1f); assertEquals(colors.first().width,it.width,2f) }
            choice("prayer-color-sun").performClick()
            compose.waitForIdle()
            assertEquals("sun", PrayerCardColors.load(context))
            pressBack()
            compose.onNodeWithTag("card-settings-menu").assertIsDisplayed()
            pressBack()
            choice("Kart Tasarımı").assertIsDisplayed()
            pressBack()
            choice("AD DÜZENLEME").performClick()
            choice("Vakit Adları").performClick()
            compose.onNodeWithTag("prayer-name-settings").assertIsDisplayed()
            pressBack()
            choice("Vakit Adları").assertIsDisplayed()
            pressBack()
            choice("SAYAÇ DÜZENLEME").performClick()
            choice("Özel Sayaçlar").performClick()
            compose.onNodeWithTag("personal-counter-screen").assertIsDisplayed()
            choice("Vakitler").performClick()
            compose.onNodeWithTag("custom-add-counter").assertIsDisplayed()
            pressBack()
            choice("Vakitler").assertIsDisplayed()
            pressBack()
            choice("Özel Sayaçlar").assertIsDisplayed()
            pressBack()
            choice("SAYAÇ DÜZENLEME").assertIsDisplayed()
            pressBack()
            home.assertIsDisplayed()
            compose.onNodeWithTag("section-Ayarlarım").assertIsDisplayed()
            pressBack()
            home.assertIsDisplayed()
        } finally { PrayerCardColors.save(context,oldColor); SettingsMenuStyle.save(context,oldStyle) }
    }
}
