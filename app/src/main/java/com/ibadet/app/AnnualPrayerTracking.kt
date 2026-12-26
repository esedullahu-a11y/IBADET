package com.ibadet.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val prayerMonths = listOf("OCAK","ŞUBAT","MART","NİSAN","MAYIS","HAZİRAN","TEMMUZ","AĞUSTOS","EYLÜL","EKİM","KASIM","ARALIK")
private const val prayerAnnualPrefs = "ibadet_prayer_yearly"
internal fun prayerAnnualKey(prayer:String,year:Int,month:Int) = "done:$prayer:$year:$month"
internal fun prayerAnnualYears(context:Context):List<Int> {
    val p=context.getSharedPreferences(prayerAnnualPrefs,Context.MODE_PRIVATE)
    return ((1995..2030).toList()+p.getStringSet("extra_years",emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }).distinct().sorted()
}
internal fun prayerAnnualNames(context:Context):List<String> {
    val custom=context.getSharedPreferences(prayerAnnualPrefs,Context.MODE_PRIVATE).getStringSet("custom_prayers",emptySet()).orEmpty()
    return (prayerCatalogGroups(widgetPrayerCategories).values.flatten().map(::prayerCatalogLabel)+custom).distinct()
}
internal fun prayerAnnualMarks(context:Context,prayer:String,year:Int,month:Int):Set<Int> =
    context.getSharedPreferences(prayerAnnualPrefs,Context.MODE_PRIVATE).getStringSet(prayerAnnualKey(prayer,year,month),emptySet()).orEmpty()
        .mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 1..30 } }.toSet()

