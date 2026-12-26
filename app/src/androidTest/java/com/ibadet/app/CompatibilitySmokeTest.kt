package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CompatibilitySmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun datesAndGroupedNavigation() {
        rule.onNodeWithTag("dual-calendar").assertExists()
        rule.onNodeWithText("MİLADİ TAKVİM").assertExists()
        rule.onNodeWithText("HİCRİ TAKVİM").assertExists()
        assertEquals("25 Aralık 2026", DualCalendar.gregorian(LocalDate.of(2026, 12, 25)))
        assertTrue(DualCalendar.hijri(LocalDate.of(2026, 12, 25)).endsWith("1448"))
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Ayarlarım"))
        rule.onNodeWithTag("section-Ayarlarım").performClick()
        rule.onNodeWithTag("settings-list").assertExists()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("home-sections-list").assertExists()
    }

    @Test fun trackingHasNoSessionControls() {
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
        rule.onNodeWithTag("section-Namazlarım").performClick()
        rule.onNodeWithText("OTURUM TAKİBİ").assertDoesNotExist()
        rule.onNodeWithText("Oturumu başlat / sürdür").assertDoesNotExist()
        rule.onNodeWithText("Oturumu bitir").assertDoesNotExist()
    }

    @Test fun launcherUsesIslandAndRendersOnDevice() {
        val activity = rule.activity
        assertEquals(R.mipmap.ic_launcher, activity.applicationInfo.icon)
        val icon = requireNotNull(activity.getDrawable(R.mipmap.ic_launcher))
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            assertTrue(icon is android.graphics.drawable.AdaptiveIconDrawable)
        }
        val image = android.graphics.Bitmap.createBitmap(144, 144, android.graphics.Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, 144, 144)
        icon.draw(android.graphics.Canvas(image))
        val colors = (30..114 step 6).flatMap { x -> (30..114 step 6).map { y -> image.getPixel(x, y) } }
        assertTrue(colors.distinct().size > 50)
        assertTrue(colors.count { android.graphics.Color.green(it) > android.graphics.Color.blue(it) } > colors.size / 2)
    }
}
