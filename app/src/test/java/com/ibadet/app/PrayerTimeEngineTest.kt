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
                "İMSAK", "SABAH", "GÜNEŞ KERAHATİ", "İŞRAK",
                "ÖĞLEN ÖNCESİ KERAHATİ", "ÖĞLEN", "İKİNDİ",
                "AKŞAM ÖNCESİ KERAHATİ", "AKŞAM", "EVVABİN",
                "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD",
                "SEHER", "SAHUR", "İFTAR"
            ),
            entries.map { it.name }
        )
        val kerahat = entries.filter { it.isKerahat }
        assertEquals(3, kerahat.size)
        assertTrue(kerahat.all { it.timeText.contains(" – ") })
        assertEquals(60L * 60_000L, kerahat.first { it.name == "GÜNEŞ KERAHATİ" }.endMillis!! - kerahat.first { it.name == "GÜNEŞ KERAHATİ" }.startMillis!!)
        assertEquals(60L * 60_000L, kerahat.first { it.name == "ÖĞLEN ÖNCESİ KERAHATİ" }.endMillis!! - kerahat.first { it.name == "ÖĞLEN ÖNCESİ KERAHATİ" }.startMillis!!)
        assertEquals(60L * 60_000L, kerahat.first { it.name == "AKŞAM ÖNCESİ KERAHATİ" }.endMillis!! - kerahat.first { it.name == "AKŞAM ÖNCESİ KERAHATİ" }.startMillis!!)
        assertEquals("UYUMADAN ÖNCE", entries.first { it.name == "KABİR NUR" }.timeText)
        assertTrue(entries.none { it.name == "GÜNEŞ" })
        assertEquals(PrayerTimeEngine.formatClock(state.sunriseMillis + 60L * 60_000L), entries.first { it.name == "İŞRAK" }.timeText)
        assertEquals(
            PrayerTimeEngine.formatClock(state.maghribMillis) + " – " + PrayerTimeEngine.formatClock(state.ishaMillis),
            entries.first { it.name == "EVVABİN" }.timeText
        )
        assertEquals(
            PrayerTimeEngine.formatClock(state.ishaMillis) + " – " + PrayerTimeEngine.formatClock(state.tomorrowFajrMillis),
            entries.first { it.name == "VİTİR" }.timeText
        )
        assertEquals(PrayerTimeEngine.formatClock(state.maghribMillis), entries.first { it.name == "İFTAR" }.timeText)
    }

    @Test
    fun prayerCardThemesExposeTheSameFifteenCardsInTheAgreedFiveByThreeOrder() {
        val expected = listOf(
            "SEHER", "İMSAK", "SABAH", "GÜNEŞ KERAHATİ", "İŞRAK",
            "ÖĞLEN ÖNCESİ KERAHATİ", "ÖĞLEN", "İKİNDİ",
            "AKŞAM ÖNCESİ KERAHATİ", "AKŞAM", "EVVABİN",
            "YATSI", "VİTİR", "KABİR NUR", "TEHECCÜD"
        )
        assertEquals(expected, PrayerCardThemes.displayOrder)
        assertEquals(15, PrayerCardThemes.displayOrder.size)
        assertEquals("SEHER VAKTİ", PrayerCardThemes.titleFor("SEHER"))
        assertEquals("EVVABİN NAMAZI VAKTİ", PrayerCardThemes.titleFor("EVVABİN"))
        assertEquals("UYUMADAN ÖNCE", PrayerTimeEngine.dailyDisplayItems(
            PrayerTimeEngine.calculate(41.0082, 28.9784, ZoneId.of("Europe/Istanbul"), 1_780_000_000_000L),
            1_780_000_000_000L
        ).first { it.name == "KABİR NUR" }.timeText)
    }

    @Test
    fun prayerCardThemeDurationFormatsMatchBothReferenceDesigns() {
        assertEquals("01:01", PrayerCardThemes.formatDuration(3_661_000L, PrayerCardThemes.SOFT))
        assertEquals("01:01:01", PrayerCardThemes.formatDuration(3_661_000L, PrayerCardThemes.DETAILED))
        assertEquals("00:00", PrayerCardThemes.formatDuration(-1L, PrayerCardThemes.SOFT))
        assertEquals(1, PrayerCardThemes.options.size)
        assertEquals(PrayerCardThemes.SOFT, PrayerCardThemes.options.single().id)
    }

    @Test
    fun allFifteenPrayerCardsHaveCorrectLiveTimeIntervals() {
        val zone = ZoneId.of("Europe/Istanbul")
        val now = ZonedDateTime.of(2026, 12, 22, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val state = PrayerTimeEngine.calculate(41.0082, 28.9784, zone, now)
        val items = PrayerTimeEngine.dailyDisplayItems(state, now).associateBy { it.name }

        PrayerCardThemes.displayOrder.filter { it != "KABİR NUR" }.forEach { name ->
            val item = items[name] ?: error("Missing card item $name")
            assertTrue("$name must have a start time", item.startMillis != null)
            assertTrue("$name must have an end time", item.endMillis != null)
            assertTrue("$name interval must be non-negative", item.endMillis!! >= item.startMillis!!)
        }
        assertEquals(state.fajrMillis, items.getValue("İMSAK").startMillis)
        assertEquals(state.sunriseMillis, items.getValue("İMSAK").endMillis)
        assertEquals(state.dhuhrMillis, items.getValue("ÖĞLEN").startMillis)
        assertEquals(state.maghribMillis, items.getValue("AKŞAM").startMillis)
        assertEquals(state.ishaMillis, items.getValue("YATSI").startMillis)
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
            val before = PrayerTimeEngine.dailyDisplayItems(state, period.startMillis - 1_000L)
                .first { it.name == period.name }
            val active = PrayerTimeEngine.dailyDisplayItems(state, period.startMillis)
                .first { it.name == period.name }
            val ended = PrayerTimeEngine.dailyDisplayItems(state, period.endMillis)
                .first { it.name == period.name }

            assertEquals("Başlamasına: 00:00:01", before.detailText)
            assertEquals("Bitişine: 01:00:00", active.detailText)
            assertEquals("Kerahat vakti sona erdi.", ended.detailText)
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
    fun durationUsesHoursMinutesAndSeconds() {
        assertEquals("01:01:01", PrayerTimeEngine.formatDuration(3_661_000L))
        assertEquals("00:00:00", PrayerTimeEngine.formatDuration(-1L))
    }
}
