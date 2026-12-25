package com.ibadet.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

internal val widgetConfigSections = listOf(
    "Vakitler", "Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim",
    "Kur’an-ı Kerim", "Peygamberlerimiz", "Allah", "Canlı Yayın",
    "Notlarım", "Geçmişlerim", "Ramazanlarım",
    "Farz Namazlarımın Tesbihatları", "Takvimim", "Ayarlarım",
    "Başlık Görünümleri", "Widget İşlem Geçmişi"
)

internal val widgetPrayerCategories = listOf(
    "Genel", "Farz • Sabah", "Farz • Öğlen", "Farz • İkindi", "Farz • Akşam", "Farz • Yatsı",
    "Sünnet • Sabah", "Sünnet • Öğlen ilk", "Sünnet • Öğlen son", "Sünnet • İkindi",
    "Sünnet • Akşam", "Sünnet • Yatsı ilk", "Sünnet • Yatsı son",
    "Nafile • Vitir", "Nafile • Cuma", "Nafile • Şükür", "Nafile • İşrak", "Nafile • Seher",
    "Nafile • Kadir", "Nafile • Miraç", "Nafile • Berat", "Nafile • Evvabin",
    "Nafile • Mevlid", "Nafile • Regaip", "Nafile • Teheccüd", "Nafile • Kabir Nur",
    "Nafile • Ramazan", "Nafile • Bayram"
)

internal fun widgetPrayerCategoryForItem(item: String): String =
    widgetPrayerCategories.firstOrNull { it == item } ?: "Genel"

class ProgressWidgetConfigureActivity : Activity() {
    private val sections = widgetConfigSections
    private val prayerCategories = widgetPrayerCategories

    private fun itemsFor(section: String): List<String> = when (section) {
        "Namazlarım" -> prayerCategories
        "Allah" -> widgetAllahNameOptions()
        "Zikirlerim" -> {
            val prefs = getSharedPreferences("ibadet_feature_Zikirlerim", MODE_PRIVATE)
            (prefs.getString("dhikr_names", null)?.split("\\n")?.filter { it.isNotBlank() }
                ?: listOf("Allah", "Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat"))
                .plus("Allah").distinct()
        }
        "Farz Namazlarımın Tesbihatları" -> listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
        "Hatimlerim" -> listOf("Kur’an sayfaları (1–604)") // stable legacy widget item; active format determines page limit
        "Oruçlarım" -> listOf("Oruç günleri")
        "Ramazanlarım" -> listOf("Ramazan günleri")
        else -> listOf("Genel içerik")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val prefs = getSharedPreferences("ibadet_progress_widget", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 24)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        layout.addView(TextView(this).apply {
            text = "İBADET WIDGET"
            textSize = 22f
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, -2))
        layout.addView(TextView(this).apply {
            text = "Widget'ta görüntülenecek bölümü ve içeriği seç."
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 18)
        }, LinearLayout.LayoutParams(-1, -2))
        val sectionSpinner = Spinner(this)
        sectionSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sections)
        val selectedSection = prefs.getString("widget_${widgetId}_section", "Zikirlerim") ?: "Zikirlerim"
        var currentSection = selectedSection
        sectionSpinner.setSelection(sections.indexOf(selectedSection).coerceAtLeast(0))
        layout.addView(sectionSpinner, LinearLayout.LayoutParams(-1, -2))
        val itemLabel = TextView(this).apply {
            text = "Alt içerik"
            textSize = 13f
            setPadding(0, 16, 0, 4)
        }
        layout.addView(itemLabel, LinearLayout.LayoutParams(-1, -2))
        val itemSpinner = Spinner(this)
        fun updateItems(section: String, selectedItem: String? = null) {
            val values = itemsFor(section)
            itemSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, values)
            itemSpinner.setSelection(values.indexOf(selectedItem).coerceAtLeast(0))
            itemLabel.visibility = if (values.size > 1 || section in listOf("Hatimlerim", "Oruçlarım", "Ramazanlarım")) View.VISIBLE else View.GONE
            itemSpinner.visibility = itemLabel.visibility
        }
        val initialItem = prefs.getString("widget_${widgetId}_item", "Allah")
        updateItems(selectedSection, initialItem)
        sectionSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (sections[position] != currentSection) {
                    currentSection = sections[position]
                    updateItems(currentSection)
                }
            }
        }
        layout.addView(itemSpinner, LinearLayout.LayoutParams(-1, -2))
        layout.addView(Button(this).apply {
            text = "Kaydet"
            setOnClickListener {
                val section = sectionSpinner.selectedItem?.toString() ?: "Zikirlerim"
                val item = itemSpinner.selectedItem?.toString() ?: ""
                prefs.edit()
                    .putString("widget_${widgetId}_section", section)
                    .putString("widget_${widgetId}_item", item)
                    .apply()
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                setResult(RESULT_OK, result)
                AllahDhikrWidgetProvider.refreshWidget(this@ProgressWidgetConfigureActivity, widgetId)
                finish()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        setContentView(layout)
    }
}
