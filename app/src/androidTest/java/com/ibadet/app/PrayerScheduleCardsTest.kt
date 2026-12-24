package com.ibadet.app

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class PrayerScheduleCardsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun dashboardRendersAllFifteenCardsAndKabirNurLabel() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 24, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val scheduleByName = PrayerTimeEngine.dailyDisplayItems(state, now).associateBy { it.name }
        val schedule = PrayerScheduleOrder.defaultOrder.mapNotNull { scheduleByName[it] }

        composeRule.setContent {
            MaterialTheme {
                PrayerScheduleCards(context, state, schedule, now)
            }
        }

        composeRule.onAllNodesWithTag("prayer-time-card").assertCountEquals(15)
        composeRule.onAllNodesWithText("UYUYUNCA").assertCountEquals(1)
        composeRule.onAllNodesWithText("Şu anki zaman", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Detay için dokun", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Başlangıç saati", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Bitiş saati", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Geçen süre", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Kalan süre", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("KERAHAT VE GÜNEŞ VAKTİ").assertCountEquals(1)
    }    
    @Test
    fun compactDurationFormatOmitsSeconds() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 24, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val scheduleByName = PrayerTimeEngine.dailyDisplayItems(state, now).associateBy { it.name }
        val schedule = PrayerScheduleOrder.defaultOrder.mapNotNull { scheduleByName[it] }

        composeRule.setContent {
            MaterialTheme {
                PrayerScheduleCards(context, state, schedule, now, durationFormatId = "hhmm")
            }
        }

        composeRule.onAllNodesWithTag("prayer-time-card").assertCountEquals(15)
        composeRule.onAllNodesWithText("00:00:00", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Başlangıç saati", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Bitiş saati", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Geçen süre", substring = true).assertCountEquals(14)
        composeRule.onAllNodesWithText("Kalan süre", substring = true).assertCountEquals(14)
    }

}
