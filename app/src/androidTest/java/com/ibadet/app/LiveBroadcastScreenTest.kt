package com.ibadet.app

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveBroadcastScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun liveBroadcastSectionAndCityTabsAreAvailable() {
        compose.waitForIdle()
        compose.onNodeWithTag("home-sections-list")
            .performScrollToNode(hasTestTag("section-Canlı Yayın"))
        compose.onNodeWithTag("section-Canlı Yayın").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MEKKE CANLI YAYINI").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("MEDİNE CANLI YAYINI").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("live-broadcast-webview").fetchSemanticsNode()
    }
}
