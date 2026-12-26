package com.ibadet.app

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProphetSourceClickTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private data class SourceCase(val profile: String, val label: String, val url: String)

    private val cases = listOf(
        SourceCase("Âdem", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=31&mode=tefsir&sure=2"),
        SourceCase("İdris", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=56&mode=tefsir&sure=19"),
        SourceCase("Nuh", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=25&mode=tefsir&sure=11"),
        SourceCase("Hûd", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=65&mode=tefsir&sure=7"),
        SourceCase("Sâlih", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=73&mode=tefsir&sure=7"),
        SourceCase("İbrahim", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=124&mode=tefsir&sure=2"),
        SourceCase("Lût", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=80&mode=tefsir&sure=7"),
        SourceCase("İsmail", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=54&mode=tefsir&sure=19"),
        SourceCase("İshak", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=71&mode=tefsir&sure=11"),
        SourceCase("Yakub", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=6&mode=tefsir&sure=12"),
        SourceCase("Yusuf", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=4&mode=tefsir&sure=12"),
        SourceCase("Eyyûb", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=83&mode=tefsir&sure=21"),
        SourceCase("Şuayb", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=85&mode=tefsir&sure=7"),
        SourceCase("Musa", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=9&mode=tefsir&sure=20"),
        SourceCase("Harun", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=53&mode=tefsir&sure=19"),
        SourceCase("Zülkifl", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=85&mode=tefsir&sure=21"),
        SourceCase("Davud", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=251&mode=tefsir&sure=2"),
        SourceCase("Süleyman", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=15&mode=tefsir&sure=27"),
        SourceCase("İlyas", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=123&mode=tefsir&sure=37"),
        SourceCase("Elyesa", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=86&mode=tefsir&sure=6"),
        SourceCase("Yunus", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=87&mode=tefsir&sure=21"),
        SourceCase("Zekeriyya", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=37&mode=tefsir&sure=3"),
        SourceCase("Yahya", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=39&mode=tefsir&sure=3"),
        SourceCase("İsa", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=45&mode=tefsir&sure=3"),
        SourceCase("Muhammed", "Diyanet – Ahzâb 33:40 (Muhammed adı ve son peygamberlik)", "https://kuran.diyanet.gov.tr/kuran?ayet=40&mode=tefsir&sure=33"),
        SourceCase("Muhammed", "Diyanet – Alak 96:1–5 (ilk vahiy)", "https://kuran.diyanet.gov.tr/kuran?ayet=1&mode=tefsir&sure=96"),
        SourceCase("Lokman", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=12&mode=tefsir&sure=31"),
        SourceCase("Lokman", "TDV İslâm Ansiklopedisi – Lokman", "https://islamansiklopedisi.org.tr/lokman"),
        SourceCase("Üzeyir", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=30&mode=tefsir&sure=9"),
        SourceCase("Üzeyir", "TDV İslâm Ansiklopedisi – Üzeyir", "https://islamansiklopedisi.org.tr/uzeyir"),
        SourceCase("Zülkarneyn", "Diyanet Kur’an Yolu – ilgili ayet", "https://kuran.diyanet.gov.tr/kuran?ayet=83&mode=tefsir&sure=18"),
        SourceCase("Zülkarneyn", "TDV İslâm Ansiklopedisi – Zülkarneyn", "https://islamansiklopedisi.org.tr/zulkarneyn"),
        SourceCase("Hızır", "Diyanet – Kehf 18:60 (Kur’an’da isim verilmeyen kıssa)", "https://kuran.diyanet.gov.tr/kuran?ayet=60&mode=tefsir&sure=18"),
        SourceCase("Hızır", "TDV İslâm Ansiklopedisi – Hızır", "https://islamansiklopedisi.org.tr/hizir"),
        SourceCase("Yûşa‘ bin Nûn", "Diyanet – Kehf 18:60 (Kur’an’da isim verilmeyen kıssa)", "https://kuran.diyanet.gov.tr/kuran?ayet=60&mode=tefsir&sure=18"),
        SourceCase("Yûşa‘ bin Nûn", "TDV İslâm Ansiklopedisi – Yûşa‘ bin Nûn", "https://islamansiklopedisi.org.tr/yusa"),
        SourceCase("Dânyâl", "TDV İslâm Ansiklopedisi – Dânyâl", "https://islamansiklopedisi.org.tr/danyal"),
        SourceCase("Hâlid bin Sinân el-Absî", "TDV İslâm Ansiklopedisi – Hâlid bin Sinân el-Absî", "https://islamansiklopedisi.org.tr/halid-b-sinan"),
        SourceCase("Şît", "TDV İslâm Ansiklopedisi – Şît", "https://islamansiklopedisi.org.tr/sit")
    )

    @Before
    fun initIntents() {
        Intents.init()
        intending(hasAction(Intent.ACTION_VIEW)).respondWith(android.app.Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun releaseIntents() {
        Intents.release()
    }

    @Test
    fun everyProphetSourceButtonLaunchesItsExpectedUrl() {
        compose.onNodeWithTag("home-sections-list")
            .performScrollToNode(hasTestTag("section-Peygamberlerimiz"))
        compose.onNodeWithTag("section-Peygamberlerimiz").performClick()

        val expandedProfiles = mutableSetOf<String>()
        cases.forEach { source ->
            if (expandedProfiles.add(source.profile)) {
                compose.onNodeWithTag("prophet-search-input").performTextReplacement(source.profile)
                compose.waitForIdle()
                compose.onNodeWithTag("prophet-profiles-list")
                    .performScrollToNode(hasTestTag("prophet-profile-${source.profile}"))
                compose.waitForIdle()
                compose.onNodeWithTag("prophet-profile-${source.profile}").performClick()
                compose.waitForIdle()
            }

            val intentCountBeforeClick = Intents.getIntents().size
            compose.onNodeWithText("↗ " + source.label).performScrollTo()
            compose.waitForIdle()
            compose.onNodeWithText("↗ " + source.label).performSemanticsAction(SemanticsActions.OnClick)
            compose.waitUntil(timeoutMillis = 5000) { Intents.getIntents().size > intentCountBeforeClick }
            compose.waitForIdle()

            val launchedIntents = Intents.getIntents()
            assertTrue("Kaynak düğmesi ACTION_VIEW başlatmadı: ${source.profile} / ${source.label}", launchedIntents.size > intentCountBeforeClick)
            val launched = launchedIntents.last()
            assertEquals(Intent.ACTION_VIEW, launched.action)
            assertEquals(source.url, launched.dataString)
        }
    } 
    @Test
    fun allahNameCounterStartsAtRequestedValueAndManualButtonsWork() {
        compose.waitForIdle()
        compose.onNodeWithTag("home-sections-list")
            .performScrollToNode(hasTestTag("section-Allah"))
        compose.onNodeWithTag("section-Allah").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("SEÇİLİ İSİM").fetchSemanticsNode()
        compose.onNodeWithText("4.335.660 tekrar").assertExists()
        compose.onNodeWithText("+ 1").performClick()
        compose.onNodeWithText("4.335.661 tekrar").assertExists()
        compose.onNodeWithText("− 1").performClick()
        compose.onNodeWithText("4.335.660 tekrar").assertExists()
    }

    @Test
    fun zikirlerimEntriesStartAtRequestedCount() {
        compose.waitForIdle()
        // Seed deterministic test data before the feature screen is created.
        val zikirPrefs = compose.activity.getSharedPreferences(
            "ibadet_feature_Zikirlerim",
            android.content.Context.MODE_PRIVATE
        )
        assertTrue(
            "Zikir test verileri kaydedilemedi",
            zikirPrefs.edit()
                .clear()
                .putString(
                    "dhikr_names",
                    listOf("Allah", "Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
                        .joinToString("\n")
                )
                .putInt("dhikr_baseline_version", 2)
                .commit()
        )
        // Recreate MainActivity so the screen reads the seeded preferences from a fresh state.
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()

        compose.onNodeWithTag("home-sections-list")
            .performScrollToNode(hasTestTag("section-Zikirlerim"))
        compose.onNodeWithTag("section-Zikirlerim").performClick()
        compose.onNodeWithTag("annual-catalog-ALLAHU EKBER").performClick()
        compose.onNodeWithTag("annual-catalog-1995").performClick()
        compose.onNodeWithTag("annual-catalog-OCAK").performClick()
        compose.onNodeWithTag("annual-day-1").performClick()
        compose.onNodeWithTag("dhikr-day-plus").performClick()
        compose.onNodeWithTag("annual-back").performClick()
        compose.onNodeWithTag("annual-back").performClick()
        compose.onNodeWithTag("annual-back").performClick()
        compose.onNodeWithTag("annual-back").performClick()
        compose.onNodeWithTag("annual-catalog-SÜBHANALLAH").performClick()
        compose.onNodeWithTag("annual-catalog-1995").performClick()
        compose.onNodeWithTag("annual-catalog-OCAK").performClick()
        compose.onNodeWithTag("annual-day-1").assertExists()
        val prefs = compose.activity.getSharedPreferences("ibadet_dhikr_years", android.content.Context.MODE_PRIVATE)
        assertTrue(prefs.getStringSet(dhikrDayKey("Allahu Ekber",1995,0,1),emptySet()).orEmpty().contains("1"))
        assertTrue(prefs.getStringSet(dhikrDayKey("Sübhanallah",1995,0,1),emptySet()).orEmpty().isEmpty())
    }

}
