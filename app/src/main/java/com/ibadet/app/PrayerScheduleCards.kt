package com.ibadet.app

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class PrayerCardBounds(val start: Long?, val end: Long?)

private fun prayerCardBounds(name: String, state: PrayerDashboardState): PrayerCardBounds {
    val sunriseEnd = state.sunriseMillis + PrayerTimeEngine.KERAHAT_DURATION_MINUTES * 60_000L
    val noonStart = state.dhuhrMillis - PrayerTimeEngine.KERAHAT_DURATION_MINUTES * 60_000L
    val sunsetStart = state.maghribMillis - PrayerTimeEngine.KERAHAT_DURATION_MINUTES * 60_000L
    val nightThird = state.maghribMillis + ((state.tomorrowFajrMillis - state.maghribMillis) * 2L / 3L)
    return when (name) {
        "SEHER" -> PrayerCardBounds(nightThird, state.tomorrowFajrMillis)
        "İMSAK" -> PrayerCardBounds(state.fajrMillis, state.sunriseMillis)
        "SABAH" -> PrayerCardBounds(state.fajrMillis, state.sunriseMillis)
        "GÜNEŞ" -> PrayerCardBounds(state.sunriseMillis, sunriseEnd)
        "İŞRAK" -> PrayerCardBounds(sunriseEnd, noonStart)
        "ÖĞLEN KERAHATİ" -> PrayerCardBounds(noonStart, state.dhuhrMillis)
        "ÖĞLEN" -> PrayerCardBounds(state.dhuhrMillis, state.asrMillis)
        "İKİNDİ" -> PrayerCardBounds(state.asrMillis, sunsetStart)
        "AKŞAM KERAHATİ" -> PrayerCardBounds(sunsetStart, state.maghribMillis)
        "AKŞAM" -> PrayerCardBounds(state.maghribMillis, state.ishaMillis)
        "EVVABİN" -> PrayerCardBounds(state.maghribMillis, state.ishaMillis)
        "YATSI" -> PrayerCardBounds(state.ishaMillis, state.tomorrowFajrMillis)
        "VİTİR" -> PrayerCardBounds(state.ishaMillis, state.tomorrowFajrMillis)
        "TEHECCÜD" -> PrayerCardBounds(nightThird, state.tomorrowFajrMillis)
        else -> PrayerCardBounds(null, null)
    }
}

private fun shortPrayerDuration(millis: Long): String {
    val seconds = (millis.coerceAtLeast(0L) / 1000L)
    val hours = seconds / 3600L
    val minutes = (seconds % 3600L) / 60L
    return when {
        hours > 0 -> "${hours}s ${minutes}dk"
        minutes > 0 -> "${minutes}dk"
        else -> "${seconds}sn"
    }
}

private fun prayerCardTitle(context: Context, name: String): String {
    val custom = PrayerScheduleOrder.displayName(context, name)
    if (custom != name) return custom
    return when (name) {
        "SEHER" -> "SEHER VAKTİ"
        "İMSAK" -> "İMSAK VAKTİ"
        "SABAH" -> "SABAH NAMAZI VAKTİ"
        "GÜNEŞ" -> "KERAHAT GÜNEŞ VAKTİ"
        "İŞRAK" -> "İŞRAK NAMAZI VAKTİ"
        "ÖĞLEN KERAHATİ" -> "KERAHAT ÖĞLEN VAKTİ"
        "ÖĞLEN" -> "ÖĞLEN NAMAZI VAKTİ"
        "İKİNDİ" -> "İKİNDİ NAMAZI VAKTİ"
        "AKŞAM KERAHATİ" -> "KERAHAT AKŞAM VAKTİ"
        "AKŞAM" -> "AKŞAM NAMAZI VAKTİ"
        "EVVABİN" -> "EVVABİN NAMAZI VAKTİ"
        "YATSI" -> "YATSI NAMAZI VAKTİ"
        "VİTİR" -> "VİTİR NAMAZI VAKTİ"
        "KABİR NUR" -> "KABİR NUR NAMAZI VAKTİ"
        "TEHECCÜD" -> "TEHECCÜD NAMAZI VAKTİ"
        else -> name
    }
}

