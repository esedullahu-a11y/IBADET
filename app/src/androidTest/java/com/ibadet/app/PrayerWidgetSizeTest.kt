package com.ibadet.app

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class PrayerWidgetSizeTest {
private fun canonicalNameForWidgetKey(key: String): String = when (key) {
    "seher" -> "SEHER"
    "imsak" -> "İMSAK"
    "sabah" -> "SABAH"
    "gunes_vakti" -> "GÜNEŞ"
    "israk" -> "İŞRAK"
    "oglen_kerahat" -> "ÖĞLEN KERAHATİ"
    "oglen" -> "ÖĞLEN"
    "ikindi" -> "İKİNDİ"
    "aksam_kerahat" -> "AKŞAM KERAHATİ"
    "aksam" -> "AKŞAM"
    "evvabin" -> "EVVABİN"
    "yatsi" -> "YATSI"
    "vitr" -> "VİTİR"
    "kabir_nur" -> "KABİR NUR"
    "teheccud" -> "TEHECCÜD"
    else -> error("Unknown widget key: $key")
}
