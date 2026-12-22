package com.ibadet.app

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveBroadcastScreenTest {
    @get:Rule
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.RECORD_AUDIO)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openLiveBroadcast() {
        compose.waitForIdle()
        compose.onNodeWithTag("home-sections-list")
            .performScrollToNode(hasTestTag("section-Canlı Yayın"))
        compose.onNodeWithTag("section-Canlı Yayın").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MEKKE CANLI YAYINI").assertIsDisplayed()
        compose.onNodeWithTag("live-broadcast-webview").assertIsDisplayed()
    }

    @Test
    fun notesCanBeSavedWhileLivePlayerRemainsMounted() {
        openLiveBroadcast()
        compose.onNodeWithText("Canlı yayını izlerken notun…")
            .performScrollTo()
            .performTextInput("Emülatör not testi")
        compose.onNodeWithText("NOTU KAYDET").performScrollTo().performClick()
        compose.onNodeWithText("Emülatör not testi").assertIsDisplayed()
        compose.onNodeWithTag("live-broadcast-webview").assertIsDisplayed()
    }

    @Test
    fun microphoneRecordingCanStartStopAndSaveWithoutRemovingLivePlayer() {
        openLiveBroadcast()
        compose.onNodeWithText("SESLİ KAYDI BAŞLAT").performScrollTo().performClick()
        compose.onNodeWithText("KAYDI DURDUR VE KAYDET").assertIsDisplayed()
        compose.onNodeWithTag("live-broadcast-webview").assertIsDisplayed()
        compose.onNodeWithText("KAYDI DURDUR VE KAYDET").performClick()
        compose.onNodeWithText("IBADET_Canli_Mikrofon_", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithTag("live-broadcast-webview").assertIsDisplayed()
    }
}
