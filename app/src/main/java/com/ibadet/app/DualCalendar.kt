package com.ibadet.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object DualCalendar {
    private val gregorianFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr", "TR"))
    private val months = listOf("Muharrem", "Safer", "Rebiülevvel", "Rebiülahir", "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban", "Ramazan", "Şevval", "Zilkade", "Zilhicce")
    fun gregorian(date: LocalDate) = date.format(gregorianFormatter)
    fun hijri(date: LocalDate): String {
        val h = HijrahDate.from(date)
        return h.get(ChronoField.DAY_OF_MONTH).toString() + " " + months[h.get(ChronoField.MONTH_OF_YEAR)-1] + " " + h.get(ChronoField.YEAR_OF_ERA)
    }
}

@Composable
internal fun DualCalendarHeader() {
    var date by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            date = LocalDate.now()
            delay(15_000)
        }
    }
    Row(Modifier.fillMaxWidth().testTag("dual-calendar"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f)) {
            Text("MİLADİ TAKVİM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(DualCalendar.gregorian(date), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        Column(Modifier.weight(1f)) {
            Text("HİCRİ TAKVİM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(runCatching { DualCalendar.hijri(date) }.getOrDefault("Tarih hesaplanamadı"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
