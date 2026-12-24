package com.ibadet.app

import android.content.Context
import java.util.Locale

/** Color choices affect appearance only; prayer identities and timing stay unchanged. */
internal data class PrayerCardPalette(
    val id: String, val title: String, val background: Long, val header: Long,
    val metric: Long, val outline: Long, val ink: Long, val headerInk: Long = 0xFFFFFFFF
)

internal object PrayerCardColors {
    const val KEY = "prayer_card_color"
    const val DEFAULT = "white_green_blue"
    val options = listOf(
        PrayerCardPalette("turquoise_white", "Turkuaz • Beyaz", 0xFFF7FFFD, 0xFF087F73, 0xFFC8F3E9, 0xFF85CFC2, 0xFF102E2A),
        PrayerCardPalette(DEFAULT, "Beyaz • Yeşil • Mavi", 0xFFFFFFFF, 0xFF186A48, 0xFFDCEEFF, 0xFF8FC1D5, 0xFF153849),
        PrayerCardPalette("turquoise_green", "Turkuaz • Yeşil", 0xFFEFFCF7, 0xFF086B65, 0xFFBCE8C5, 0xFF7CC8AA, 0xFF133E30),
        PrayerCardPalette("sun", "Sarı • Turuncu", 0xFFFFFAE7, 0xFF9D4F08, 0xFFFFE49B, 0xFFE8B464, 0xFF452600),
        PrayerCardPalette("black_white", "Siyah • Beyaz", 0xFFFFFFFF, 0xFF202124, 0xFFE8E8E8, 0xFF9C9C9C, 0xFF202124),
        PrayerCardPalette("blue_white", "Mavi • Beyaz", 0xFFF4FAFF, 0xFF164F91, 0xFFD9EBFF, 0xFF91B8E4, 0xFF18375B),
        PrayerCardPalette("green_white", "Yeşil • Beyaz", 0xFFF8FFF6, 0xFF286128, 0xFFDDF0CE, 0xFF95C28A, 0xFF183E19),
        PrayerCardPalette("orange_white", "Turuncu • Beyaz", 0xFFFFF8F0, 0xFFAA490B, 0xFFFFDFC3, 0xFFEDB084, 0xFF522800),
        PrayerCardPalette("navy_gold", "Lacivert • Altın", 0xFFFFFBEF, 0xFF183755, 0xFFF5E2AA, 0xFFC6A84D, 0xFF293744),
        PrayerCardPalette("purple_pink", "Mor • Pembe", 0xFFFFF7FD, 0xFF693B82, 0xFFF0D9F2, 0xFFC6A1D4, 0xFF48234C),
        PrayerCardPalette("pink_white", "Pembe • Beyaz", 0xFFFFF8FB, 0xFF963B68, 0xFFFFDCEB, 0xFFE3A7C7, 0xFF572844),
        PrayerCardPalette("brown_cream", "Kahve • Krem", 0xFFFFFAF1, 0xFF785137, 0xFFF2E0CA, 0xFFCDB095, 0xFF483022),
        PrayerCardPalette("black_gold", "Siyah • Altın", 0xFFFFF9E9, 0xFF252525, 0xFFFFE8A8, 0xFFC4AB63, 0xFF36301E),
        PrayerCardPalette("blue_turquoise", "Mavi • Turkuaz", 0xFFF0FCFF, 0xFF175E83, 0xFFBFECE9, 0xFF75BEC6, 0xFF143F52),
        PrayerCardPalette("gray_yellow", "Gri • Sarı", 0xFFF5F6F7, 0xFF444F58, 0xFFFFEDB0, 0xFFC6B369, 0xFF2D3438)
    )
    val kerahat = PrayerCardPalette("kerahat", "Kerahat", 0xFFFFF3F3, 0xFFC81925, 0xFFFFD5D8, 0xFFF4A0A6, 0xFF102E2A)
    fun find(id: String?): PrayerCardPalette = options.firstOrNull { it.id == id } ?: options.first { it.id == DEFAULT }
    fun forCard(id: String?, isKerahat: Boolean): PrayerCardPalette = if (isKerahat) kerahat else find(id)
    fun load(context: Context): String = find(context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString(KEY, DEFAULT)).id
    fun save(context: Context, id: String) {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).edit().putString(KEY, find(id).id).apply()
        PrayerWidgetProvider.refreshAll(context)
    }
}

internal object PrayerCardNames {
    private const val PREFIX = "prayer_card_name_"
    fun normalize(value: String): String = value.trim().replace(Regex("\\s+"), " ").uppercase(Locale("tr", "TR")).take(48)
    fun load(context: Context, name: String): String? =
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString(PREFIX + name, null)?.takeIf { it.isNotBlank() }
    fun all(context: Context): Map<String, String> = PrayerCardThemes.displayOrder.mapNotNull { name -> load(context, name)?.let { name to it } }.toMap()
    fun save(context: Context, name: String, value: String) {
        require(name in PrayerCardThemes.displayOrder)
        val editor = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).edit()
        val normalized = normalize(value)
        if (normalized.isBlank()) editor.remove(PREFIX + name) else editor.putString(PREFIX + name, normalized)
        editor.apply()
        PrayerWidgetProvider.refreshAll(context)
    }
    fun lines(text: String): String {
        val words = text.split(" ")
        if (words.size < 2) return text
        val split = (1 until words.size).minByOrNull { kotlin.math.abs(words.take(it).joinToString(" ").length - words.drop(it).joinToString(" ").length) } ?: 1
        return words.take(split).joinToString(" ") + "\n" + words.drop(split).joinToString(" ")
    }
}