@Composable
internal fun AnnualPrayerTrackingScreen(context:Context,onSettings:()->Unit,onBack:()->Unit) {
    var year by remember { mutableStateOf<Int?>(null) }
    var prayer by remember { mutableStateOf<String?>(null) }
    var month by remember { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    fun back() { when { month!=null -> month=null; prayer!=null -> prayer=null; year!=null -> year=null; else -> onBack() } }
    BackHandler { back() }
    val years=remember(refresh) { prayerAnnualYears(context) }
    val names=remember(refresh) { prayerAnnualNames(context) }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp, vertical=8.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("‹",Modifier.testTag("prayer-year-back").clickable { back() }.padding(end=10.dp),fontSize=32.sp,color=MaterialTheme.colorScheme.primary)
            Text("NAMAZLARIM",Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
            TextButton(onClick=onSettings,modifier=Modifier.testTag("prayer-year-settings")) { Text("⚙") }
        }
        when {
            year==null -> {
                Text("YIL SEÇ",fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary)
                LazyColumn(Modifier.weight(1f).testTag("prayer-year-list"),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(years) { y -> PrayerYearRow(y.toString(),"prayer-year-$y") { year=y } }
                }
            }
            prayer==null -> {
                Text(year.toString(),fontSize=16.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                LazyColumn(Modifier.weight(1f).testTag("prayer-name-list"),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(names) { name -> PrayerYearRow(name,"prayer-name-${name.hashCode()}") { prayer=name } }
                }
            }
            month==null -> {
                Text("$year • $prayer",fontSize=15.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.weight(1f).testTag("prayer-month-list"),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    items(prayerMonths.size) { i -> PrayerYearRow(prayerMonths[i],"prayer-month-$i") { month=i } }
                }
            }
            else -> {
                val selectedYear=year!!
                val selectedPrayer=prayer!!
                val selectedMonth=month!!
                val key=prayerAnnualKey(selectedPrayer,selectedYear,selectedMonth)
                var marks by remember(key) { mutableStateOf(prayerAnnualMarks(context,selectedPrayer,selectedYear,selectedMonth)) }
                Text("$selectedYear • $selectedPrayer • ${prayerMonths[selectedMonth]}",fontSize=14.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("TAMAMLANAN GÜNLER",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurface)
                    Text("${marks.size}/30",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary,modifier=Modifier.testTag("prayer-month-progress"))
                }
                LazyVerticalGrid(columns=GridCells.Fixed(5),modifier=Modifier.weight(1f).fillMaxWidth().testTag("prayer-day-grid"),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(30) { index ->
                        val n=index+1
                        val done=n in marks
                        Surface(shape=RoundedCornerShape(10.dp),color=if(done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            modifier=Modifier.height(48.dp).testTag("prayer-day-$n").clickable {
                                marks=if(done) marks-n else marks+n
                                context.getSharedPreferences(prayerAnnualPrefs,Context.MODE_PRIVATE).edit().putStringSet(key,marks.map { it.toString() }.toSet()).apply()
                            }) { Box(contentAlignment=Alignment.Center) { Text(n.toString(),fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=if(done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerYearRow(label:String,tag:String,onClick:()->Unit) {
    Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surface,
        border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.25f)),
        modifier=Modifier.fillMaxWidth().height(54.dp).testTag(tag).clickable(onClick=onClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=15.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),fontSize=14.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurface)
            Text("›",fontSize=22.sp,color=MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun PrayerAnnualSettingsScreen(context:Context,onBack:()->Unit) {
    val prefs=remember(context) { context.getSharedPreferences(prayerAnnualPrefs,Context.MODE_PRIVATE) }
    var yearInput by remember { mutableStateOf("") }
    var prayerInput by remember { mutableStateOf("") }
    var years by remember { mutableStateOf(prayerAnnualYears(context)) }
    var names by remember { mutableStateOf(prayerAnnualNames(context)) }
    Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("‹",Modifier.clickable(onClick=onBack).padding(end=10.dp),fontSize=32.sp,color=MaterialTheme.colorScheme.primary)
            Text("NAMAZLARIM AYARLARI",fontSize=19.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
        }
        Text("SENE EKLE",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        OutlinedTextField(yearInput,{yearInput=it.filter(Char::isDigit).take(4)},label={Text("YENİ SENE")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("prayer-add-year-input"))
        Button(onClick={
            val y=yearInput.toIntOrNull()
            if(y!=null && y>2030 && y !in years) {
                years=(years+y).distinct().sorted()
                prefs.edit().putStringSet("extra_years",years.filter { it !in 1995..2030 }.map(Int::toString).toSet()).apply()
                yearInput=""
            }
        },modifier=Modifier.fillMaxWidth().testTag("prayer-add-year")) { Text("SENEYİ EKLE") }
        Text("Yeni sene; bütün namaz başlıkları, 12 ay ve 1–30 gün yapısıyla otomatik oluşturulur.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Text("TÜM SENELERE NAMAZ EKLE",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        OutlinedTextField(prayerInput,{prayerInput=it},label={Text("NAMAZ ADI")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("prayer-add-name-input"))
        Button(onClick={
            val name=prayerInput.trim()
            if(name.isNotEmpty() && names.none { it.equals(name,true) }) {
                names=names+name
                prefs.edit().putStringSet("custom_prayers",names.filter { it !in prayerAnnualNames(context).filter { existing -> existing !in prefs.getStringSet("custom_prayers",emptySet()).orEmpty() } }.toSet()).apply()
                val custom=prefs.getStringSet("custom_prayers",emptySet()).orEmpty()+name
                prefs.edit().putStringSet("custom_prayers",custom).apply()
                prayerInput=""
            }
        },modifier=Modifier.fillMaxWidth().testTag("prayer-add-name")) { Text("BÜTÜN SENELERE EKLE") }
        Text("Eklenen namaz, mevcut ve sonradan eklenecek bütün senelerde aynı ay ve gün yapısıyla görünür.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Text("EKLENEN NAMAZLAR",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
        LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)) { items(names) { PrayerYearRow(it,"prayer-setting-name-${it.hashCode()}") {} } }
    }
}
