package com.ibadet.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Stable original section keys keep all existing settings and records intact. */
internal object HomeOrganization {
    val groups = linkedMapOf(
        "NAMAZ VE ORUÇ" to listOf("Namazlarım", "Oruçlarım", "Ramazanlarım", "Farz Namazlarımın Tesbihatları"),
        "KUR’AN VE ZİKİR" to listOf("Zikirlerim", "Hatimlerim", "Kur’an-ı Kerim", "Allah", "Peygamberlerimiz"),
        "TAKVİM VE KAYITLAR" to listOf("Takvimim", "Notlarım", "Geçmişlerim"),
        "ARAÇLAR VE AYARLAR" to listOf("Canlı Yayın", "Özel Sayaçlar", "Ayarlarım", "Başlık Görünümleri", "Widget İşlem Geçmişi")
    )
    val sections = mapOf(
        "Namazlarım" to ("Namazlarım" to "Farz, sünnet ve nafile namaz takibi"),
        "Oruçlarım" to ("Oruçlarım" to "Oruç günlerini ve hedeflerini takip et"),
        "Zikirlerim" to ("Zikirlerim" to "Zikir sayaçları ve kişisel hedefler"),
        "Hatimlerim" to ("Hatimlerim" to "Kur’an hatimlerini sayfa sayfa takip et"),
        "Kur’an-ı Kerim" to ("KUR'AN'I KERİM" to "Sureler, ayetler ve kaldığın yer"),
        "Peygamberlerimiz" to ("Peygamberlerimiz" to "Kur’an’da adı geçen peygamberler"),
        "Allah" to ("Allah" to "Allah’ın güzel isimleri ve zikir sayaçları"),
        "Canlı Yayın" to ("Canlı Yayın" to "Mekke ve Medine canlı yayınları"),
        "Notlarım" to ("Notlarım" to "Kişisel notlarını düzenle"),
        "Geçmişlerim" to ("Geçmişlerim" to "İşlem ve takip geçmişin"),
        "Ramazanlarım" to ("Ramazanlarım" to "Ramazan günlerini ve kayıtlarını takip et"),
        "Farz Namazlarımın Tesbihatları" to ("Farz Namazlarımın Tesbihatları" to "Beş vakit namazın tesbihat sayaçları"),
        "Takvimim" to ("Takvimim" to "Hicrî ve miladî günler, özel günler"),
        "Özel Sayaçlar" to ("Özel Sayaçlar" to "Bölümlere sayaç ekle ve yönet"),
        "Ayarlarım" to ("Ayarlarım" to "Tema ve uygulama tercihleri"),
        "Başlık Görünümleri" to ("Başlık Görünümleri" to "Bölüm simgelerini görsel veya yazı olarak kişiselleştir"),
        "Widget İşlem Geçmişi" to ("Widget İşlem Geçmişi" to "Widget onaylarını, retleri ve geri alınabilir işlemleri görüntüle")
    )
    fun normalize(order: List<String>, defaults: List<String>): List<String> =
        order.filter { it in defaults }.distinct() + defaults.filter { it !in order }
    fun move(order: List<String>, from: Int, delta: Int): List<String> {
        val to = from + delta
        if (from !in order.indices || to !in order.indices) return order
        return order.toMutableList().apply { add(to, removeAt(from)) }
    }
    private fun prefs(context: Context) = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
    private fun load(context: Context, key: String, defaults: List<String>) =
        normalize(prefs(context).getString(key, "").orEmpty().split("|"), defaults)
    fun loadGroups(context: Context) = load(context, "home_group_order", groups.keys.toList())
    fun loadSections(context: Context, group: String) = load(context, "home_section_order_" + group, groups[group].orEmpty())
    fun saveGroups(context: Context, order: List<String>) {
        prefs(context).edit().putString("home_group_order", normalize(order, groups.keys.toList()).joinToString("|")).apply()
    }
    fun saveSections(context: Context, group: String, order: List<String>) {
        prefs(context).edit().putString("home_section_order_" + group, normalize(order, groups[group].orEmpty()).joinToString("|")).apply()
    }
}

@Composable
internal fun HomeOrderSettings(context: Context, groupOrder: Boolean, onBack: () -> Unit) {
    var selected by remember { mutableStateOf(HomeOrganization.groups.keys.first()) }
    val groups = remember { HomeOrganization.loadGroups(context) }
    var order by remember(groupOrder, selected) {
        mutableStateOf(if (groupOrder) groups else HomeOrganization.loadSections(context, selected))
    }
    var chosen by remember(selected) { mutableStateOf<String?>(null) }
    var position by remember(selected) { mutableStateOf("") }
    fun save(value: List<String>) {
        order = value
        if (groupOrder) HomeOrganization.saveGroups(context, value) else HomeOrganization.saveSections(context, selected, value)
        android.widget.Toast.makeText(context,"KAYDEDİLDİ",android.widget.Toast.LENGTH_SHORT).show()
    }
    LazyColumn(Modifier.fillMaxSize().testTag("home-order-settings"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { CustomSettingsHeader(PersonalizationStore.label(context, if (groupOrder) "GRUP SIRALAMASI" else "BÖLÜM SIRALAMASI"), onBack) }
        if (!groupOrder) item {
            SettingsTileGrid(groups.map { SettingChoice(it, PersonalizationStore.label(context, it), selected = selected == it) }) { selected = it }
        }
        item { OutlinedButton(onClick = { save(if (groupOrder) HomeOrganization.groups.keys.toList() else HomeOrganization.groups.getValue(selected)) }) { Text("Varsayılan sıra") } }
        item {
            SettingsTileGrid(order.mapIndexed { index,value -> SettingChoice(value,"${index+1}. "+PersonalizationStore.label(context,value),selected=chosen==value) }) {
                chosen=it;position=(order.indexOf(it)+1).toString()
            }
        }
        if(chosen!=null) item {
            Text(PersonalizationStore.label(context,chosen!!))
            OutlinedTextField(position,{position=it.filter(Char::isDigit).take(3)},label={Text("SIRA NUMARASI")},singleLine=true)
            Button(onClick={
                val from=order.indexOf(chosen)
                val to=(position.toIntOrNull()?:1)-1
                save(HomeOrganization.move(order,from,to-from))
            },enabled=(position.toIntOrNull()?:0) in 1..order.size) { Text("KAYDET") }
        }
    }
}
