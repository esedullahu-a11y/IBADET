package com.ibadet.app

import java.util.Locale

object PrayerCardThemes {
    const val SOFT = "soft"
    const val DETAILED = "detailed"

    data class Option(val id: String, val title: String, val description: String)

    val options = listOf(
        Option(SOFT, "Tema 1 • Sade", "Başlangıç / Bitiş ve saat-dakika sayaçları"),
        Option(DETAILED, "Tema 2 • Ayrıntılı", "Başlangıç saati / Bitiş saati ve saniyeli sayaçlar")
    )

    val displayOrder = listOf(
        "SEHER", "İMSAK", "SABAH", "GÜNEŞ KERAHATİ", "İŞRAK",
        "ÖĞLEN ÖNCESİ KERAHATİ", "ÖĞLEN", "İKİNDİ",
        "AKŞAM ÖNCESİ KERAHATİ", "AKŞAM", "EVVABİN",
        "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
    )

    fun titleFor(name: String): String = when (name) {
        "SEHER" -> "SEHER VAKTİ"
        "İMSAK" -> "İMSAK VAKTİ"
        "SABAH" -> "SABAH NAMAZI\nVAKTİ"
        "GÜNEŞ KERAHATİ" -> "KERAHAT VE GÜNEŞ VAKTİ"
        "İŞRAK" -> "İŞRAK NAMAZI\nVAKTİ"
        "ÖĞLEN ÖNCESİ KERAHATİ" -> "KERAHAT VAKTİ ÖĞLEN NAMAZI ÖNCESİ"
        "ÖĞLEN" -> "ÖĞLEN NAMAZI\nVAKTİ"
        "İKİNDİ" -> "İKİNDİ NAMAZI\nVAKTİ"
        "AKŞAM ÖNCESİ KERAHATİ" -> "KERAHAT VAKTİ AKŞAM NAMAZI ÖNCESİ"
        "AKŞAM" -> "AKŞAM NAMAZI\nVAKTİ"
        "EVVABİN" -> "EVVABİN NAMAZI VAKTİ"
        "YATSI" -> "YATSI NAMAZI VAKTİ"
        "VİTİR" -> "VİTİR NAMAZI VAKTİ"
        "KABİR NUR" -> "KABİR NUR NAMAZI"
        "TEHECCÜD" -> "TEHECCÜD VAKTİ"
        else -> name
    }

    fun formatDuration(durationMillis: Long, themeId: String): String {
        val totalSeconds = (durationMillis.coerceAtLeast(0L) / 1_000L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (themeId == DETAILED) {
            String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", hours, minutes)
        }
    }
}