@Composable
fun PrayerScheduleCards(
    context: Context,
    state: PrayerDashboardState,
    schedule: List<PrayerDisplayItem>,
    nowMillis: Long,
    cardShapeId: String = "classic",
    cardColorId: String = "turquoise_green"
) {
    val selectedPalette = when (cardColorId) {
        "turquoise_white" -> Color(0xFF078C91) to Color(0xFFF4FFFF)
        "white_green_blue" -> Color(0xFF237C65) to Color(0xFFF2F8FF)
        else -> Color(0xFF087F78) to Color(0xFFEAF8F3)
    }
    val regularAccent = selectedPalette.first
    val regularSurface = selectedPalette.second
    val kerahatAccent = Color(0xFFC62828)
    val kerahatSurface = Color(0xFFFFE9EA)
    val cardShape: androidx.compose.ui.graphics.Shape = when (cardShapeId) {
        "square" -> RoundedCornerShape(2.dp)
        "micro" -> RoundedCornerShape(6.dp)
        "soft" -> RoundedCornerShape(12.dp)
        "round" -> RoundedCornerShape(18.dp)
        "extra_round" -> RoundedCornerShape(26.dp)
        "capsule" -> RoundedCornerShape(50)
        "oval" -> androidx.compose.foundation.shape.CircleShape
        "cut" -> androidx.compose.foundation.shape.CutCornerShape(12.dp)
        "soft_cut" -> androidx.compose.foundation.shape.CutCornerShape(6.dp)
        "top_round" -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        "bottom_round" -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        "arch" -> RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
        "seccade" -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(15.dp)
    }
    val zone = ZoneId.systemDefault()
    val clock = DateTimeFormatter.ofPattern("HH:mm", Locale("tr", "TR"))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "VAKİTLER",
                    color = Color(0xFF123F39),
                    fontSize = 21.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Günlük vakit durumu",
                    color = Color(0xFF71847E),
                    fontSize = 12.sp
                )
            }
            MosqueSilhouette(Modifier.width(112.dp).height(62.dp))
        }

        schedule.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    val bounds = prayerCardBounds(item.name, state)
                    val start = item.startMillis ?: bounds.start
                    val end = item.endMillis ?: bounds.end
                    val accent = if (item.isKerahat) kerahatAccent else regularAccent
                    val surface = if (item.isKerahat) kerahatSurface else regularSurface
                    val elapsed = start?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L
                    val remaining = end?.let { (it - nowMillis).coerceAtLeast(0L) } ?: 0L
                    Card(
                        modifier = Modifier.weight(1f).height(158.dp).testTag("prayer-time-card"),
                        shape = cardShape,
                        colors = CardDefaults.cardColors(containerColor = surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                prayerCardTitle(context, item.name),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp, max = 44.dp),
                                color = accent,
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.name == "KABİR NUR") {
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "UYUYUNCA",
                                    color = accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.weight(1f))
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            "BAŞLANGIÇ",
                                            modifier = Modifier.fillMaxWidth().testTag("prayer-start-label"),
                                            color = accent,
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            "SAATİ",
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent,
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            start?.let { Instant.ofEpochMilli(it).atZone(zone).format(clock) } ?: item.timeText,
                                            modifier = Modifier.fillMaxWidth().testTag("prayer-start-time"),
                                            color = Color(0xFF183A35),
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            "BİTİŞ",
                                            modifier = Modifier.fillMaxWidth().testTag("prayer-end-label"),
                                            color = accent,
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            "SAATİ",
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent,
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            end?.let { Instant.ofEpochMilli(it).atZone(zone).format(clock) } ?: "—",
                                            modifier = Modifier.fillMaxWidth().testTag("prayer-end-time"),
                                            color = Color(0xFF183A35),
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    "Geçen: " + shortPrayerDuration(elapsed),
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent,
                                    fontSize = 8.5.sp,
                                    lineHeight = 9.5.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    "Kalan: " + (if (end == null) "—" else shortPrayerDuration(remaining)),
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent,
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                if (item.isKerahat) {
                                    val phase = when {
                                        nowMillis < (start ?: Long.MAX_VALUE) -> "Başlamadı"
                                        nowMillis < (end ?: Long.MIN_VALUE) -> "Devam ediyor"
                                        else -> "Sona erdi"
                                    }
                                    Text(
                                        phase,
                                        color = kerahatAccent,
                                        fontSize = 8.sp,
                                        lineHeight = 9.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                    }
                }
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MosqueSilhouette(modifier: Modifier = Modifier) {
    val mosque = Color(0xFF72BFAF)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.88f
        drawRect(mosque.copy(alpha = 0.25f), topLeft = androidx.compose.ui.geometry.Offset(w * 0.12f, h * 0.70f), size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.20f))
        val dome = Path().apply {
            moveTo(w * 0.28f, h * 0.70f)
            quadraticTo(w * 0.50f, h * 0.06f, w * 0.72f, h * 0.70f)
            close()
        }
        drawPath(dome, mosque.copy(alpha = 0.65f))
        drawRect(mosque.copy(alpha = 0.65f), androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.64f), androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.25f))
        listOf(0.12f, 0.82f).forEach { x ->
            drawRect(mosque.copy(alpha = 0.7f), androidx.compose.ui.geometry.Offset(w * x, h * 0.25f), androidx.compose.ui.geometry.Size(w * 0.055f, h * 0.64f))
            drawCircle(mosque.copy(alpha = 0.7f), radius = w * 0.035f, center = androidx.compose.ui.geometry.Offset(w * (x + 0.027f), h * 0.22f))
        }
        drawCircle(Color(0xFF3B9D8C), radius = w * 0.035f, center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.08f))
        drawRect(Color(0xFF3B9D8C), androidx.compose.ui.geometry.Offset(w * 0.496f, h * 0.08f), androidx.compose.ui.geometry.Size(w * 0.008f, h * 0.11f))
        drawRect(mosque.copy(alpha = 0.9f), androidx.compose.ui.geometry.Offset(w * 0.47f, baseY - h * 0.02f), androidx.compose.ui.geometry.Size(w * 0.06f, h * 0.04f))
    }
}
