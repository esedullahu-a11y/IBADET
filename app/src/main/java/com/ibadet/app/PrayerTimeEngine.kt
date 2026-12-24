package com.ibadet.app

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PrayerMoment(val name: String, val epochMillis: Long)

data class KerahatPeriod(val name: String, val startMillis: Long, val endMillis: Long)

data class KerahatCountdown(
    val phaseText: String,
    val remainingMillis: Long,
    val isCounting: Boolean
)

data class PrayerDisplayItem(
    val name: String,
    val timeText: String,
    val detailText: String = "",
    val isKerahat: Boolean = false,
    val startMillis: Long? = null,
    val endMillis: Long? = null
)

data class PrayerDashboardState(
    val currentName: String,
    val currentStartMillis: Long,
    val currentEndMillis: Long,
    val nextName: String,
    val nextMillis: Long,
    val nowMillis: Long,
    val locationLabel: String,
    val fajrMillis: Long,
    val sunriseMillis: Long,
    val dhuhrMillis: Long,
    val asrMillis: Long,
    val maghribMillis: Long,
    val ishaMillis: Long,
    val tomorrowFajrMillis: Long
) {
    val elapsedMillis: Long get() = (nowMillis - currentStartMillis).coerceAtLeast(0L)
    val remainingMillis: Long get() = (currentEndMillis - nowMillis).coerceAtLeast(0L)
    val nextRemainingMillis: Long get() = (nextMillis - nowMillis).coerceAtLeast(0L)
}

object PrayerTimeEngine {
    const val KERAHAT_DURATION_MINUTES = 60L
    private const val KERAHAT_DURATION_MILLIS = KERAHAT_DURATION_MINUTES * 60_000L

    fun kerahatCountdown(startMillis: Long, endMillis: Long, nowMillis: Long): KerahatCountdown =
        when {
            nowMillis < startMillis -> KerahatCountdown(
                "Başlamasına",
                (startMillis - nowMillis).coerceAtLeast(0L),
                true
            )
            nowMillis < endMillis -> KerahatCountdown(
                "Bitişine",
                (endMillis - nowMillis).coerceAtLeast(0L),
                true
            )
            else -> KerahatCountdown("Kerahat vakti sona erdi.", 0L, false)
        }

    fun nextKerahatBoundary(periods: List<KerahatPeriod>, nowMillis: Long): Long? =
        periods.flatMap { listOf(it.startMillis, it.endMillis) }
            .filter { it > nowMillis }
            .minOrNull()

    fun kerahatNotificationEvents(periods: List<KerahatPeriod>): List<Pair<String, Long>> {
        require(periods.size == 3) { "Exactly three kerahat periods are required." }
        return listOf(
            periods[0].name to periods[0].startMillis,
            "İŞRAK" to periods[0].endMillis,
            periods[1].name to periods[1].startMillis,
            "ÖĞLEN" to periods[1].endMillis,
            periods[2].name to periods[2].startMillis,
            "AKŞAM" to periods[2].endMillis
        )
    }

    fun kerahatPeriods(sunriseMillis: Long, dhuhrMillis: Long, maghribMillis: Long): List<KerahatPeriod> =
        listOf(
            KerahatPeriod("GÜNEŞ KERAHATİ", sunriseMillis, sunriseMillis + KERAHAT_DURATION_MILLIS),
            KerahatPeriod("ÖĞLEN ÖNCESİ KERAHATİ", dhuhrMillis - KERAHAT_DURATION_MILLIS, dhuhrMillis),
            KerahatPeriod("AKŞAM ÖNCESİ KERAHATİ", maghribMillis - KERAHAT_DURATION_MILLIS, maghribMillis)
        )

    private val labels = listOf("Sabah", "Güneş", "Öğlen", "İkindi", "Akşam", "Yatsı")

    /**
     * Türkiye/Diyanet yaklaşımı ve Hanefi ikindi hesabı varsayılanıyla,
     * cihazın yerel saat diliminde günlük vakitleri hesaplar.
     * Hesaplama tamamen cihazda yapılır; internet gerekmez.
     */
    @OptIn(kotlin.time.ExperimentalTime::class)
    fun calculate(
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        madhab: Madhab = Madhab.HANAFI
    ): PrayerDashboardState {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = now.toLocalDate()
        val tomorrow = today.plusDays(1)
        val coordinates = Coordinates(latitude, longitude)
        val parameters = CalculationMethod.TURKEY.parameters.copy(madhab = madhab)

        fun timesFor(date: LocalDate): List<Long> {
            val components = DateComponents(date.year, date.monthValue, date.dayOfMonth)
            val times = PrayerTimes(coordinates, components, parameters)
            return listOf(
                times.fajr.toEpochMilliseconds(),
                times.sunrise.toEpochMilliseconds(),
                times.dhuhr.toEpochMilliseconds(),
                times.asr.toEpochMilliseconds(),
                times.maghrib.toEpochMilliseconds(),
                times.isha.toEpochMilliseconds()
            )
        }

        val yesterdayIsha = timesFor(today.minusDays(1)).last()
        val todayTimes = timesFor(today)
        val tomorrowFajr = timesFor(tomorrow).first()
        val allTimes = listOf(yesterdayIsha) + todayTimes + tomorrowFajr
        val allLabels = listOf("Yatsı") + labels + "Sabah"
        val nextIndex = allTimes.indexOfFirst { it > nowMillis }.let { if (it < 0) allTimes.lastIndex else it }
        val currentIndex = (nextIndex - 1).coerceAtLeast(0)
        val endIndex = (currentIndex + 1).coerceAtMost(allTimes.lastIndex)

        return PrayerDashboardState(
            currentName = allLabels[currentIndex],
            currentStartMillis = allTimes[currentIndex],
            currentEndMillis = allTimes[endIndex],
            nextName = allLabels[nextIndex],
            nextMillis = allTimes[nextIndex],
            nowMillis = nowMillis,
            locationLabel = String.format(Locale("tr", "TR"), "%.4f, %.4f", latitude, longitude),
            fajrMillis = todayTimes[0],
            sunriseMillis = todayTimes[1],
            dhuhrMillis = todayTimes[2],
            asrMillis = todayTimes[3],
            maghribMillis = todayTimes[4],
            ishaMillis = todayTimes[5],
            tomorrowFajrMillis = tomorrowFajr
        )
    }

