package com.ibadet.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

class ProgressWidgetConfigureActivity : Activity() {
    private val sections = listOf(
        "Vakitler", "Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim",
        "Kur’an-ı Kerim", "Peygamberlerimiz", "Allah", "Canlı Yayın",
        "Notlarım", "Geçmişlerim", "Ramazanlarım",
        "Farz Namazlarımın Tesbihatları", "Takvimim", "Ayarlarım"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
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
            text = "Widget'ta görüntülenecek bölümü seç."
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 18)
        }, LinearLayout.LayoutParams(-1, -2))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sections)
        val selected = prefs.getString("widget_${widgetId}_section", "Zikirlerim") ?: "Zikirlerim"
        spinner.setSelection(sections.indexOf(selected).coerceAtLeast(0))
        layout.addView(spinner, LinearLayout.LayoutParams(-1, -2))
        layout.addView(Button(this).apply {
            text = "Kaydet"
            setOnClickListener {
                val section = spinner.selectedItem?.toString() ?: "Zikirlerim"
                prefs.edit().putString("widget_${widgetId}_section", section).apply()
                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                setResult(RESULT_OK, result)
                AllahDhikrWidgetProvider.refreshWidget(this@ProgressWidgetConfigureActivity, widgetId)
                finish()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        setContentView(layout)
    }
}
