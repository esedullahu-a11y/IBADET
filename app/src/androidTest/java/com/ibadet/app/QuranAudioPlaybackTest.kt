package com.ibadet.app

import android.media.MediaPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.InetAddress
import java.net.ServerSocket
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
        val missingFolder = "__ibadet_missing_reciter_test__"
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val responseThread = Thread {
            runCatching {
                server.accept().use { socket ->
                    socket.soTimeout = 5_000
                    val reader = socket.getInputStream().bufferedReader()
                    while (reader.readLine()?.isNotEmpty() == true) {
                        // Consume the request headers before sending the deterministic 404.
                    }
                    socket.getOutputStream().apply {
                        write(
                            "HTTP/1.1 404 Not Found\\r\\n" +
                                "Content-Length: 0\\r\\n" +
                                "Connection: close\\r\\n\\r\\n"
                                .toByteArray(Charsets.US_ASCII)
                        )
                        flush()
                    }
                }
            }
        }.apply { isDaemon = true; start() }

        val selectedSourceFailed = try {
            assertAudioFails(
                "http://127.0.0.1:${server.localPort}/$missingFolder/001001.mp3"
            )
        } finally {
            server.close()
            responseThread.join(1_000)
        }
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