    fun dailyDisplayItems(state: PrayerDashboardState, nowMillis: Long = System.currentTimeMillis()): List<PrayerDisplayItem> {
        val kerahatPeriods = kerahatPeriods(state.sunriseMillis, state.dhuhrMillis, state.maghribMillis)
        val sunriseKerahat = kerahatPeriods[0]
        val noonKerahat = kerahatPeriods[1]
        val sunsetKerahat = kerahatPeriods[2]
        val ishraq = sunriseKerahat.endMillis
        val evvabinStart = state.maghribMillis
        val evvabinEnd = state.ishaMillis
        val nightThirdStart = state.maghribMillis + ((state.tomorrowFajrMillis - state.maghribMillis) * 2L / 3L)

        fun kerahat(name: String, start: Long, end: Long): PrayerDisplayItem {
            val countdown = kerahatCountdown(start, end, nowMillis)
            val detail = if (countdown.isCounting) {
                countdown.phaseText + ": " + formatDuration(countdown.remainingMillis)
            } else {
                countdown.phaseText
            }
            return PrayerDisplayItem(
                name = name,
                timeText = formatClock(start) + " – " + formatClock(end),
                detailText = detail,
                isKerahat = true,
                startMillis = start,
                endMillis = end
            )
        }

        return listOf(
            PrayerDisplayItem(
                "İMSAK", formatClock(state.fajrMillis) + " – " + formatClock(state.sunriseMillis),
                startMillis = state.fajrMillis, endMillis = state.sunriseMillis
            ),
            PrayerDisplayItem(
                "SABAH", formatClock(state.fajrMillis) + " – " + formatClock(state.sunriseMillis),
                startMillis = state.fajrMillis, endMillis = state.sunriseMillis
            ),
            kerahat(sunriseKerahat.name, sunriseKerahat.startMillis, sunriseKerahat.endMillis),
            PrayerDisplayItem(
                "İŞRAK", formatClock(ishraq) + " – " + formatClock(noonKerahat.startMillis),
                "Güneş kerahatinin bitiminden sonra", startMillis = ishraq, endMillis = noonKerahat.startMillis
            ),
            kerahat(noonKerahat.name, noonKerahat.startMillis, noonKerahat.endMillis),
            PrayerDisplayItem(
                "ÖĞLEN", formatClock(state.dhuhrMillis) + " – " + formatClock(state.asrMillis),
                startMillis = state.dhuhrMillis, endMillis = state.asrMillis
            ),
            PrayerDisplayItem(
                "İKİNDİ", formatClock(state.asrMillis) + " – " + formatClock(sunsetKerahat.startMillis),
                startMillis = state.asrMillis, endMillis = sunsetKerahat.startMillis
            ),
            kerahat(sunsetKerahat.name, sunsetKerahat.startMillis, sunsetKerahat.endMillis),
            PrayerDisplayItem(
                "AKŞAM", formatClock(state.maghribMillis) + " – " + formatClock(state.ishaMillis),
                startMillis = state.maghribMillis, endMillis = state.ishaMillis
            ),
            PrayerDisplayItem(
                "EVVABİN", formatClock(evvabinStart) + " – " + formatClock(evvabinEnd),
                "Akşam namazından sonra, yatsı vaktine kadar", startMillis = evvabinStart, endMillis = evvabinEnd
            ),
            PrayerDisplayItem(
                "YATSI", formatClock(state.ishaMillis) + " – " + formatClock(state.tomorrowFajrMillis),
                startMillis = state.ishaMillis, endMillis = state.tomorrowFajrMillis
            ),
            PrayerDisplayItem(
                "VİTİR", formatClock(state.ishaMillis) + " – " + formatClock(state.tomorrowFajrMillis),
                "Yatsıdan imsak vaktine kadar", startMillis = state.ishaMillis, endMillis = state.tomorrowFajrMillis
            ),
            PrayerDisplayItem("KABİR NUR", "UYUYUNCA", "Uyumadan önce kılınır; sabit vakti yoktur."),
            PrayerDisplayItem(
                "TEHECCÜD", formatClock(nightThirdStart) + " – " + formatClock(state.tomorrowFajrMillis),
                "Son üçte bir başlangıcı: " + formatClock(nightThirdStart),
                startMillis = nightThirdStart, endMillis = state.tomorrowFajrMillis
            ),
            PrayerDisplayItem(
                "SEHER", formatClock(nightThirdStart) + " – " + formatClock(state.tomorrowFajrMillis),
                "Gecenin son üçte biri", startMillis = nightThirdStart, endMillis = state.tomorrowFajrMillis
            ),
            PrayerDisplayItem("SAHUR", "Bitiş: " + formatClock(state.fajrMillis), "İmsak vaktinde sona erer", endMillis = state.fajrMillis),
            PrayerDisplayItem("İFTAR", formatClock(state.maghribMillis), startMillis = state.maghribMillis, endMillis = state.maghribMillis)
        )
    }

    fun formatClock(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId)
            .format(DateTimeFormatter.ofPattern("HH:mm", Locale("tr", "TR")))

    fun formatDuration(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale("tr", "TR"), "%02d:%02d:%02d", hours, minutes, seconds)
    }
}
