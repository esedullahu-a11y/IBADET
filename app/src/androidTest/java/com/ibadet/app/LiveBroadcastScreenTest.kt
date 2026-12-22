package com.ibadet.app

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveBroadcastScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun unverifiedLiveBroadcastIsNotShownInTheApp() {
        compose.waitForIdle()
        compose.onNodeWithText("Canlı Yayın").assertDoesNotExist()
        compose.onNodeWithText("CANLI YAYIN").assertDoesNotExist()
        compose.onNodeWithText("MEKKE CANLI YAYINI").assertDoesNotExist()
        compose.onNodeWithText("MEDİNE CANLI YAYINI").assertDoesNotExist()
    }
}
