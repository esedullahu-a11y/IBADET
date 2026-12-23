package com.ibadet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * These two pairs are intentionally executed by the CI script around a real
 * force-stop and emulator reboot. The regular instrumentation suite excludes
 * this class because verification must happen only after the lifecycle event.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class ManualDeviceLifecycleTest

@RunWith(AndroidJUnit4::class)
@ManualDeviceLifecycleTest
class CounterHistoryDeviceLifecycleTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun writeBeforeAppProcessStop() {
        val prefs = context.getSharedPreferences("ibadet_counter_history", 0)
        prefs.edit().clear().commit()
        CounterHistoryStore.recordChange(
            context, "Zikirlerim", "ProcessStopDurability", 17, 29,
            source = "APP", timestamp = 1_900_000_000_001L
        )
        val session = CounterHistoryStore.session(context, "Zikirlerim", "ProcessStopDurability")
        assertNotNull(session)
        assertEquals(17, session!!.startValue)
        assertEquals(29, session.currentValue)
        assertEquals(12, session.plusTotal)
        assertTrue(prefs.edit().commit())
    }

    @Test
    fun verifyAfterAppProcessStop() {
        val session = CounterHistoryStore.session(context, "Zikirlerim", "ProcessStopDurability")
        assertNotNull("Uygulama süreci kapatıldıktan sonra aktif oturum kayboldu", session)
        assertEquals(17, session!!.startValue)
        assertEquals(29, session.currentValue)
        assertEquals(12, session.plusTotal)
        val movement = CounterHistoryStore.history(
            context, "Zikirlerim", "ProcessStopDurability"
        ).firstOrNull { it.source == "APP" }
        assertNotNull("Uygulama kapatıldıktan sonra sayaç geçmişi kayboldu", movement)
        assertEquals(1_900_000_000_001L, movement!!.timestamp)
        assertEquals(17, movement.before)
        assertEquals(29, movement.after)
    }

    @Test
    fun writeBeforeDeviceReboot() {
        val prefs = context.getSharedPreferences("ibadet_counter_history", 0)
        prefs.edit().clear().commit()
        CounterHistoryStore.recordChange(
            context, "Namazlarım", "RebootDurability", 200, 205,
            source = "WIDGET", timestamp = 1_900_000_100_001L
        )
        CounterHistoryStore.recordChange(
            context, "Namazlarım", "RebootDurability", 205, 203,
            source = "APP", timestamp = 1_900_000_100_002L
        )
        val session = CounterHistoryStore.session(context, "Namazlarım", "RebootDurability")
        assertNotNull(session)
        assertEquals(200, session!!.startValue)
        assertEquals(203, session.currentValue)
        assertEquals(5, session.plusTotal)
        assertEquals(2, session.minusTotal)
        assertTrue(prefs.edit().commit())
    }

    @Test
    fun verifyAfterDeviceReboot() {
        val session = CounterHistoryStore.session(context, "Namazlarım", "RebootDurability")
        assertNotNull("Telefon yeniden başladıktan sonra aktif oturum kayboldu", session)
        assertEquals(200, session!!.startValue)
        assertEquals(203, session.currentValue)
        assertEquals(5, session.plusTotal)
        assertEquals(2, session.minusTotal)

        val movements = CounterHistoryStore.history(context, "Namazlarım", "RebootDurability")
            .filter { it.source == "APP" || it.source == "WIDGET" }
        assertEquals(2, movements.size)
        assertEquals(setOf("APP", "WIDGET"), movements.map { it.source }.toSet())
        assertEquals(setOf(1_900_000_100_001L, 1_900_000_100_002L),
            movements.map { it.timestamp }.toSet())
    }
}
