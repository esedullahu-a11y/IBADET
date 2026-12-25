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
            rule.onNodeWithText("+",ignoreCase=false).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            rule.waitForIdle()
            assertTrue(prefs.getFloat("text_scale",1f)>=oldText)
            rule.onNodeWithText("ÖRNEK YAZI • 123").assertExists()
            sendHardwareBack()
            rule.waitForIdle()
            rule.onNodeWithTag("settings-choice-GÖRSEL YAKINLAŞTIRMA").performClick()
            rule.onNodeWithText("+",ignoreCase=false).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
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

@RunWith(AndroidJUnit4::class)
class MediaAndYearBackupRegressionTest {
    @Test fun mediaMetadataAndAddedYearSurviveBackupRestore() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val media=context.getSharedPreferences("ibadet_counter_media",0)
        val years=context.getSharedPreferences("ibadet_dhikr_years",0)
        val original=LocalBackupManager.createBackup(context)
        val id="regression-test"
        try {
            assertTrue(media.edit().putString(id+":description","Deneme").putString(id+":image","content://test/image").putString(id+":audio","content://test/audio").commit())
            assertTrue(years.edit().putStringSet("extra",setOf("2031")).putInt("page:2031",12).putStringSet("cells:2031",setOf("390")).commit())
            val backup=LocalBackupManager.createBackup(context)
            media.edit().clear().commit()
            years.edit().clear().commit()
            LocalBackupManager.restoreBackup(context,backup)
            assertEquals("Deneme",media.getString(id+":description",null))
            assertEquals("content://test/image",media.getString(id+":image",null))
            assertEquals("content://test/audio",media.getString(id+":audio",null))
            assertEquals(setOf("2031"),years.getStringSet("extra",null))
            assertEquals(12,years.getInt("page:2031",0))
            assertEquals(setOf("390"),years.getStringSet("cells:2031",null))
            media.edit().remove(id+":description").remove(id+":image").remove(id+":audio").commit()
            assertFalse(media.contains(id+":description"))
            assertFalse(media.contains(id+":image"))
            assertFalse(media.contains(id+":audio"))
        } finally { LocalBackupManager.restoreBackup(context,original) }
    }
}

@RunWith(AndroidJUnit4::class)
class CounterMediaPlaybackTest {
    @get:org.junit.Rule val rule=androidx.compose.ui.test.junit4.createComposeRule()
    @Test fun actualImageAndAudioFilesCanBeDisplayedAndPlayed() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val prefs=context.getSharedPreferences("ibadet_counter_media",0)
        val id="media-playback-test"
        val image=java.io.File(context.cacheDir,"media-test.png")
        val audio=java.io.File(context.cacheDir,"media-test.mp3")
        val bitmap=android.graphics.Bitmap.createBitmap(16,16,android.graphics.Bitmap.Config.ARGB_8888)
        image.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        bitmap.recycle()
        val frame=android.util.Base64.decode("/+MYxAAAAANIAAAAAExBTUUzLjEwMFVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVVMQU1FMy4xMDBVVVVVVVVVVVVV",android.util.Base64.DEFAULT)
        audio.outputStream().use { out -> repeat(72) { out.write(frame) } }
        val extractor=android.media.MediaExtractor()
        try {
            extractor.setDataSource(audio.absolutePath)
            assertTrue(extractor.trackCount>0)
            assertEquals("audio/mpeg",extractor.getTrackFormat(0).getString(android.media.MediaFormat.KEY_MIME))
        } finally { extractor.release() }
        try {
            prefs.edit().putString(id+":description","Medya denemesi").putString(id+":image",android.net.Uri.fromFile(image).toString()).putString(id+":audio",android.net.Uri.fromFile(audio).toString()).commit()
            rule.setContent { androidx.compose.material3.MaterialTheme { androidx.compose.foundation.layout.Column { CounterMediaPreview(context,id) } } }
            rule.onNodeWithText("Medya denemesi").assertExists()
            rule.waitUntil(10000) { rule.onAllNodesWithContentDescription("Sayaç resmi").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("SESİ DİNLE").performClick()
            rule.onNodeWithText("SESİ DURDUR").assertExists()
            rule.onNodeWithText("SESİ DURDUR").performClick()
            rule.onNodeWithText("SESİ DİNLE").assertExists()
            rule.onNodeWithText("Ses dosyası açılamadı.").assertDoesNotExist()
        } finally {
            prefs.edit().remove(id+":description").remove(id+":image").remove(id+":audio").commit()
            image.delete();audio.delete()
        }
    }
}

class TesbihatPageRegressionTest {
    @org.junit.Test fun all370NumbersAreConsecutive() {
        org.junit.Assert.assertEquals((1..370).toList(),(0..12).flatMap { tesbihatPageNumbers(it).toList() })
        org.junit.Assert.assertEquals(31..60,tesbihatPageNumbers(1))
        org.junit.Assert.assertEquals(361..370,tesbihatPageNumbers(12))
    }
}

class AnnualCalendarRegressionTest {
    @org.junit.Test fun monthKeysAreIndependentAndComplete() {
        org.junit.Assert.assertEquals(12,annualMonthNames.size)
        org.junit.Assert.assertEquals(432,(1995..2030).flatMap { y -> (0..11).map { annualMonthKey(y,it) } }.toSet().size)
        org.junit.Assert.assertFalse(HomeOrganization.groups.values.flatten().contains("Ramazanlarım"))
    }
}
