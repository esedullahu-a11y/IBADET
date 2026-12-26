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
        rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
        rule.onNodeWithTag("section-Namazlarım").performClick()
        val catalog=rule.onNodeWithTag("prayer-category-list")
        try { catalog.assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 18: catalog.assertIsDisplayed()",e) }
        rule.onNodeWithTag("tracking-prayer-grid").assertDoesNotExist()
        rule.onNodeWithTag("prayer-group-GENEL").assertDoesNotExist()
        rule.onNodeWithTag("prayer-group-VACİP NAMAZLAR").assertDoesNotExist()
        rule.onNodeWithTag("prayer-group-FARZ NAMAZLARIMIN").performClick()
        catalog.performScrollToNode(hasTestTag("prayer-category-Farz • Sabah"))
        rule.onNodeWithTag("prayer-category-Farz • Sabah").performClick()
        val grid=rule.onNodeWithTag("tracking-prayer-grid")
        try { grid.assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 25: grid.assertIsDisplayed()",e) }
        rule.onNodeWithTag("tracking-category-Farz • Sabah").assertExists()
        rule.onNodeWithTag("tracking-number-1").assertExists()
        grid.performScrollToIndex(29)
        try { rule.onNodeWithTag("tracking-number-30").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 29: rule.onNodeWithTag(\"tracking-number-30\").assertIsDisplayed()",e) }
        rule.onNodeWithTag("tracking-number-31").assertDoesNotExist()
        rule.onNodeWithTag("tracking-back").performClick()
        try { catalog.assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 32: catalog.assertIsDisplayed()",e) }
        rule.onNodeWithTag("prayer-group-FARZ NAMAZLARIMIN").performClick()
        catalog.performScrollToNode(hasTestTag("prayer-category-Farz • Sabah"))
        rule.onNodeWithTag("prayer-category-Farz • Sabah").performClick()
        rule.onNodeWithTag("tracking-category-Farz • Sabah").assertExists()
        try { grid.assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 37: grid.assertIsDisplayed()",e) }
        rule.onNodeWithTag("tracking-number-1").assertExists()
        rule.onNodeWithTag("section-settings").performClick()
        rule.onNodeWithTag("worship-settings").assertExists()
        rule.onNodeWithTag("settings-choice-hedef").assertExists().performClick()
        rule.onNodeWithTag("worship-goal-settings").assertExists()
        rule.onNodeWithTag("settings-choice-FARZ").assertExists()
        listOf(100,300,500,700,1000).forEach { rule.onNodeWithTag("goal-preset-"+it).assertExists() }
        rule.onNodeWithTag("goal-preset-30").assertDoesNotExist()
        rule.onNodeWithText("SABAH NAMAZLARIMIN FARZI").performClick()
        rule.onNodeWithTag("worship-goal-Farz • Sabah").assertExists()
        try { rule.onNodeWithTag("worship-save-all").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 48: rule.onNodeWithTag(\"worship-save-all\").assertIsDisplayed()",e) }
        val context=rule.activity
        val other=WorshipGoals.target(context,"Namazlarım","Farz • Öğle")
        val original=WorshipGoals.target(context,"Namazlarım","Farz • Sabah")
        try {
            rule.onNodeWithTag("goal-preset-700").performClick()
            rule.onNodeWithTag("worship-save-all").performClick()
            try { rule.onNodeWithText("KAYDEDİLDİ").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 55: rule.onNodeWithText(\"KAYDEDİLDİ\").assertIsDisplayed()",e) }
            assertEquals(700,WorshipGoals.target(context,"Namazlarım","Farz • Sabah"))
            assertEquals(other,WorshipGoals.target(context,"Namazlarım","Farz • Öğle"))
        } finally { WorshipGoals.save(context,"Namazlarım","Farz • Sabah",original) }
        sendHardwareBack()
        try { rule.onNodeWithTag("worship-settings").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 60: rule.onNodeWithTag(\"worship-settings\").assertIsDisplayed()",e) }
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-ad"))
        rule.onNodeWithTag("settings-choice-ad").performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-Farz • Sabah"))
        rule.onNodeWithTag("settings-choice-Farz • Sabah").assertExists().performClick()
        rule.onNodeWithTag("worship-settings").performScrollToIndex(WorshipGoals.names(context,"Namazlarım").chunked(5).size+1)
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasText("KAYDET"))
        try { rule.onNodeWithText("KAYDET").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 67: rule.onNodeWithText(\"KAYDET\").assertIsDisplayed()",e) }
        sendHardwareBack()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-sira"))
        rule.onNodeWithTag("settings-choice-sira").performClick()
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasTestTag("settings-choice-Farz • Sabah"))
        rule.onNodeWithTag("settings-choice-Farz • Sabah").assertExists().performClick()
        rule.onNodeWithTag("worship-settings").performScrollToIndex(WorshipGoals.names(context,"Namazlarım").chunked(5).size+1)
        rule.onNodeWithTag("worship-settings").performScrollToNode(hasText("SIRA NUMARASI"))
        try { rule.onNodeWithText("SIRA NUMARASI").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 75: rule.onNodeWithText(\"SIRA NUMARASI\").assertIsDisplayed()",e) }
        rule.onNodeWithTag("worship-settings").performScrollToIndex(0)
        sendHardwareBack()
        rule.waitForIdle()
        rule.onNodeWithTag("settings-choice-sira").assertExists()
        sendHardwareBack()
        rule.waitForIdle()
        try { rule.onNodeWithTag("tracking-category-Farz • Sabah").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 78: rule.onNodeWithTag(\"tracking-category-Farz • Sabah\").assertIsDisplayed()",e) }
        sendHardwareBack()
        try { catalog.assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 80: catalog.assertIsDisplayed()",e) }
        sendHardwareBack()
        try { rule.onNodeWithTag("home-sections-list").assertIsDisplayed() } catch (e: AssertionError) { throw AssertionError("Visibility check 82: rule.onNodeWithTag(\"home-sections-list\").assertIsDisplayed()",e) }
    }
    @Test fun prayerPageJumpPersistsAndReturnsToCatalog() {
        val prefs=rule.activity.getSharedPreferences("ibadet_tracking",android.content.Context.MODE_PRIVATE)
        val old=prefs.getInt("page:Farz • Sabah",0)
        try {
            prefs.edit().putInt("page:Farz • Sabah",0).commit()
            rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Namazlarım"))
            rule.onNodeWithTag("section-Namazlarım").performClick()
            rule.onNodeWithTag("prayer-group-FARZ NAMAZLARIMIN").performClick()
            rule.onNodeWithTag("prayer-category-list").performScrollToNode(hasTestTag("prayer-category-Farz • Sabah"))
            rule.onNodeWithTag("prayer-category-Farz • Sabah").performClick()
            rule.onNodeWithText("SAYFA NUMARASI").performTextInput("7")
            rule.onNodeWithText("GİT",ignoreCase=false).performClick()
            rule.waitForIdle()
            assertEquals(6,prefs.getInt("page:Farz • Sabah",-1))
            rule.onNodeWithTag("tracking-prayer-grid").performScrollToIndex(0)
            rule.onNodeWithTag("tracking-number-181").assertExists()
            rule.onNodeWithTag("tracking-back").performClick()
            rule.onNodeWithTag("prayer-category-list").assertExists()
        } finally { prefs.edit().putInt("page:Farz • Sabah",old).commit() }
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
