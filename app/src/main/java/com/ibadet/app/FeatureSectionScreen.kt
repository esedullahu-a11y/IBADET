package com.ibadet.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val featureMuted = Color(0xFF71847E)

@Composable
fun FeatureSectionScreen(context: Context, title: String, onBack: () -> Unit) {
    val prefs = remember(title) {
        context.getSharedPreferences("ibadet_feature_" + title, Context.MODE_PRIVATE)
    }
    var input by remember { mutableStateOf("") }
    var savedItems by remember {
        mutableStateOf(prefs.getStringSet("items", emptySet())?.toSet() ?: emptySet())
    }
    var selectedDays by remember {
        mutableStateOf(prefs.getStringSet("days", emptySet())?.toSet() ?: emptySet())
    }
    var counters by remember {
        mutableStateOf(
            listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
                .associateWith { prefs.getInt("counter_" + it, 0) }
        )
    }
    val dhikrNames = listOf("Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
    var dhikrCounts by remember {
        mutableStateOf(dhikrNames.associateWith { prefs.getInt("dhikr_" + it, 0) })
    }
    var expandedName by remember { mutableStateOf<String?>(null) }
    val historyEntries = remember(title) {
        context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE)
            .getStringSet("entries", emptySet())?.toList()?.sortedDescending() ?: emptyList()
    }
    val todayLabel = remember(title) {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale("tr", "TR")).format(Date())
    }
    val hijriLabel = remember(title) {
        runCatching {
            HijrahDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr", "TR")))
        }.getOrDefault("Hicrî tarih alınamadı")
    }

    fun saveItems(next: Set<String>) {
        savedItems = next
        prefs.edit().putStringSet("items", next).apply()
    }
    fun saveDays(next: Set<String>) {
        selectedDays = next
        prefs.edit().putStringSet("days", next).apply()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }

        when (title) {
            "Zikirlerim" -> {
                item {
                    Text("Zikir sayaçların ayrı ayrı saklanır. Her dokunuş bir artırır; eksi ile geri alabilirsin.", color = featureMuted, fontSize = 12.sp)
                }
                items(dhikrNames) { dhikr ->
                    val count = dhikrCounts[dhikr] ?: 0
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(dhikr, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text("$count tekrar", color = featureMuted, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = {
                                val next = (count - 1).coerceAtLeast(0)
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                            }) { Text("−") }
                            Button(onClick = {
                                val next = count + 1
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                            }) { Text("+") }
                            TextButton(onClick = {
                                dhikrCounts = dhikrCounts + (dhikr to 0)
                                prefs.edit().putInt("dhikr_" + dhikr, 0).apply()
                            }) { Text("Sıfırla") }
                        }
                    }
                }
            }
            "Notlarım" -> {
                item {
                    Text("Notlarını bu telefonda saklayabilirsin.", color = featureMuted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Yeni not") },
                        minLines = 3
                    )
                    Button(
                        onClick = {
                            val value = input.trim()
                            if (value.isNotEmpty()) {
                                saveItems(savedItems + (System.currentTimeMillis().toString() + "|" + value))
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth()
                    ) { Text("Notu kaydet") }
                }
                items(savedItems.toList().sortedDescending(), key = { it }) { entry ->
                    val note = entry.substringAfter("|", entry)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(note, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            TextButton(onClick = {
                                input = note
                                saveItems(savedItems - entry)
                            }) { Text("Düzenle") }
                            TextButton(onClick = { saveItems(savedItems - entry) }) { Text("Sil") }
                        }
                    }
                }
            }
            "Geçmişlerim" -> {
                item { Text("Takip kutularında yaptığın son işlemler burada görünür.", color = featureMuted, fontSize = 12.sp) }
                if (historyEntries.isEmpty()) item { Text("Henüz kayıtlı işlem yok.", color = featureMuted) }
                items(historyEntries, key = { it }) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(entry.substringAfter("|"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Text(
                                runCatching {
                                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR"))
                                        .format(Date(entry.substringBefore("|").toLong()))
                                }.getOrDefault(""),
                                color = featureMuted, fontSize = 11.sp
                            )
                        }
                    }
                }
            }
            "Ramazanlarım" -> {
                val doneCount = selectedDays.size
                item {
                    Text("Ramazan günlerini işaretle. Kayıtların bu telefonda korunur.", color = featureMuted, fontSize = 12.sp)
                    Text("$doneCount / 30 gün", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = doneCount / 30f, modifier = Modifier.fillMaxWidth())
                }
                items((1..30).toList()) { day ->
                    val key = day.toString()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                saveDays(if (key in selectedDays) selectedDays - key else selectedDays + key)
                            }.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$day. gün", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            Checkbox(checked = key in selectedDays, onCheckedChange = {
                                saveDays(if (it) selectedDays + key else selectedDays - key)
                            })
                        }
                    }
                }
            }
            "Farz Namazlarımın Tesbihatları" -> {
                item { Text("Her vakit için sayaç ayrı tutulur.", color = featureMuted, fontSize = 12.sp) }
                items(listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")) { prayer ->
                    val count = counters[prayer] ?: 0
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(prayer, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("$count zikir", color = featureMuted, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = {
                                val next = (count - 1).coerceAtLeast(0)
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                            }) { Text("−") }
                            Button(onClick = {
                                val next = count + 1
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                            }) { Text("+") }
                            TextButton(onClick = {
                                counters = counters + (prayer to 0)
                                prefs.edit().putInt("counter_" + prayer, 0).apply()
                            }) { Text("Sıfırla") }
                        }
                    }
                }
            }
            "Peygamberlerimiz" -> {
                val names = listOf(
                    "Âdem", "İdris", "Nuh", "Hûd", "Sâlih", "İbrahim", "Lût", "İsmail", "İshak",
                    "Yakub", "Yusuf", "Eyyûb", "Şuayb", "Musa", "Harun", "Zülkifl", "Davud",
                    "Süleyman", "İlyas", "Elyesa", "Yunus", "Zekeriyya", "Yahya", "İsa", "Muhammed"
                )
                item { Text("Kur’an’da adı geçen 25 peygamberin listesi.", color = featureMuted, fontSize = 12.sp) }
                items(names) { name ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().clickable {
                            expandedName = if (expandedName == name) null else name
                        }.padding(14.dp)) {
                            Text(name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            if (expandedName == name) {
                                Text("Bu peygamberin hayatı, Kur’an ayetleri ve güvenilir kaynaklarla doğrulanmış kıssaları içerik bölümüne eklenecek.", color = featureMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            "Takvimim" -> {
                val today = todayLabel
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("BUGÜN", color = featureMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(today, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Hicrî tarih: $hijriLabel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Hicrî tarih cihazın takvim hesabına göre gösterilir. Dinî gün ve özel gün listesi ayrıca eklenmelidir.", color = featureMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
            "Kur’an-ı Kerim" -> {
                item {
                    Text("Kur’an bölümü için sure ve ayet metinleri güvenilir, doğrulanabilir bir mushaf kaynağıyla eklenmelidir. Yanlış veya eksik ayet göstermemek için doğrulanmamış metin sunulmuyor.", color = featureMuted, fontSize = 13.sp)
                }
            }
            else -> {
                item { Text("Bu bölümün kapsamı ve içerikleri henüz tamamlanmadı.", color = featureMuted, fontSize = 13.sp) }
            }
        }
    }
}
