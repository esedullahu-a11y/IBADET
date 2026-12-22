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
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UniversalWidgetSizeTest {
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
}
