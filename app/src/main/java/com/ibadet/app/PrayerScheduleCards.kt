package com.ibadet.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
        "İMSAK", "SABAH" -> PrayerCardBounds(state.fajrMillis, state.sunriseMillis)
        "GÜNEŞ" -> PrayerCardBounds(state.sunriseMillis, sunriseEnd)
        "İŞRAK" -> PrayerCardBounds(sunriseEnd, noonStart)
        "ÖĞLEN KERAHATİ" -> PrayerCardBounds(noonStart, state.dhuhrMillis)
        "ÖĞLEN" -> PrayerCardBounds(state.dhuhrMillis, state.asrMillis)
        "İKİNDİ" -> PrayerCardBounds(state.asrMillis, sunsetStart)
        "AKŞAM KERAHATİ" -> PrayerCardBounds(sunsetStart, state.maghribMillis)
        "AKŞAM", "EVVABİN" -> PrayerCardBounds(state.maghribMillis, state.ishaMillis)
        "YATSI", "VİTİR" -> PrayerCardBounds(state.ishaMillis, state.tomorrowFajrMillis)
        "TEHECCÜD" -> PrayerCardBounds(nightThird, state.tomorrowFajrMillis)
        else -> PrayerCardBounds(null, null)
    }
}

private fun prayerCardTitle(context: Context, name: String): String {
    val custom = PrayerScheduleOrder.displayName(context, name)
    if (custom != name) return custom
    return when (name) {
        "SEHER" -> "SEHER VAKTİ"
        "İMSAK" -> "İMSAK VAKTİ"
        "SABAH" -> "SABAH NAMAZI VAKTİ"
        "GÜNEŞ" -> "KERAHAT VE GÜNEŞ VAKTİ"
        "İŞRAK" -> "İŞRAK NAMAZI VAKTİ"
        "ÖĞLEN KERAHATİ" -> "KERAHAT VAKTİ ÖĞLEN NAMAZI ÖNCESİ"
        "ÖĞLEN" -> "ÖĞLEN NAMAZI VAKTİ"
        "İKİNDİ" -> "İKİNDİ NAMAZI VAKTİ"
        "AKŞAM KERAHATİ" -> "KERAHAT VAKTİ AKŞAM NAMAZI ÖNCESİ"
        "AKŞAM" -> "AKŞAM NAMAZI VAKTİ"
        "EVVABİN" -> "EVVABİN NAMAZI VAKTİ"
        "YATSI" -> "YATSI NAMAZI VAKTİ"
        "VİTİR" -> "VİTİR NAMAZI VAKTİ"
        "KABİR NUR" -> "KABİR NUR NAMAZI"
        "TEHECCÜD" -> "TEHECCÜD VAKTİ"
        else -> name
    }
}

private fun prayerClock(value: Long?): String =
    value?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale("tr", "TR"))) } ?: "—"

private fun prayerDuration(value: Long): String {
    val total = (value.coerceAtLeast(0L) / 1000L)
    val hours = total / 3600L
    val minutes = (total % 3600L) / 60L
    val seconds = total % 60L
    return when {
        hours > 0 -> String.format(Locale("tr", "TR"), "%02d saat %02d dk", hours, minutes)
        minutes > 0 -> String.format(Locale("tr", "TR"), "%02d dk %02d sn", minutes, seconds)
        else -> String.format(Locale("tr", "TR"), "%02d sn", seconds)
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
    val palette = when (cardColorId) {
        "turquoise_white" -> Color(0xFF078C91) to Color(0xFFF4FFFF)
        "white_green_blue" -> Color(0xFF237C65) to Color(0xFFF2F8FF)
        else -> Color(0xFF087F78) to Color(0xFFEAF8F3)
    }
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

    Column(
        modifier = Modifier.fillMaxWidth().testTag("prayer-schedule-cards"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        schedule.chunked(5).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rowItems.forEach { item ->
                    val bounds = prayerCardBounds(item.name, state)
                    val start = item.startMillis ?: bounds.start
                    val end = item.endMillis ?: bounds.end
                    val isKabirNur = item.name == "KABİR NUR"
                    val isTeheccud = item.name == "TEHECCÜD"
                    val accent = if (item.isKerahat) kerahatAccent else palette.first
                    val surface = if (item.isKerahat) kerahatSurface else palette.second
                    var menuExpanded by remember(item.name) { mutableStateOf(false) }

                    Box(Modifier.weight(1f)) {
                        Card(
                            modifier = Modifier.fillMaxWidth().height(122.dp)
                                .clickable { menuExpanded = true }
                                .testTag("prayer-time-card-${item.name}"),
                            shape = cardShape,
                            colors = CardDefaults.cardColors(containerColor = surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isKabirNur) {
                                    Text("🛏️", fontSize = 17.sp, textAlign = TextAlign.Center)
                                } else if (isTeheccud) {
                                    Text("🌙☁️", fontSize = 15.sp, textAlign = TextAlign.Center)
                                    Text("✦", color = accent, fontSize = 9.sp, textAlign = TextAlign.Center)
                                }
                                Text(
                                    prayerCardTitle(context, item.name),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 30.dp, max = 42.dp),
                                    color = accent,
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.weight(1f))
                                if (isKabirNur) {
                                    Text("UYUYUNCA", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                } else {
                                    Text(
                                        prayerClock(start),
                                        color = Color(0xFF183A35),
                                        fontSize = 11.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text("Detay için dokun", color = accent, fontSize = 6.sp, textAlign = TextAlign.Center, maxLines = 1)
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.width(224.dp).background(MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    prayerCardTitle(context, item.name),
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                if (isKabirNur) {
                                    Text("UYUYUNCA", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                } else {
                                    val elapsed = start?.let { (nowMillis - it).coerceAtLeast(0L) } ?: 0L
                                    val remaining = end?.let { (it - nowMillis).coerceAtLeast(0L) } ?: 0L
                                    Text("BAŞLANGIÇ SAATİ     ${prayerClock(start)}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                    Text("BİTİŞ SAATİ              ${prayerClock(end)}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                    Text("GEÇEN VAKİT            ${if (start == null) "—" else prayerDuration(elapsed)}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                    Text("KALAN VAKİT             ${if (end == null) "—" else prayerDuration(remaining)}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                repeat(5 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
