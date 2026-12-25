package com.ibadet.app

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow

internal fun upperTr(value: String) = value.uppercase(Locale("tr", "TR"))

/** Only this in-memory count resets on a fresh app opening. Persistent counts remain untouched. */
internal object CurrentWorshipCounts {
    private val values = MutableStateFlow<Map<Pair<String,String>,Int>>(emptyMap())
    val changes: kotlinx.coroutines.flow.StateFlow<Map<Pair<String,String>,Int>> get() = values
    @Synchronized fun get(section: String, item: String): Int = values.value[section to item] ?: 0
    @Synchronized fun record(section: String, item: String, delta: Int, reset: Boolean = false) {
        val key = section to item
        val next = if (reset) 0 else (get(section,item).toLong() + delta).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        values.value = values.value + (key to next)
    }
    @Synchronized fun clear() { values.value = emptyMap() }
}

@Composable
internal fun currentWorshipCount(section: String, item: String): Int {
    val values by CurrentWorshipCounts.changes.collectAsState()
    return values[section to item] ?: 0
}

internal object WorshipGoals {
    private fun prefs(context: Context) = context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
    private fun key(section: String, item: String) = "worship_goal_" + section + ":" + item
    fun default(section: String): Int = when(section) {
        "Hatimlerim" -> 1
        "Zikirlerim", "Allah", "Farz Namazlarımın Tesbihatları" -> 100
        else -> 30
    }
    fun target(context: Context, section: String, item: String): Int {
        val legacy = if (section == "Oruçlarım") context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE).getInt("fasting_target", 0).takeIf { it > 0 } else null
        return prefs(context).getInt(key(section,item), legacy ?: default(section)).coerceAtLeast(0)
    }
    fun save(context: Context, section: String, item: String, value: Int) {
        prefs(context).edit().putInt(key(section,item), value.coerceAtLeast(0)).apply()
    }
    fun names(context: Context, section: String): List<String> = when(section) {
        "Namazlarım" -> widgetPrayerCategories
        else -> PersonalizationStore.builtinCounterNames(context, section)
    }
    fun noun(section: String) = when(section) {
        "Namazlarım" -> "NAMAZLARIM"
        "Oruçlarım" -> "ORUÇLARIM"
        "Ramazanlarım" -> "ORUÇLARIM"
        "Hatimlerim" -> "HATİMLERİM"
        else -> "ZİKİRLERİM"
    }
    fun dhikrOrder(context: Context) = PersonalizationStore.builtinCounterNames(context,"Zikirlerim")
    fun saveDhikrOrder(context: Context, names: List<String>) {
        context.getSharedPreferences("ibadet_feature_Zikirlerim",Context.MODE_PRIVATE)
            .edit().putString("dhikr_names",names.distinct().joinToString("\n")).apply()
        AllahDhikrWidgetProvider.refreshAll(context)
    }
}

