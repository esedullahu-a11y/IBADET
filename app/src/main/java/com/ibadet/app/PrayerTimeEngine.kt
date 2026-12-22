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
