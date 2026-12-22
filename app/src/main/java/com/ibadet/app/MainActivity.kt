package com.ibadet.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Emerald = Color(0xFF087F68)
private val Ink = Color(0xFF173B35)
private val Muted = Color(0xFF71847E)
private val trackingSections = listOf(
    "Namazlarım" to "Farz, sünnet ve nafile namaz takibi",
    "Oruçlarım" to "Oruç günlerini ve hedeflerini takip et",
    "Zikirlerim" to "Zikir sayaçları ve kişisel hedefler",
    "Hatimlerim" to "Kur’an hatimlerini sayfa sayfa takip et"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Emerald, secondary = Color(0xFF39A995),
                background = Color(0xFFF7FAF9), surface = Color.White
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    IbadetApp(applicationContext)
                }
            }
        }
    }
}

@Composable
private fun IbadetApp(context: Context) {
    var selectedSection by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }
    val preferences = remember { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    var completed by remember { mutableStateOf(preferences.getStringSet("completed", emptySet()) ?: emptySet()) }

    fun isDone(section: String, number: Int) = "$section:$number" in completed
    fun toggle(section: String, number: Int) {
        val key = "$section:$number"
        val updated = completed.toMutableSet()
        if (key in updated) updated.remove(key) else updated.add(key)
        completed = updated
        preferences.edit().putStringSet("completed", updated).apply()
    }

    when {
        selectedSection == null -> HomeScreen { selectedSection = it; page = 0 }
        selectedSection in trackingSections.map { it.first } -> TrackingScreen(
            title = selectedSection!!, page = page,
            completedCount = completed.count { it.startsWith("\${selectedSection!!}:") },
            isDone = { isDone(selectedSection!!, it) },
            onToggle = { toggle(selectedSection!!, it) },
            onPageChange = { page = it }, onBack = { selectedSection = null }
        )
        else -> SimpleSectionScreen(selectedSection!!) { selectedSection = null }
    }
}

@Composable
private fun HomeScreen(onOpen: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column {
                Text("İBADET", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("İbadetlerini düzenli takip et", color = Muted, fontSize = 14.sp)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Emerald), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("BUGÜN", color = Color(0xFFD5F3EA), fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Vakitlerini takip et", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("Namaz vakitleri için konum ve hesaplama ayarları eklenecek.", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                }
            }
        }
        item { Text("TAKİP ALANLARIM", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        items(trackingSections.size) { index ->
            val section = trackingSections[index]
            SectionCard(section.first, section.second) { onOpen(section.first) }
        }
        item { SectionCard("Kur’an-ı Kerim", "Sureler, ayetler ve kaldığın yer") { onOpen("Kur’an-ı Kerim") } }
        item { SectionCard("Peygamberlerimiz", "Kur’an’da adı geçen peygamberler") { onOpen("Peygamberlerimiz") } }
        item { SectionCard("Notlarım", "Kişisel notlarını düzenle") { onOpen("Notlarım") } }
        item { SectionCard("Geçmişlerim", "İşlem ve takip geçmişin") { onOpen("Geçmişlerim") } }
        item { SectionCard("Ramazanlarım", "Ramazan günlerini ve kayıtlarını takip et") { onOpen("Ramazanlarım") } }
        item { SectionCard("Ayarlarım", "Görünüm ve uygulama tercihleri") { onOpen("Ayarlarım") } }
        item {
            Text("Bu sürümde takip kutuları cihazına kaydedilir. Vakit hesaplama ve diğer gelişmiş özellikler henüz bağlanmadı.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Muted, fontSize = 12.sp)
            }
            Text("›", color = Emerald, fontSize = 26.sp, fontWeight = FontWeight.Light)
        }
    }
}

@Composable
private fun TrackingScreen(
    title: String, page: Int, completedCount: Int, isDone: (Int) -> Boolean,
    onToggle: (Int) -> Unit, onPageChange: (Int) -> Unit, onBack: () -> Unit
) {
    val first = page * 100 + 1
    val numbers = (first..first + 99).toList()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Emerald, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            Text(title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("Tamamlanan: $completedCount", color = Emerald, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(5.dp))
        Text("Seçtiğin kutular bu telefona kaydedilir.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(5), modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(numbers) { number ->
                val done = isDone(number)
                Box(Modifier.size(58.dp).background(if (done) Emerald else Color.White, RoundedCornerShape(9.dp)).clickable { onToggle(number) }, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(number.toString(), color = if (done) Color.White else Ink, fontWeight = FontWeight.SemiBold)
                        if (done) Text("✓", color = Color.White, fontSize = 11.sp, lineHeight = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { if (page > 0) onPageChange(page - 1) }, enabled = page > 0, modifier = Modifier.weight(1f)) { Text("Önceki 100") }
            Text("\${page + 1}. sayfa", color = Ink, fontWeight = FontWeight.Medium)
            Button(onClick = { onPageChange(page + 1) }, modifier = Modifier.weight(1f)) { Text("Sonraki 100") }
        }
    }
}

@Composable
private fun SimpleSectionScreen(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("‹ Geri", color = Emerald, fontSize = 16.sp, modifier = Modifier.clickable(onClick = onBack))
        Spacer(Modifier.height(24.dp))
        Text(title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Bu bölümün içerikleri ve araçları geliştirme sırasına alındı.", color = Muted, fontSize = 14.sp)
    }
}
