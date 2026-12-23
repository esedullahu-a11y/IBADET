package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAudioSourcesTest {
    @Test
    fun reciterCatalogUsesUniqueEveryAyahFoldersAndValidVerseUrls() {
        assertEquals(30, quranReciters.size)
        assertEquals(quranReciters.size, quranReciters.map { it.folder }.toSet().size)
        assertTrue(quranReciters.all { it.name.isNotBlank() && it.folder.isNotBlank() })

        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            quranVerseAudioUrl(DEFAULT_QURAN_AUDIO_FOLDER, 1, 1)
        )
        assertEquals(
            "https://everyayah.com/data/Abdul_Basit_Mujawwad_128kbps/114006.mp3",
            quranVerseAudioUrl("Abdul_Basit_Mujawwad_128kbps", 114, 6)
        )
        assertTrue(quranReciters.any { it.folder == "Fares_Abbad_64kbps" })
        assertTrue(quranReciters.any { it.folder == "Hudhaify_128kbps" })
        assertTrue(quranReciters.any { it.name == "Ibrahim Akhdar" && it.folder == "Ibrahim_Akhdar_32kbps" })
    }

    @Test
    fun mustafaIsmailIsImmediatelyFollowedBySaoodAshShuraym() {
        val mustafaIndex = quranReciters.indexOfFirst { it.folder == "Mustafa_Ismail_48kbps" }
        assertEquals(23, mustafaIndex)
        assertEquals(
            QuranReciterOption("Saood bin Ibraaheem Ash-Shuraym", "Saood_ash-Shuraym_128kbps"),
            quranReciters[mustafaIndex + 1]
        )
    }

    @Test
    fun incompleteMustafaIsmailCatalogIsClearlyLabeledAndUsesAlafasyFallback() {
        val mustafa = quranReciters.single { it.folder == "Mustafa_Ismail_48kbps" }
        assertTrue(mustafa.name.contains("kısmi kayıt"))
        assertEquals(DEFAULT_QURAN_AUDIO_FOLDER, quranAudioFallbackFolder(mustafa.folder, true))
    }

    @Test
    fun fallbackIsUsedOnlyForNonDefaultFailedRecitersAndOnlyOnce() {
        assertEquals(DEFAULT_QURAN_AUDIO_FOLDER, quranAudioFallbackFolder("Missing_Reciter", true))
        assertEquals(null, quranAudioFallbackFolder(DEFAULT_QURAN_AUDIO_FOLDER, true))
        assertEquals(null, quranAudioFallbackFolder("Missing_Reciter", false))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidSurahNumberCannotCreateAnAudioUrl() {
        quranVerseAudioUrl(DEFAULT_QURAN_AUDIO_FOLDER, 115, 1)
    }
}
