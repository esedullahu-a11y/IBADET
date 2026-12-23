package com.ibadet.app

import android.media.MediaPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class QuranAudioPlaybackTest {
    @Test
    fun allThirtyReciterSourcesProvidePlayableFirstVerseAudio() {
        assertEquals(30, quranReciters.size)
        quranReciters.forEach { reciter ->
            assertAudioPreparesAndStarts(
                reciter.name,
                quranVerseAudioUrl(reciter.folder, 1, 1)
            )
        }
    }

    @Test
    fun missingMustafaIsmailVerseFallsBackToPlayableAlafasyAudio() {
        val mustafa = quranReciters.single { it.folder == "Mustafa_Ismail_48kbps" }
        val sourceUrl = quranVerseAudioUrl(mustafa.folder, 3, 1)
        val player = MediaPlayer()
        val latch = CountDownLatch(1)
        val error = AtomicInteger(0)
        var prepared = false
        try {
            player.setOnPreparedListener {
                prepared = true
                latch.countDown()
            }
            player.setOnErrorListener { _, what, extra ->
                error.set(what * 1000 + extra)
                latch.countDown()
                true
            }
            player.setDataSource(sourceUrl)
            player.prepareAsync()
            assertTrue(
                "Mustafa Ismail 3:1 check did not finish within 25 seconds: $sourceUrl",
                latch.await(25, TimeUnit.SECONDS)
            )
            if (prepared) {
                assertTrue("Mustafa Ismail 3:1 returned an empty stream", player.duration > 0)
                player.start()
                assertTrue("Mustafa Ismail 3:1 did not start", player.isPlaying)
            } else {
                val fallbackFolder = quranAudioFallbackFolder(mustafa.folder, allowFallback = true)
                assertEquals(
                    "Missing Mustafa Ismail verse must select Alafasy fallback (MediaPlayer error ${error.get()})",
                    DEFAULT_QURAN_AUDIO_FOLDER,
                    fallbackFolder
                )
                assertAudioPreparesAndStarts(
                    "Alafasy fallback for Mustafa Ismail 3:1",
                    quranVerseAudioUrl(fallbackFolder!!, 3, 1)
                )
            }
        } finally {
            runCatching { player.stop() }
            player.release()
        }
    }

    @Test
    fun failedSelectedReciterAutomaticallyFallsBackToPlayableAlafasyAudio() {
        // Model the selected source's onError callback; the fallback policy is
        // exercised independently of emulator-specific loopback networking.
        val failedSourceFolder = "__ibadet_missing_reciter_test__"
        val fallbackFolder = quranAudioFallbackFolder(
            failedSourceFolder,
            allowFallback = true
        )
        assertNotNull("Fallback was not selected after the source failed", fallbackFolder)
        assertEquals(DEFAULT_QURAN_AUDIO_FOLDER, fallbackFolder)
        assertAudioPreparesAndStarts(
            "Alafasy fallback",
            quranVerseAudioUrl(fallbackFolder!!, 1, 1)
        )
        assertFalse(
            "A fallback failure must not start another fallback loop",
            quranAudioFallbackFolder(fallbackFolder, allowFallback = false) != null
        )
    }

    private fun assertAudioPreparesAndStarts(label: String, url: String) {
        val player = MediaPlayer()
        val latch = CountDownLatch(1)
        val error = AtomicInteger(0)
        var prepared = false
        try {
            player.setOnPreparedListener {
                prepared = true
                latch.countDown()
            }
            player.setOnErrorListener { _, what, extra ->
                error.set(what * 1000 + extra)
                latch.countDown()
                true
            }
            player.setDataSource(url)
            player.prepareAsync()
            assertTrue("$label did not prepare within 25 seconds: $url", latch.await(25, TimeUnit.SECONDS))
            assertTrue("$label audio failed to decode (MediaPlayer error ${error.get()}): $url", prepared)
            assertTrue("$label returned an empty audio stream: $url", player.duration > 0)
            player.start()
            assertTrue("$label did not start playback: $url", player.isPlaying)
        } finally {
            runCatching { player.stop() }
            player.release()
        }
    }
}
