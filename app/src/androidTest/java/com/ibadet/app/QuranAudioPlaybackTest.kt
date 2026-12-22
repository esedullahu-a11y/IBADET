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
    fun allTwentyRecitersProvidePlayableFirstVerseAudio() {
        assertEquals(20, quranReciters.size)
        quranReciters.forEach { reciter ->
            assertAudioPreparesAndStarts(
                reciter.name,
                quranVerseAudioUrl(reciter.folder, 1, 1)
            )
        }
    }

    @Test
    fun failedSelectedReciterAutomaticallyFallsBackToPlayableAlafasyAudio() {
        // A closed loopback port fails deterministically; a nonexistent remote path may hang
        // while a CDN or proxy retries and does not reliably exercise MediaPlayer.onError.
        val missingFolder = "__ibadet_missing_reciter_test__"
        val missingSourceUrl = "http://127.0.0.1:1/$missingFolder/001001.mp3"
        val selectedSourceFailed = assertAudioFails(missingSourceUrl)
        assertTrue("The deliberately missing source unexpectedly played", selectedSourceFailed)

        val fallbackFolder = quranAudioFallbackFolder(missingFolder, allowFallback = true)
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

    private fun assertAudioFails(url: String): Boolean {
        val player = MediaPlayer()
        val latch = CountDownLatch(1)
        var prepared = false
        try {
            player.setOnPreparedListener {
                prepared = true
                latch.countDown()
            }
            player.setOnErrorListener { _, _, _ ->
                latch.countDown()
                true
            }
            try {
                player.setDataSource(url)
                player.prepareAsync()
            } catch (_: Exception) {
                return true
            }
            assertTrue("Missing source did not return or fail within 10 seconds: $url", latch.await(10, TimeUnit.SECONDS))
            return !prepared
        } finally {
            runCatching { player.stop() }
            player.release()
        }
    }
}
