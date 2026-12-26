package com.ibadet.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnnualWorshipSettingsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun open(section: String) {
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-$section"))
        rule.onNodeWithTag("section-$section").performClick()
    }

    private fun node(tag: String) = rule.onNodeWithTag(tag)

    private fun withRecords(section: String, test: (AnnualWorshipStore) -> Unit) {
        val store = AnnualWorshipStore(rule.activity, section)
        val prefs = store.prefs
        val before = prefs.all
        try {
            prefs.edit().remove("annual_entries").remove("extra").commit()
            test(store)
        } finally {
            val editor = prefs.edit()
            (prefs.all.keys - before.keys).forEach { editor.remove(it) }
            for ((key, value) in before) {
                when (value) {
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    is String -> editor.putString(key, value)
                    is Int -> editor.putInt(key, value)
                }
            }
            editor.commit()
        }
    }

    private fun scopeTest(section: String, tag: String, name: String, category: String) = withRecords(section) { store ->
        open(section)
        node("section-settings").performClick()
        rule.onNodeWithText(upperTr(section) + " AYARLARI").assertExists()
        for (old in listOf("AD DÜZENLEME", "HEDEF VE SAYAÇ", "KİŞİSEL SAYAÇLAR", "AD VE HEDEF SAYI DÜZENLEME")) {
            rule.onNodeWithText(old).assertDoesNotExist()
        }
        node("$tag-add-year-input").performScrollTo().performTextInput("2031")
        node("$tag-add-year").performScrollTo().performClick()
        node("$tag-add-name-input").performScrollTo().performTextInput(name)
        node("$tag-add-group-1").performScrollTo().assertTextEquals(category).performClick()
        node("$tag-scope-1").performScrollTo().performClick()
        node("$tag-add-name").assertIsNotEnabled()
        for (year in listOf(1995, 1997)) {
            node("$tag-select-year-$year").performScrollTo().performClick().assertIsSelected()
        }
        node("$tag-add-name").performScrollTo().performClick()
        node("$tag-settings-back").performClick()
        node("annual-track-list").performScrollToNode(hasTestTag("annual-catalog-$name"))
        node("annual-catalog-$name").performClick()
        rule.onNodeWithText("YIL EKLE").assertDoesNotExist()
        node("annual-catalog-1995").assertIsDisplayed()
        node("annual-catalog-1996").assertDoesNotExist()
        node("annual-catalog-1997").assertIsDisplayed()
        assertTrue(2031 in store.years())
        assertFalse(store.addEntry(name, 1, setOf(1995)))
        assertFalse(store.addEntry("BOŞ", 1, emptySet()))
        assertTrue(store.addEntry("DENEME GENEL", 0, null))
        assertTrue(store.addYear(2032))
        val reopened = AnnualWorshipStore(rule.activity, section)
        val limited = reopened.tracks().single { it.label == name }
        assertEquals(category, limited.category)
        assertEquals(listOf(1995, 1997), reopened.years().filter { limited.includes(it) })
        val global = reopened.tracks().single { it.label == "DENEME GENEL" }
        assertTrue(reopened.years().all { global.includes(it) })
    }

    @Test fun fastingScopeAndCategory() = scopeTest("Oruçlarım", "fast", "TEST ORUCU", "KAZA")
    @Test fun dhikrScopeAndCategory() = scopeTest("Zikirlerim", "dhikr", "TEST ZİKRİ", "SALAVAT")

    private fun tick(label: String, done: Boolean) {
        val mark = rule.onNodeWithTag("annual-catalog-$label-complete", useUnmergedTree = true)
        if (done) mark.assertExists() else mark.assertDoesNotExist()
    }

    @Test fun fastingChecksReflectLegacyRecordsAndUndoInSettings() = withRecords("Oruçlarım") { store ->
        val days = (1..30).map(Int::toString).toSet()
        val editor = store.prefs.edit()
        for (m in 0..11) editor.putStringSet(annualMonthKey(1995, m), days)
        editor.commit()
        assertTrue(store.addEntry("ÖZEL ORUÇ", 2, setOf(1997)))
        assertTrue(store.yearDone(1995))
        assertFalse(store.monthDone("annual:ÖZEL ORUÇ", 1995, 0))
        open("Oruçlarım")
        node("annual-catalog-YILLIK ORUÇLARIM").performClick()
        rule.onNodeWithText("YIL EKLE").assertDoesNotExist()
        for (done in listOf(false, true)) {
            tick("1995", !done)
            node("annual-catalog-1995").performClick()
            tick("OCAK", !done)
            node("annual-catalog-OCAK").performClick()
            node("annual-day-1").performClick()
            node("annual-back").performClick()
            tick("OCAK", done)
            node("annual-back").performClick()
            tick("1995", done)
        }
        node("section-settings").performClick()
        node("fast-scope-1").performScrollTo().performClick()
        node("fast-select-year-1995").performScrollTo().assertIsNotSelected()
        rule.onNodeWithTag("fast-select-year-1995-complete", useUnmergedTree = true).assertExists()
    }

    @Test fun dhikrMonthRequiresThirtyCompleteDaysAndCanBeUndone() = withRecords("Zikirlerim") { store ->
        val marks = (1..100).map(Int::toString).toSet()
        val editor = store.prefs.edit()
        for (d in 1..30) editor.putStringSet(dhikrDayKey("Allah", 1995, 0, d), marks)
        editor.putStringSet(dhikrDayKey("Allah", 1995, 0, 1), (marks - "100") + "101").commit()
        assertFalse(store.monthDone("Allah", 1995, 0))
        open("Zikirlerim")
        node("annual-catalog-ALLAH").performClick()
        rule.onNodeWithText("YIL EKLE").assertDoesNotExist()
        node("annual-catalog-1995").performClick()
        tick("OCAK", false)
        for (action in listOf("plus", "minus")) {
            node("annual-catalog-OCAK").performClick()
            node("annual-day-1").performClick()
            node("dhikr-day-$action").performClick()
            node("annual-back").performClick()
            node("annual-back").performClick()
            tick("OCAK", action == "plus")
        }
    }
}
