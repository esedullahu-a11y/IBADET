package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerTimeEngineTest {
    @Test
    fun istanbulPrayerTimesAreChronologicalAndCurrentIntervalContainsNow() {
        val now = Instant.parse("2026-06-01T11:00:00Z").toEpochMilli()
        val state = PrayerTimeEngine.calculate(
            latitude = 41.0082,
            longitude = 28.9784,
            zoneId = ZoneId.of("Europe/Istanbul"),
            nowMillis = now
        )

        assertTrue(state.fajrMillis < state.sunriseMillis)
        assertTrue(state.sunriseMillis < state.dhuhrMillis)
        assertTrue(state.dhuhrMillis < state.asrMillis)
        assertTrue(state.asrMillis < state.maghribMillis)
        assertTrue(state.maghribMillis < state.ishaMillis)
        assertTrue(state.ishaMillis < state.tomorrowFajrMillis)
        assertTrue(state.currentStartMillis <= now)
        assertTrue(state.currentEndMillis > now)
        assertTrue(state.elapsedMillis >= 0L)
        assertTrue(state.remainingMillis > 0L)
    }

    @Test
    fun dailyScheduleHasAllRequestedEntriesAndSixtyMinuteKerahatPeriods() {
        val now = Instant.parse("2026-06-01T11:00:00Z").toEpochMilli()
        val state = PrayerTimeEngine.calculate(
            latitude = 41.0082,
            longitude = 28.9784,
            zoneId = ZoneId.of("Europe/Istanbul"),
            nowMillis = now
        )
        val entries = PrayerTimeEngine.dailyDisplayItems(state, now)
        assertEquals(
            listOf(
                "SEHER", "İMSAK", "SABAH", "GÜNEŞ", "İŞRAK",
                "ÖĞLEN KERAHATİ", "ÖĞLEN", "İKİNDİ",
                "AKŞAM KERAHATİ", "AKŞAM", "EVVABİN",
                "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
            ),
            entries.map { it.name }
        )
        val kerahat = entries.filter { it.isKerahat }
        assertEquals(3, kerahat.size)
        assertEquals(PrayerTimeEngine.formatClock(state.sunriseMillis), entries.first { it.name == "GÜNEŞ" }.timeText)
        assertTrue(entries.first { it.name == "GÜNEŞ" }.detailText.startsWith("KERAHAT VAKTİ ZAMANI:"))
        assertEquals("SEHER", entries.first().name)
        assertTrue(kerahat.filterNot { it.name == "GÜNEŞ" }.all { it.timeText.contains(" – ") })
        assertEquals(60L * 60_000L, kerahat.first { it.name == "GÜNEŞ" }.endMillis!! - kerahat.first { it.name == "GÜNEŞ" }.startMillis!!)
        assertEquals(60L * 60_000L, kerahat.first { it.name == "ÖĞLEN KERAHATİ" }.endMillis!! - kerahat.first { it.name == "ÖĞLEN KERAHATİ" }.startMillis!!)
        assertEquals(60L * 60_000L, kerahat.first { it.name == "AKŞAM KERAHATİ" }.endMillis!! - kerahat.first { it.name == "AKŞAM KERAHATİ" }.startMillis!!)
        assertEquals("UYUMADAN ÖNCE", entries.first { it.name == "KABİR NUR" }.timeText)
        assertTrue(entries.any { it.name == "GÜNEŞ" })
        assertEquals(PrayerTimeEngine.formatClock(state.sunriseMillis + 60L * 60_000L), entries.first { it.name == "İŞRAK" }.timeText)
        assertEquals(
            PrayerTimeEngine.formatClock(state.maghribMillis) + " – " + PrayerTimeEngine.formatClock(state.ishaMillis),
            entries.first { it.name == "EVVABİN" }.timeText
        )
        assertEquals(
            PrayerTimeEngine.formatClock(state.ishaMillis) + " – " + PrayerTimeEngine.formatClock(state.tomorrowFajrMillis),
            entries.first { it.name == "VİTİR" }.timeText
        )
    }

    @Test
    fun kerahatCountdownShowsTimeUntilStartThenUntilEndAndStopsAtZero() {
        val start = 10_000_000L
        val end = start + 60L * 60_000L

        val before = PrayerTimeEngine.kerahatCountdown(start, end, start - 1L)
        assertEquals("Başlamasına", before.phaseText)
        assertEquals(1L, before.remainingMillis)
        assertTrue(before.isCounting)

        val atStart = PrayerTimeEngine.kerahatCountdown(start, end, start)
        assertEquals("Bitişine", atStart.phaseText)
        assertEquals(60L * 60_000L, atStart.remainingMillis)
        assertTrue(atStart.isCounting)

        val during = PrayerTimeEngine.kerahatCountdown(start, end, start + 30L * 60_000L)
        assertEquals("Bitişine", during.phaseText)
        assertEquals(30L * 60_000L, during.remainingMillis)
        assertTrue(during.isCounting)

        val lastSecond = PrayerTimeEngine.kerahatCountdown(start, end, end - 1L)
        assertEquals("Bitişine", lastSecond.phaseText)
        assertEquals(1L, lastSecond.remainingMillis)
        assertTrue(lastSecond.isCounting)

        val atEnd = PrayerTimeEngine.kerahatCountdown(start, end, end)
        assertEquals("Kerahat vakti sona erdi.", atEnd.phaseText)
        assertEquals(0L, atEnd.remainingMillis)
        assertEquals(false, atEnd.isCounting)

        val afterEnd = PrayerTimeEngine.kerahatCountdown(start, end, end + 5_000L)
        assertEquals("Kerahat vakti sona erdi.", afterEnd.phaseText)
        assertEquals(0L, afterEnd.remainingMillis)
        assertEquals(false, afterEnd.isCounting)
    }

    @Test
    fun appScheduleCountdownTextChangesAtTheStartAndEndOfEachKerahatPeriod() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 22, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val periods = PrayerTimeEngine.kerahatPeriods(state.sunriseMillis, state.dhuhrMillis, state.maghribMillis)

        periods.forEach { period ->
            val itemName = when (period.name) { "GÜNEŞ KERAHATİ" -> "GÜNEŞ"; "ÖĞLEN ÖNCESİ KERAHATİ" -> "ÖĞLEN KERAHATİ"; "AKŞAM ÖNCESİ KERAHATİ" -> "AKŞAM KERAHATİ"; else -> period.name }
            val before = PrayerTimeEngine.dailyDisplayItems(state, period.startMillis - 1_000L)
                .first { it.name == itemName }
            val active = PrayerTimeEngine.dailyDisplayItems(state, period.startMillis)
                .first { it.name == itemName }
            val ended = PrayerTimeEngine.dailyDisplayItems(state, period.endMillis)
                .first { it.name == itemName }

            assertTrue(before.detailText.contains("KERAHAT VAKTİ ZAMANI: BAŞLAMADI"))
            assertTrue(before.detailText.contains("KERAHAT VAKTİNE KALAN ZAMAN: Başlamasına kalan zaman 00:00:01"))
            assertTrue(before.detailText.contains("KERAHAT VAKTİ BAŞLANGICI:"))
            assertTrue(before.detailText.contains("KERAHAT VAKTİ BİTİŞİ:"))
            assertTrue(before.detailText.contains("ŞU ANKİ VAKİT:"))
            assertTrue(before.detailText.contains("GEÇEN ZAMAN: 00:00:00"))

            assertTrue(active.detailText.contains("KERAHAT VAKTİ ZAMANI: DEVAM EDİYOR"))
            assertTrue(active.detailText.contains("KERAHAT VAKTİNE KALAN ZAMAN: Bitişine kalan zaman 01:00:00"))
            assertTrue(active.detailText.contains("GEÇEN ZAMAN: 00:00:00"))

            assertTrue(ended.detailText.contains("KERAHAT VAKTİ ZAMANI: SONA ERDİ"))
            assertTrue(ended.detailText.contains("KERAHAT VAKTİNE KALAN ZAMAN: Tamamlandı 00:00:00"))
            assertTrue(ended.detailText.contains("GEÇEN ZAMAN: 01:00:00"))
        }
    }

    @Test
    fun nextKerahatBoundarySelectsTheNextStartOrEndAndReturnsNullAfterAllPeriods() {
        val periods = PrayerTimeEngine.kerahatPeriods(
            sunriseMillis = 1_000_000L,
            dhuhrMillis = 20_000_000L,
            maghribMillis = 40_000_000L
        )
        assertEquals(1_000_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 999_999L))
        assertEquals(1_000_000L + 60L * 60_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 1_000_000L))
        assertEquals(20_000_000L - 60L * 60_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 1_000_000L + 60L * 60_000L))
        assertEquals(20_000_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 20_000_000L - 60L * 60_000L))
        assertEquals(40_000_000L - 60L * 60_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 20_000_000L))
        assertEquals(40_000_000L, PrayerTimeEngine.nextKerahatBoundary(periods, 40_000_000L - 60L * 60_000L))
        assertEquals(null, PrayerTimeEngine.nextKerahatBoundary(periods, 40_000_000L))
    }

    @Test
    fun notificationsAreScheduledAtEveryKerahatStartAndEndBoundary() {
        val sunrise = 10_000_000L
        val dhuhr = 30_000_000L
        val maghrib = 50_000_000L
        val periods = PrayerTimeEngine.kerahatPeriods(sunrise, dhuhr, maghrib)

        assertEquals(
            listOf(
                "GÜNEŞ KERAHATİ" to sunrise,
                "İŞRAK" to sunrise + 60L * 60_000L,
                "ÖĞLEN ÖNCESİ KERAHATİ" to dhuhr - 60L * 60_000L,
                "ÖĞLEN" to dhuhr,
                "AKŞAM ÖNCESİ KERAHATİ" to maghrib - 60L * 60_000L,
                "AKŞAM" to maghrib
            ),
            PrayerTimeEngine.kerahatNotificationEvents(periods)
        )
    }

    @Test
    fun kerahatDetailsUseSixRequestedLabelsAndFixedDurationFormatting() {
        val start = 1_000_000L
        val end = start + 60L * 60_000L
        val zone = ZoneId.of("Europe/Istanbul")

        val before = PrayerTimeEngine.kerahatDetails(start, end, start - 5_000L, zone)
        assertTrue(before.contains("KERAHAT VAKTİ ZAMANI: BAŞLAMADI"))
        assertTrue(before.contains("KERAHAT VAKTİNE KALAN ZAMAN: Başlamasına kalan zaman 00:00:05"))
        assertTrue(before.contains("KERAHAT VAKTİ BAŞLANGICI:"))
        assertTrue(before.contains("KERAHAT VAKTİ BİTİŞİ:"))
        assertTrue(before.contains("ŞU ANKİ VAKİT:"))
        assertTrue(before.contains("GEÇEN ZAMAN: 00:00:00"))
        assertEquals(6, before.lines().size)

        val active = PrayerTimeEngine.kerahatDetails(start, end, start + 12L * 60_000L + 8_000L, zone)
        assertTrue(active.contains("KERAHAT VAKTİ ZAMANI: DEVAM EDİYOR"))
        assertTrue(active.contains("KERAHAT VAKTİNE KALAN ZAMAN: Bitişine kalan zaman 00:47:52"))
        assertTrue(active.contains("GEÇEN ZAMAN: 00:12:08"))

        val ended = PrayerTimeEngine.kerahatDetails(start, end, end + 30_000L, zone)
        assertTrue(ended.contains("KERAHAT VAKTİ ZAMANI: SONA ERDİ"))
        assertTrue(ended.contains("KERAHAT VAKTİNE KALAN ZAMAN: Tamamlandı 00:00:00"))
        assertTrue(ended.contains("GEÇEN ZAMAN: 01:00:00"))
    }

    @Test
    fun durationUsesHoursMinutesAndSeconds() {
        assertEquals("01:01:01", PrayerTimeEngine.formatDuration(3_661_000L))
        assertEquals("00:00:00", PrayerTimeEngine.formatDuration(-1L))
    }
}