@Composable
internal fun WorshipSummary(context: Context, section: String, item: String, completed: Int, current: Int, hatimInfo: Pair<Int,Int>? = null) {
    val target = WorshipGoals.target(context, section, item)
    val noun = WorshipGoals.noun(section)
    val rows = listOf("TOPLAM HEDEFLENEN " + noun to target, "TAMAMLANAN " + noun to completed,
        "TAMAMLANMAYAN " + noun to (target-completed).coerceAtLeast(0)) +
        (if (hatimInfo == null) listOf("ŞU ANKİ TAMAMLANAN " + noun to current)
        else listOf("BAŞLADIĞIM CÜZÜN SAYISI" to hatimInfo.first, "BAŞLADIĞIM CÜZÜN SAYFASI" to hatimInfo.second))
    Column(Modifier.fillMaxWidth().testTag("worship-summary"), verticalArrangement=Arrangement.spacedBy(4.dp)) {
        rows.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                row.forEach { (label, number) ->
                    Surface(Modifier.weight(1f).height(58.dp), shape=androidx.compose.foundation.shape.RoundedCornerShape(9.dp), color=MaterialTheme.colorScheme.surface) {
                        Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(label,color=MaterialTheme.colorScheme.onSurface,fontSize=10.sp,fontWeight=FontWeight.SemiBold,maxLines=2,textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.weight(1f).fillMaxWidth())
                            Text(number.toString(),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,fontSize=17.sp)
                        }
                    }
                }
                repeat(2-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun WorshipSectionSettings(context: Context, section: String, onCustom: () -> Unit, onBack: () -> Unit) {
    var group by remember { mutableStateOf<String?>(null) }
    var names by remember { mutableStateOf(WorshipGoals.names(context,section)) }
    androidx.activity.compose.BackHandler(enabled=group!=null) { group=null }
    LazyColumn(Modifier.fillMaxSize().testTag("worship-settings"),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item { CustomSettingsHeader(upperTr(section)+" AYARLARI") { if(group!=null) group=null else onBack() } }
        if(group==null) item {
            val choices= listOf(SettingChoice("ad","AD DÜZENLEME"),SettingChoice("hedef","HEDEF VE SAYAÇ"),SettingChoice("ozel","ÖZEL SAYAÇLAR"))+
                if(section=="Zikirlerim") listOf(SettingChoice("sira","ZİKİR SIRALAMASI"),SettingChoice("ekle","ZİKİR EKLE")) else emptyList()
            SettingsTileGrid(choices) { if(it=="ozel") onCustom() else group=it }
        } else if(group=="ekle") item {
            var name by remember { mutableStateOf("") }
            OutlinedTextField(name,{name=it.take(50)},label={Text("ZİKİR ADI")},singleLine=true)
            Button(onClick={
                val value=name.trim()
                if(value.isNotBlank() && names.none { it.equals(value,true) }) {
                    names=names+value; WorshipGoals.saveDhikrOrder(context,names); name=""
                }
            },enabled=name.isNotBlank()) { Text("EKLE") }
        } else items(names,key={it}) { item ->
            val id=PersonalizationStore.counterKey(section,item)
            var name by remember(item) { mutableStateOf(PersonalizationStore.counterLabel(context,section,item)) }
            var target by remember(item) { mutableStateOf(WorshipGoals.target(context,section,item).toString()) }
            val dp=context.getSharedPreferences("ibadet_feature_Zikirlerim",Context.MODE_PRIVATE)
            var count by remember(item) { mutableStateOf(dp.getInt("dhikr_"+item,ALLAH_DHIKR_BASELINE).toString()) }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(upperTr(PersonalizationStore.counterLabel(context,section,item)),fontWeight=FontWeight.Bold)
                    when(group) {
                        "ad" -> {
                            OutlinedTextField(name,{name=it.take(64)},label={Text("AD")},singleLine=true,modifier=Modifier.fillMaxWidth())
                            Button(onClick={PersonalizationStore.saveLabel(context,id,name)},enabled=name.isNotBlank()) { Text("KAYDET") }
                        }
                        "hedef" -> {
                            OutlinedTextField(target,{target=it.filter(Char::isDigit).take(9)},label={Text("HEDEF")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                            if(section=="Zikirlerim") OutlinedTextField(count,{count=it.filter(Char::isDigit).take(9)},label={Text("TAMAMLANAN ZİKİRLERİM")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                            Button(onClick={
                                WorshipGoals.save(context,section,item,target.toIntOrNull()?:0)
                                if(section=="Zikirlerim") {
                                    val before=dp.getInt("dhikr_"+item,ALLAH_DHIKR_BASELINE)
                                    val after=count.toIntOrNull()?:before
                                    dp.edit().putInt("dhikr_"+item,after).apply()
                                    CounterHistoryStore.recordChange(context,section,item,before,after,source="SETTINGS")
                                    AllahDhikrWidgetProvider.refreshAll(context)
                                }
                            },enabled=target.isNotBlank()) { Text("KAYDET") }
                        }
                        "sira" -> Row(verticalAlignment=Alignment.CenterVertically) {
                            val index=names.indexOf(item)
                            OutlinedButton(onClick={names=HomeOrganization.move(names,index,-1);WorshipGoals.saveDhikrOrder(context,names)},enabled=index>0) { Text("↑") }
                            OutlinedButton(onClick={names=HomeOrganization.move(names,index,1);WorshipGoals.saveDhikrOrder(context,names)},enabled=index<names.lastIndex) { Text("↓") }
                        }
                    }
                }
            }
        }
    }
}
