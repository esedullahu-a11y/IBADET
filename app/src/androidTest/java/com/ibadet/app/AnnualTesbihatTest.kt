package com.ibadet.app

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnnualTesbihatTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun node(id: String) = rule.onNodeWithTag("tesbihat-$id")
    private fun back() = node("year-back").performClick()
    private fun tick(id: String, done: Boolean) {
        val mark = rule.onNodeWithTag("tesbihat-$id-complete", useUnmergedTree = true)
        if (done) mark.assertExists() else mark.assertDoesNotExist()
    }
    private fun open() {
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-$TESBIHAT_SECTION"))
        rule.onNodeWithTag("section-$TESBIHAT_SECTION").performClick()
        node("year-list").assertIsDisplayed()
        rule.onNodeWithText("YIL EKLE").assertDoesNotExist()
    }

    private fun withData(test: (AnnualPrayerStore) -> Unit) {
        val prefs = rule.activity.getSharedPreferences("ibadet_feature_$TESBIHAT_SECTION", Context.MODE_PRIVATE)
        val old = prefs.all
        try {
            prefs.edit().remove("extra_years").remove("custom_prayers")
                .putInt("counter_Sabah", 2).putStringSet("tesbihat_marks_Sabah", setOf("7", "21")).commit()
            test(AnnualPrayerStore(rule.activity, true))
            rule.waitForIdle()
            assertEquals(2, prefs.getInt("counter_Sabah", 0))
            assertEquals(setOf("7", "21"), prefs.getStringSet("tesbihat_marks_Sabah", null))
        } finally {
            val editor = prefs.edit()
            (prefs.all.keys - old.keys).forEach { editor.remove(it) }
            old.forEach { (key, value) ->
                when (value) {
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    is Int -> editor.putInt(key, value)
                }
            }
            editor.commit()
        }
    }

    @Test fun lastDayAndUndoUpdateAllLevelsAndSettings() = withData { store ->
        val times = listOf("SABAH", "ÖĞLEN", "İKİNDİ", "AKŞAM", "YATSI")
        assertEquals(times, store.groups(1995).map { it.title })
        for (time in times) for (month in 0..11) store.saveMarks(time, 1995, month, (1..30).toSet())
        store.saveMarks("SABAH", 1995, 0, (2..30).toSet())
        val original = prayerAnnualMarks(rule.activity, "SABAH", 1995, 0)
        val otherYear = store.marks("SABAH", 1996, 0)
        open()
        for (done in listOf(true, false)) {
            tick("year-1995", !done)
            node("year-1995").performClick()
            tick("time-1", true)
            tick("time-0", !done)
            node("time-0").performClick()
            node("month-list").performScrollToIndex(11)
            node("month-11").assertExists()
            node("month-list").performScrollToIndex(0)
            node("month-0").performClick()
            node("day-grid").performScrollToIndex(29)
            node("day-30").assertExists()
            node("day-31").assertDoesNotExist()
            node("day-grid").performScrollToIndex(0)
            node("day-1").performClick()
            node("month-progress").assertTextEquals(if (done) "30/30" else "29/30")
            back()
            tick("month-0", done)
            back()
            tick("time-0", done)
            back()
            tick("year-1995", done)
            assertEquals(done, AnnualPrayerStore(rule.activity, true).yearDone(1995))
            assertEquals(otherYear, store.marks("SABAH", 1996, 0))
            assertEquals(original, prayerAnnualMarks(rule.activity, "SABAH", 1995, 0))
            node("year-settings").performClick()
            node("scope-1").performScrollTo().performClick()
            node("select-year-1995").performScrollTo().assertIsNotSelected()
            tick("select-year-1995", done)
            node("settings-back").performClick()
        }
    }

    @Test fun settingsSupportSelectedAndFutureYearsAndPreviousCounters() = withData { store ->
        open()
        node("year-settings").performClick()
        rule.onNodeWithText(TESBIHAT_SETTINGS).assertExists()
        rule.onNodeWithText("TESBİHAT EKLE").assertExists()
        node("add-year-input").performScrollTo().performTextInput("2031")
        node("add-year").performScrollTo().performClick()
        node("add-name-input").performScrollTo().performTextInput("DENEME")
        node("add-group-2").performScrollTo().assertTextEquals("İKİNDİ").performClick()
        node("scope-1").performScrollTo().performClick()
        node("add-name").assertIsNotEnabled()
        for (y in listOf(1995, 1997)) node("select-year-$y").performScrollTo().performClick()
        node("add-name").performScrollTo().performClick()
        node("scope-0").performScrollTo().performClick()
        node("add-name-input").performScrollTo().performTextInput("GENEL")
        node("add-group-4").performScrollTo().performClick()
        node("add-name").performScrollTo().performClick()
        node("previous").performScrollTo().performClick()
        rule.onNodeWithText("Her vakit için sayaç ayrı tutulur.").assertExists()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        node("settings-back").performClick()
        assertTrue(2031 in store.years())
        assertTrue(store.addYear(2032))
        for (y in store.years()) {
            val groups = store.groups(y)
            assertEquals(y == 1995 || y == 1997, "İKİNDİ • DENEME" in groups[2].names)
            assertTrue("YATSI • GENEL" in groups[4].names)
        }
        node("year-1995").performClick()
        node("name-İKİNDİ • DENEME").performClick()
        node("month-0").performClick()
        node("day-1").performClick()
        node("month-progress").assertTextEquals("1/30")
        back()
        back()
        back()
        node("year-1996").performClick()
        node("name-İKİNDİ • DENEME").assertDoesNotExist()
    }
}
