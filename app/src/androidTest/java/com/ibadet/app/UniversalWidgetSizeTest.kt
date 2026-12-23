package com.ibadet.app

import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Button
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UniversalWidgetSizeTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearCounterHistory() {
        context.getSharedPreferences("ibadet_counter_history", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("ibadet_widget_actions", android.content.Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun launcherSizesUseResponsivePolicies() {
        val oneByOne = universalWidgetSizeFor(70, 70)
        assertTrue(oneByOne.tiny)
        assertTrue(oneByOne.compact)

        val twoByTwo = universalWidgetSizeFor(140, 140)
        assertFalse(twoByTwo.tiny)
        assertFalse(twoByTwo.compact)

        val threeByThree = universalWidgetSizeFor(210, 210)
        assertFalse(threeByThree.tiny)
        assertFalse(threeByThree.compact)

        val fourByFour = universalWidgetSizeFor(280, 280)
        assertFalse(fourByFour.tiny)
        assertFalse(fourByFour.compact)

        val fiveByFive = universalWidgetSizeFor(350, 350)
        assertFalse(fiveByFive.tiny)
        assertFalse(fiveByFive.compact)

        val wideTwoByThree = universalWidgetSizeFor(210, 140)
        assertFalse(wideTwoByThree.tiny)
        assertFalse(wideTwoByThree.compact)
    }

    @Test
    fun widgetConfigurationCoversEveryMainSectionAndPrayerCategory() {
        val expectedSections = setOf(
            "Vakitler", "Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim",
            "Kur’an-ı Kerim", "Peygamberlerimiz", "Allah", "Canlı Yayın",
            "Notlarım", "Geçmişlerim", "Ramazanlarım",
            "Farz Namazlarımın Tesbihatları", "Takvimim", "Ayarlarım",
            "Başlık Görünümleri", "Widget İşlem Geçmişi"
        )
        assertEquals(expectedSections, widgetConfigSections.toSet())
        assertEquals(widgetConfigSections.size, widgetConfigSections.distinct().size)
        assertEquals("Genel", widgetPrayerCategoryForItem("Genel"))
        widgetPrayerCategories.filter { it != "Genel" }.forEach { category ->
            assertEquals(category, widgetPrayerCategoryForItem(category))
        }
        assertEquals("Genel", widgetPrayerCategoryForItem("Bilinmeyen kategori"))
    }

    @Test
    fun everyWidgetSectionRoutesCorrectlyAndUsesOnlyItsMatchingCounterType() {
        widgetConfigSections.forEach { section ->
            assertEquals(
                if (section == "Vakitler") null else section,
                widgetSectionOpenTarget(section)
            )
        }
        val plus = "com.ibadet.app.action.ALLAH_DHIKR_PLUS"
        val minus = "com.ibadet.app.action.ALLAH_DHIKR_MINUS"
        assertEquals("ZIKIR_PLUS", widgetOperationFor("Zikirlerim", plus))
        assertEquals("ZIKIR_MINUS", widgetOperationFor("Zikirlerim", minus))
        assertEquals("ZIKIR_PLUS", widgetOperationFor("Allah", plus))
        assertEquals("ZIKIR_MINUS", widgetOperationFor("Allah", minus))
        assertEquals("COUNTER_PLUS", widgetOperationFor("Farz Namazlarımın Tesbihatları", plus))
        assertEquals("COUNTER_MINUS", widgetOperationFor("Farz Namazlarımın Tesbihatları", minus))
        listOf("Namazlarım", "Hatimlerim", "Oruçlarım").forEach { section ->
            assertEquals("TRACK_PLUS", widgetOperationFor(section, plus))
            assertEquals("TRACK_MINUS", widgetOperationFor(section, minus))
        }
        assertEquals("RAMADAN_PLUS", widgetOperationFor("Ramazanlarım", plus))
        assertEquals("RAMADAN_MINUS", widgetOperationFor("Ramazanlarım", minus))
        listOf("Vakitler", "Kur’an-ı Kerim", "Peygamberlerimiz", "Canlı Yayın",
            "Notlarım", "Geçmişlerim", "Takvimim", "Ayarlarım",
            "Başlık Görünümleri", "Widget İşlem Geçmişi").forEach { section ->
            assertEquals(null, widgetOperationFor(section, plus))
            assertEquals(null, widgetOperationFor(section, minus))
        }
    }

    @Test
    fun universalWidgetLayoutHasHeadingImageTextAndCounterControls() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.widget_allah, null, false)
        assertNotNull(root.findViewById<ImageView>(R.id.allah_widget_heading_image))
        assertNotNull(root.findViewById<TextView>(R.id.allah_widget_heading_text))
        assertNotNull(root.findViewById<TextView>(R.id.allah_widget_title))
        assertNotNull(root.findViewById<TextView>(R.id.allah_widget_name))
        assertNotNull(root.findViewById<TextView>(R.id.allah_widget_count))
        assertNotNull(root.findViewById<Button>(R.id.allah_widget_plus))
        assertNotNull(root.findViewById<Button>(R.id.allah_widget_minus))
    }
    @Test
    fun universalWidgetUsesTheSameSixPalettesAsTheApp() {
        val ids = listOf("emerald", "mint", "night", "purple", "gold", "ocean")
        val palettes = ids.map { universalWidgetPaletteFor(it) }
        assertEquals(6, palettes.distinct().size)
        assertEquals(universalWidgetPaletteFor("emerald"), universalWidgetPaletteFor("unknown"))
        assertEquals(0xFF101B2A.toInt(), universalWidgetPaletteFor("night").background)
        assertEquals(0xFF1B2A3D.toInt(), universalWidgetPaletteFor("night").surface)
        assertEquals(0xFF315C91.toInt(), universalWidgetPaletteFor("night").primary)
        assertEquals(0xFFF5F0E4.toInt(), universalWidgetPaletteFor("gold").onSurface)
    }

    @Test
    fun widgetCounterSummaryReadsTheSameSharedValueWrittenByTheApp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val zikirPrefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", android.content.Context.MODE_PRIVATE)
        zikirPrefs.edit().putInt("dhikr_Allahu Ekber", 1234).commit()

        val displayed = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Zikirlerim", "Allahu Ekber")
        assertEquals(java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr", "TR")).format(1234), displayed)

        val tesbihatPrefs = context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", android.content.Context.MODE_PRIVATE)
        tesbihatPrefs.edit().putInt("counter_Sabah", 27).commit()
        assertEquals("Tamamlanan: 27", AllahDhikrWidgetProvider.widgetSummaryFor(context, "Farz Namazlarımın Tesbihatları", "Sabah"))

        zikirPrefs.edit().remove("dhikr_Allahu Ekber").commit()
        tesbihatPrefs.edit().remove("counter_Sabah").commit()
    }

    @Test
    fun approvedWidgetDhikrActionUpdatesAppDataAndWidgetSummary() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", android.content.Context.MODE_PRIVATE)
        val item = "IkiYonTestZikri"
        prefs.edit().putInt("dhikr_" + item, 40).commit()

        val id = WidgetActionStore.enqueue(context, "Zikirlerim", "ZIKIR_PLUS", item)
        val pending = WidgetActionStore.action(context, id)!!
        assertEquals("BEKLIYOR", pending.decision)
        assertEquals(40, prefs.getInt("dhikr_" + item, -1))
        assertTrue(WidgetActionStore.pending(context).any { it.id == id })

        assertTrue(applyApprovedWidgetCounterAction(context, pending))

        assertEquals(41, prefs.getInt("dhikr_" + item, -1))
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, id)!!.decision)
        assertTrue(WidgetActionStore.action(context, id)!!.applied)
        assertFalse(WidgetActionStore.pending(context).any { it.id == id })
        assertEquals(
            java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr", "TR")).format(41),
            AllahDhikrWidgetProvider.widgetSummaryFor(context, "Zikirlerim", item).substringBefore("\nOturum:")
        )
        assertFalse(applyApprovedWidgetCounterAction(context, WidgetActionStore.action(context, id)!!))
        assertEquals(41, prefs.getInt("dhikr_" + item, -1))

        prefs.edit().remove("dhikr_" + item).commit()
    }

    @Test
    fun approvedWidgetTesbihatActionUpdatesAppDataAndWidgetSummary() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", android.content.Context.MODE_PRIVATE)
        val item = "IkiYonTestSabah"
        prefs.edit().putInt("counter_" + item, 8).commit()

        val id = WidgetActionStore.enqueue(
            context, "Farz Namazlarımın Tesbihatları", "COUNTER_PLUS", item
        )
        val pending = WidgetActionStore.action(context, id)!!
        assertEquals(8, prefs.getInt("counter_" + item, -1))
        assertTrue(applyApprovedWidgetCounterAction(context, pending))

        assertEquals(9, prefs.getInt("counter_" + item, -1))
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, id)!!.decision)
        assertEquals(
            "Tamamlanan: 9",
            AllahDhikrWidgetProvider.widgetSummaryFor(
                context, "Farz Namazlarımın Tesbihatları", item
            ).substringBefore("\nOturum:")
        )

        prefs.edit().remove("counter_" + item).commit()
    }

}
