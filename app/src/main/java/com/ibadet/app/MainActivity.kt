package com.ibadet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Emerald = Color(0xFF087F68)
private val Mint = Color(0xFFE8F5F1)
private val Ink = Color(0xFF173B35)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Emerald,
                    secondary = Color(0xFF39A995),
                    background = Color(0xFFF7FAF9),
                    surface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    IbadetHome()
                }
            }
        }
    }
}

@Composable
private fun IbadetHome() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "İBADET",
                    color = Ink,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "İbadetlerini düzenli takip et",
                    color = Color(0xFF66817A),
                    fontSize = 14.sp
                )
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Emerald),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("BUGÜN", color = Color(0xFFD5F3EA), fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Vakitlerini takip et",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Namaz vakitleri, sayaçlar ve hedeflerin burada yer alacak.",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp
                    )
                }
            }
        }
        item {
            Text(
                "TAKİP ALANLARIM",
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        item { SectionCard("Namazlarım", "Farz, sünnet ve nafile namaz takibi") }
        item { SectionCard("Oruçlarım", "Oruç günlerini ve hedeflerini takip et") }
        item { SectionCard("Zikirlerim", "Zikir sayaçları ve kişisel hedefler") }
        item { SectionCard("Hatimlerim", "Kur’an hatimlerini sayfa sayfa takip et") }
        item { SectionCard("Kur’an-ı Kerim", "Sureler, ayetler ve kaldığın yer") }
        item { SectionCard("Peygamberlerimiz", "Kur’an’da adı geçen peygamberler") }
        item { SectionCard("Notlarım", "Kişisel notlarını düzenle") }
        item { SectionCard("Geçmişlerim", "İşlem ve takip geçmişin") }
        item { SectionCard("Ramazanlarım", "Ramazan günlerini ve kayıtlarını takip et") }
        item {
            Text(
                "Bu ilk ekran taslağıdır. Vakit hesaplama ve takip kayıtları sonraki geliştirme adımlarında bağlanacaktır.",
                color = Color(0xFF71847E),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Color(0xFF71847E), fontSize = 12.sp)
            }
            Text("›", color = Emerald, fontSize = 26.sp, fontWeight = FontWeight.Light)
        }
    }
}
