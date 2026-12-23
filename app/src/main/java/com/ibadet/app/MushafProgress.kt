package com.ibadet.app

/**
 * Page mapping for the three selectable Mushaf editions in Hatimlerim.
 *
 * Turkey follows the Diyanet publication criterion: juz endings at multiples
 * of 20, with the final Mushaf page at 604.
 * Madinah uses the common 604-page Madinah Mushaf juz markers.
 * The verified Mushaf Makkah digital edition uses the Madinah pagination;
 * therefore its page map intentionally matches Madinah rather than inventing
 * a separate, unsupported page layout.
 */
enum class MushafEdition(val storageKey: String, val displayName: String) {
    TURKEY("TURKEY", "Türkiye Mushafı"),
    MADINAH("MADINAH", "Medine Mushafı"),
    MAKKAH("MAKKAH", "Mekke Mushafı");

    companion object {
        fun fromStorage(value: String?): MushafEdition =
            entries.firstOrNull { it.storageKey == value } ?: TURKEY
    }
}

object MushafProgress {
    const val TOTAL_PAGES = 604
    const val TOTAL_JUZ = 30

    // First printed page on which each juz begins in the common Madinah layout.
    // A boundary page can contain the end of one juz and the beginning of the next.
    private val madinahStarts = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun pagesForJuz(juz: Int, edition: MushafEdition): IntRange {
        require(juz in 1..TOTAL_JUZ) { "Cüz numarası 1 ile 30 arasında olmalıdır." }
        return when (edition) {
            MushafEdition.TURKEY -> {
                val first = (juz - 1) * 20 + 1
                val last = if (juz == TOTAL_JUZ) TOTAL_PAGES else juz * 20
                first..last
            }
            MushafEdition.MADINAH, MushafEdition.MAKKAH -> {
                val first = madinahStarts[juz - 1]
                val last = if (juz == TOTAL_JUZ) TOTAL_PAGES else madinahStarts[juz] 
                first..last
            }
        }
    }

    fun pageCount(juz: Int, edition: MushafEdition): Int =
        pagesForJuz(juz, edition).count()

    fun isJuzComplete(juz: Int, edition: MushafEdition, readPages: Set<Int>): Boolean {
        val pages = pagesForJuz(juz, edition)
        return pages.all { it in readPages }
    }

    fun completedJuzCount(edition: MushafEdition, completedByJuz: Map<Int, Set<Int>>): Int =
        (1..TOTAL_JUZ).count { juz ->
            isJuzComplete(juz, edition, completedByJuz[juz].orEmpty())
        }

    fun isHatimComplete(edition: MushafEdition, completedByJuz: Map<Int, Set<Int>>): Boolean =
        completedJuzCount(edition, completedByJuz) == TOTAL_JUZ
}
