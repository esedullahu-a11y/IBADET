package com.ibadet.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ProphetProfile(
    val name: String,
    val summary: String,
    val references: String
)

private val prophetProfiles = listOf(
    ProphetProfile("Âdem", "İlk insan ve ilk peygamber olarak anılır. Yaratılışı, kendisine isimlerin öğretilmesi, cennetteki imtihanı ve tövbesi anlatılır.", "Bakara 2:30–39 • A’râf 7:11–27 • Tâhâ 20:115–123"),
    ProphetProfile("İdris", "Doğruluğu ve yüksek bir makama yükseltilmesi Kur’an’da bildirilir. Hayatının ayrıntıları Kur’an’da geniş biçimde anlatılmaz.", "Meryem 19:56–57 • Enbiyâ 21:85"),
    ProphetProfile("Nuh", "Kavmini uzun süre Allah’a kulluğa çağırdı. Gemi ve tufan kıssası Kur’an’da farklı surelerde yer alır.", "Hûd 11:25–49 • Nûh 71:1–28"),
    ProphetProfile("Hûd", "Âd kavmine gönderildi; kavmini Allah’a kulluğa ve azgınlıktan vazgeçmeye çağırdı.", "A’râf 7:65–72 • Hûd 11:50–60"),
    ProphetProfile("Sâlih", "Semûd kavmine gönderildi. Deve, kavmi için bir imtihan ve Allah’ın ayeti olarak anlatılır.", "A’râf 7:73–79 • Hûd 11:61–68"),
    ProphetProfile("İbrahim", "Tevhid mücadelesi, putperestliğe karşı delilleri, ateş imtihanı ve Kâbe’nin inşası anlatılır.", "En’âm 6:74–83 • Enbiyâ 21:51–70 • Bakara 2:124–132"),
    ProphetProfile("Lût", "Kavmini kötülüklerden sakındırdı. Kavminin helâki ve kendisine iman edenlerin kurtuluşu anlatılır.", "A’râf 7:80–84 • Hûd 11:77–83"),
    ProphetProfile("İsmail", "Sözünde duran, sabırlı ve ailesine namazı ve zekâtı emreden bir peygamber olarak anılır.", "Meryem 19:54–55 • Sâffât 37:100–107"),
    ProphetProfile("İshak", "İbrahim’e müjdelenen peygamberlerdendir; Yakub’un babasıdır.", "Hûd 11:71–73 • Sâffât 37:112–113"),
    ProphetProfile("Yakub", "Yusuf’un babasıdır. Sabır ve Allah’tan ümit kesmeme öğüdü kıssasında öne çıkar.", "Bakara 2:132–133 • Yûsuf 12"),
    ProphetProfile("Yusuf", "Kardeşlerinin kıskançlığı, kuyuya bırakılması, Mısır’daki imtihanları ve ailesiyle kavuşması anlatılır.", "Yûsuf 12:1–101"),
    ProphetProfile("Eyyûb", "Ağır imtihanı karşısındaki sabrı ve Allah’ın rahmetiyle şifaya kavuşması anlatılır.", "Enbiyâ 21:83–84 • Sâd 38:41–44"),
    ProphetProfile("Şuayb", "Medyen halkını ölçü ve tartıda hile yapmamaya, adalete ve tevhid inancına çağırdı.", "A’râf 7:85–93 • Hûd 11:84–95"),
    ProphetProfile("Musa", "Firavun’a gönderildi. Asa mucizesi, denizin yarılması, Tur’da vahiy ve İsrailoğullarıyla yaşananlar anlatılır.", "Tâhâ 20 • Kasas 28 • Şuarâ 26:10–68"),
    ProphetProfile("Harun", "Musa’nın kardeşi ve yardımcısı olarak görevlendirildi; peygamberlikte Musa’ya destek oldu.", "Tâhâ 20:29–36 • Meryem 19:53"),
    ProphetProfile("Zülkifl", "Sabreden ve salihlerden olduğu Kur’an’da anılır. Hakkında ayrıntılı bir kıssa verilmez.", "Enbiyâ 21:85–86 • Sâd 38:48"),
    ProphetProfile("Davud", "Kendisine Zebur verildi. Adaletle hükmetmesi, tesbihi ve demirin kendisine yumuşatılması anlatılır.", "İsrâ 17:55 • Enbiyâ 21:78–80 • Sâd 38:17–26"),
    ProphetProfile("Süleyman", "Davud’un ardından hükümranlık ve hikmet verildi. Kuşlarla konuşması ve Sebe melikesi kıssası anlatılır.", "Neml 27:15–44 • Sâd 38:30–40"),
    ProphetProfile("İlyas", "Baal’e tapınmayı bırakıp Allah’a kulluğa dönmeleri için kavmini uyardı.", "Sâffât 37:123–132"),
    ProphetProfile("Elyesa", "Kur’an’da seçkin ve hayırlı kullar arasında anılır; hayatının ayrıntıları verilmez.", "En’âm 6:86 • Sâd 38:48"),
    ProphetProfile("Yunus", "Kavminden ayrılması, balığın karnındaki duası ve Allah’ın onu kurtarması anlatılır.", "Enbiyâ 21:87–88 • Sâffât 37:139–148"),
    ProphetProfile("Zekeriyya", "İleri yaşında evlat duası kabul edildi ve Yahya ile müjdelendi.", "Âl-i İmrân 3:38–41 • Meryem 19:2–11"),
    ProphetProfile("Yahya", "Küçük yaşta hikmet verilen, temiz ve anne babasına iyi davranan bir peygamber olarak anılır.", "Âl-i İmrân 3:39 • Meryem 19:7–15"),
    ProphetProfile("İsa", "Meryem’e müjdelenerek babasız yaratıldı. Beşikte konuşması ve Allah’ın izniyle gösterdiği mucizeler anlatılır.", "Âl-i İmrân 3:45–55 • Meryem 19:16–36 • Mâide 5:110"),
    ProphetProfile("Muhammed", "Allah’ın son peygamberidir. Âlemlere rahmet olarak gönderilmiş, Kur’an kendisine vahyedilmiştir.", "Ahzâb 33:40 • Enbiyâ 21:107 • Fetih 48:29")
)

@Composable
fun ProphetsScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<String?>(null) }
    val filtered = prophetProfiles.filter { it.name.contains(query, ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            Column {
                Text("PEYGAMBERLERİMİZ", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Kur’an’da adı geçen 25 peygamber", color = Color(0xFF71847E), fontSize = 11.sp)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Peygamber ara") },
            singleLine = true
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.name }) { prophet ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        Modifier.fillMaxWidth().clickable {
                            expanded = if (expanded == prophet.name) null else prophet.name
                        }.padding(14.dp)
                    ) {
                        Text(prophet.name, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (expanded == prophet.name) {
                            Spacer(Modifier.height(7.dp))
                            Text(prophet.summary, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, lineHeight = 20.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("Kur’an’daki başlıca yerler: ${prophet.references}", color = Color(0xFF71847E), fontSize = 11.sp, lineHeight = 17.sp)
                        } else {
                            Text("Açıklama ve ayet yerleri", color = Color(0xFF71847E), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Text(
            "Bilgiler Kur’an ayetlerine dayalı kısa özetlerdir. Kur’an’da ayrıntısı verilmeyen konularda kesin tarih veya soy bilgisi eklenmemiştir.",
            color = Color(0xFF71847E), fontSize = 9.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp)
        )
    }
}
