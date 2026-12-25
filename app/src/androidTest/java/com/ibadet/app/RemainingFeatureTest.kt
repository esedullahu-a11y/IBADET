package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import androidx.compose.ui.test.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemainingFeatureTest {
    @Test fun everyPrayerNameCanBeEditedAndRestoredIndependently() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val keys=PrayerCardThemes.displayOrder
        val old=keys.associateWith { PrayerCardNames.load(context,it) }
        try {
            keys.forEachIndexed { index,key -> PrayerCardNames.save(context,key,"Deneme "+index) }
            keys.forEachIndexed { index,key ->
                assertEquals("DENEME "+index,PrayerCardNames.load(context,key))
                assertEquals("DENEME "+index,PrayerCardNames.all(context)[key])
            }
            PrayerCardNames.save(context,keys.first(),"")
            assertNull(PrayerCardNames.load(context,keys.first()))
            assertEquals("DENEME 1",PrayerCardNames.load(context,keys[1]))
        } finally { old.forEach { (key,value) -> PrayerCardNames.save(context,key,value.orEmpty()) } }
    }

    @Test fun everyAnnualPageHasThirtyDistinctConsecutiveNumbers() {
        for(page in 0..12) {
            val numbers=dhikrYearNumbers(page).toList()
            assertEquals(30,numbers.size)
            assertEquals(page*30+1,numbers.first())
            assertEquals((page+1)*30,numbers.last())
            assertEquals(30,numbers.toSet().size)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class AppearanceRegressionTest {
    @get:org.junit.Rule val rule=androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()
    @Test fun appearanceControlsPersistAndAllPalettesAreAvailable() {
        val prefs=rule.activity.getSharedPreferences("ibadet_preferences",android.content.Context.MODE_PRIVATE)
        val oldText=prefs.getFloat("text_scale",1f)
        val oldImage=prefs.getFloat("image_scale",1f)
        val oldTheme=prefs.getString("theme_id",null)
        try {
            rule.onNodeWithTag("home-sections-list").performScrollToNode(hasTestTag("section-Ayarlarım"))
            rule.onNodeWithTag("section-Ayarlarım").performClick()
            rule.onNodeWithTag("settings-list").performScrollToNode(hasTestTag("settings-choice-GENEL GÖRÜNÜM"))
            rule.onNodeWithTag("settings-choice-GENEL GÖRÜNÜM").performClick()
            rule.onNodeWithTag("settings-choice-YAZI BOYUTU").performClick()
            rule.onNodeWithText("+",ignoreCase=false).performClick()
            rule.waitForIdle()
            assertTrue(prefs.getFloat("text_scale",1f)>=oldText)
            rule.onNodeWithText("ÖRNEK YAZI • 123").assertExists()
            sendHardwareBack()
            rule.waitForIdle()
            rule.onNodeWithTag("settings-choice-GÖRSEL YAKINLAŞTIRMA").performClick()
            rule.onNodeWithText("+",ignoreCase=false).performClick()
            rule.waitForIdle()
            assertTrue(prefs.getFloat("image_scale",1f)>=oldImage)
            rule.onNodeWithText("ÖRNEK KART").assertExists()
            sendHardwareBack()
            rule.waitForIdle()
            rule.onNodeWithTag("settings-choice-UYGULAMA TEMASI").performClick()
            rule.onNodeWithTag("settings-list").performScrollToNode(hasTestTag("settings-choice-combo_15"))
            rule.onNodeWithTag("settings-choice-combo_15").performClick()
            rule.waitForIdle()
            assertEquals("combo_15",prefs.getString("theme_id",null))
        } finally {
            prefs.edit().putFloat("text_scale",oldText).putFloat("image_scale",oldImage).putString("theme_id",oldTheme).commit()
        }
    }
}
