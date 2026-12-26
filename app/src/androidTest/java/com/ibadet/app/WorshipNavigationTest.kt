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
        val context=rule.activity
        val prefs=context.getSharedPreferences("ibadet_prayer_yearly",android.content.Context.MODE_PRIVATE)
        val oldYears=prefs.getStringSet("extra_years",emptySet())?.toSet()
        val oldNames=prefs.getStringSet("custom_prayers",emptySet())?.toSet()
        try {
            rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
            rule.onNodeWithTag("section-Namazlarım").performClick()
            rule.onNodeWithTag("prayer-year-list").assertIsDisplayed()
            rule.onNodeWithTag("prayer-year-1995").performClick()
            val firstPrayer=prayerAnnualNames(context).first()
            rule.onNodeWithTag("prayer-name-${firstPrayer.hashCode()}").performClick()
            rule.onNodeWithTag("prayer-month-list").assertIsDisplayed()
            rule.onNodeWithTag("prayer-month-0").performClick()
            rule.onNodeWithTag("prayer-day-grid").assertIsDisplayed()
            rule.onNodeWithTag("prayer-day-1").performClick()
            rule.onNodeWithTag("prayer-month-progress").assertTextEquals("1/30")
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-month-list").assertExists()
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-name-list").assertExists()
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-year-list").assertExists()

            rule.onNodeWithTag("prayer-year-settings").performClick()
            rule.onNodeWithText("NAMAZLARIM AYARLARI").assertExists()
            rule.onNodeWithTag("prayer-add-year-input").performTextInput("2031")
            rule.onNodeWithTag("prayer-add-year").performClick()
            rule.onNodeWithTag("prayer-add-name-input").performTextInput("TEST NAMAZI")
            rule.onNodeWithTag("prayer-add-name").performClick()
            rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
            rule.onNodeWithTag("prayer-year-list").assertExists()
            rule.onNodeWithTag("prayer-year-list").performScrollToNode(hasTestTag("prayer-year-2031"))
            rule.onNodeWithTag("prayer-year-2031").performClick()
            rule.onNodeWithTag("prayer-name-list").performScrollToNode(hasTestTag("prayer-name-${"TEST NAMAZI".hashCode()}"))
            rule.onNodeWithTag("prayer-name-${"TEST NAMAZI".hashCode()}").assertExists()
        } finally {
            val editor=prefs.edit()
            if(oldYears==null) editor.remove("extra_years") else editor.putStringSet("extra_years",oldYears)
            if(oldNames==null) editor.remove("custom_prayers") else editor.putStringSet("custom_prayers",oldNames)
            editor.commit()
        }
    }
    @Test fun prayerPageJumpPersistsAndReturnsToCatalog() {
        val context=rule.activity
        val prefs=context.getSharedPreferences("ibadet_prayer_yearly",android.content.Context.MODE_PRIVATE)
        val firstPrayer=prayerAnnualNames(context).first()
        val key=prayerAnnualKey(firstPrayer,1995,0)
        val old=prefs.getStringSet(key,null)?.toSet()
        try {
            prefs.edit().remove(key).commit()
            rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
            rule.onNodeWithTag("section-Namazlarım").performClick()
            rule.onNodeWithTag("prayer-year-1995").performClick()
            rule.onNodeWithTag("prayer-name-${firstPrayer.hashCode()}").performClick()
            rule.onNodeWithTag("prayer-month-0").performClick()
            rule.onNodeWithTag("prayer-day-7").performClick()
            rule.onNodeWithTag("prayer-month-progress").assertTextEquals("1/30")
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-month-0").performClick()
            rule.onNodeWithTag("prayer-day-7").assertExists()
            rule.onNodeWithTag("prayer-month-progress").assertTextEquals("1/30")
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-month-list").assertExists()
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-name-list").assertExists()
            rule.onNodeWithTag("prayer-year-back").performClick()
            rule.onNodeWithTag("prayer-year-list").assertExists()
        } finally {
            val editor=prefs.edit()
            if(old==null) editor.remove(key) else editor.putStringSet(key,old)
            editor.commit()
        }
    }
    @Test fun prayerCatalogHasThreeGroupsAndExactNames() {
        val groups=prayerCatalogGroups(widgetPrayerCategories)
        assertEquals(listOf("FARZ NAMAZLARIMIN","SÜNNET NAMAZLARIMIN","VACİP VE NAFİLE NAMAZLARIM"),groups.keys.toList())
        assertEquals(5,groups.values.first().size)
        assertEquals(7,groups.values.elementAt(1).size)
        assertEquals(widgetPrayerCategories.filter { it!="Genel" }.toSet(),groups.values.flatten().toSet())
        assertEquals("ÖĞLEN NAMAZLARIMIN İLK SÜNNETİ",prayerCatalogLabel("Sünnet • Öğlen ilk"))
        assertEquals("YATSI NAMAZLARIMIN SON SÜNNETİ",prayerCatalogLabel("Sünnet • Yatsı son"))
        assertEquals("VİTİR NAMAZLARIM",prayerCatalogLabel("Nafile • Vitir"))
        assertEquals("ŞÜKÜR NAMAZLARIM",prayerCatalogLabel("Nafile • Şükür"))
        groups.values.first().forEach { assertTrue(prayerCatalogLabel(it).endsWith(" NAMAZLARIMIN FARZI")) }
    }
    @Test fun fastingPageJumpAndBack() {
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Oruçlarım"))
        rule.onNodeWithTag("section-Oruçlarım").performClick()
        rule.onNodeWithTag("annual-catalog-RAMAZAN ORUÇLARIM").assertExists()
        rule.onNodeWithTag("annual-catalog-YILLIK ORUÇLARIM").performClick()
        rule.onNodeWithTag("annual-catalog-1995").performClick()
        rule.onNodeWithTag("annual-catalog-OCAK").performClick()
        rule.onNodeWithTag("annual-day-1").assertExists()
        rule.onNodeWithTag("annual-day-grid").performScrollToIndex(29)
        rule.onNodeWithTag("annual-day-30").assertExists()
        rule.onNodeWithTag("annual-day-31").assertDoesNotExist()
        rule.onNodeWithTag("annual-back").performClick()
        rule.onNodeWithTag("annual-month-list").assertExists()
        rule.onNodeWithTag("annual-back").performClick()
        rule.onNodeWithTag("annual-year-list").assertExists()
        rule.onNodeWithTag("annual-back").performClick()
        rule.onNodeWithTag("annual-back").performClick()
        rule.onNodeWithTag("home-sections-list").assertExists()
    }
    @Test fun annualDhikrPagesCoverExactly390Cells() {
        val numbers=(0..12).flatMap { dhikrYearNumbers(it).toList() }
        assertEquals((1..390).toList(),numbers)
        assertEquals(31..60,dhikrYearNumbers(1))
        assertEquals(361..390,dhikrYearNumbers(12))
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

    @Test fun dhikrDayOpensIndependentPersistentOneToHundredCounter() {
        val prefs=rule.activity.getSharedPreferences("ibadet_dhikr_years",android.content.Context.MODE_PRIVATE)
        val keyOne=dhikrDayKey("Allah",1995,0,1)
        val keyTwo=dhikrDayKey("Allah",1995,0,2)
        val oldOne=prefs.getStringSet(keyOne,null)?.toSet()
        val oldTwo=prefs.getStringSet(keyTwo,null)?.toSet()
        try {
            prefs.edit().remove(keyOne).remove(keyTwo).commit()
            rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Zikirlerim"))
            rule.onNodeWithTag("section-Zikirlerim").performClick()
            rule.onNodeWithTag("annual-catalog-ALLAH").performClick()
            rule.onNodeWithTag("annual-year-list").performScrollToNode(hasTestTag("annual-catalog-1995"))
            rule.onNodeWithTag("annual-catalog-1995").performClick()
            rule.onNodeWithTag("annual-month-list").performScrollToNode(hasTestTag("annual-catalog-OCAK"))
            rule.onNodeWithTag("annual-catalog-OCAK").performClick()
            rule.onNodeWithTag("annual-day-1").assertExists().performClick()
            rule.onNodeWithTag("dhikr-day-number-grid").assertExists()
            rule.onNodeWithTag("dhikr-day-number-1").assertExists()
            rule.onNodeWithTag("dhikr-day-number-30").assertExists()
            rule.onNodeWithTag("dhikr-day-number-31").assertDoesNotExist()
            rule.onNodeWithTag("dhikr-day-number-100").assertDoesNotExist()
            rule.onNodeWithTag("dhikr-day-page-label").assertTextEquals("1–30 / 100")
            rule.onNodeWithTag("dhikr-day-page-next").performClick()
            rule.onNodeWithTag("dhikr-day-number-31").assertExists()
            rule.onNodeWithTag("dhikr-day-number-60").assertExists()
            rule.onNodeWithTag("dhikr-day-number-30").assertDoesNotExist()
            rule.onNodeWithTag("dhikr-day-page-label").assertTextEquals("31–60 / 100")
            rule.onNodeWithTag("dhikr-day-page-next").performClick()
            rule.onNodeWithTag("dhikr-day-number-61").assertExists()
            rule.onNodeWithTag("dhikr-day-number-90").assertExists()
            rule.onNodeWithTag("dhikr-day-page-next").performClick()
            rule.onNodeWithTag("dhikr-day-number-91").assertExists()
            rule.onNodeWithTag("dhikr-day-number-100").assertExists()
            rule.onNodeWithTag("dhikr-day-number-90").assertDoesNotExist()
            rule.onNodeWithTag("dhikr-day-page-previous").performClick()
            rule.onNodeWithTag("dhikr-day-number-61").assertExists()
            rule.onNodeWithTag("dhikr-day-page-previous").performClick()
            rule.onNodeWithTag("dhikr-day-page-previous").performClick()
            rule.onNodeWithTag("dhikr-day-number-1").assertExists()
            rule.onNodeWithTag("dhikr-day-plus").performClick()
            rule.onNodeWithTag("dhikr-day-plus").performClick()
            rule.onNodeWithTag("dhikr-day-progress").assertTextEquals("2/100")
            rule.onNodeWithTag("dhikr-day-minus").performClick()
            rule.onNodeWithTag("dhikr-day-progress").assertTextEquals("1/100")
            rule.onNodeWithTag("annual-back").performClick()
            rule.onNodeWithTag("annual-day-2").performClick()
            rule.onNodeWithTag("dhikr-day-progress").assertTextEquals("0/100")
            rule.onNodeWithTag("dhikr-day-plus").performClick()
            rule.onNodeWithTag("dhikr-day-progress").assertTextEquals("1/100")
            rule.onNodeWithTag("annual-back").performClick()
            rule.onNodeWithTag("annual-day-1").performClick()
            rule.onNodeWithTag("dhikr-day-progress").assertTextEquals("1/100")
            rule.onNodeWithTag("annual-back").performClick()
            rule.onNodeWithTag("annual-day-grid").performScrollToIndex(29)
            rule.onNodeWithTag("annual-day-30").assertExists()
            rule.onNodeWithTag("annual-day-31").assertDoesNotExist()
        } finally {
            val editor=prefs.edit()
            if(oldOne==null) editor.remove(keyOne) else editor.putStringSet(keyOne,oldOne)
            if(oldTwo==null) editor.remove(keyTwo) else editor.putStringSet(keyTwo,oldTwo)
            editor.commit()
        }
    }

}
