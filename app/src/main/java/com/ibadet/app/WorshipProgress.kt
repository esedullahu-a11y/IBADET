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
import androidx.compose.ui.graphics.asImageBitmap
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
        "Namazlarım" -> {
            val saved = prefs(context).getString("worship_prayer_order",null).orEmpty().split("\n")
            (saved.filter { it in widgetPrayerCategories } + widgetPrayerCategories).distinct().filter { it != "Genel" }
        }
        else -> PersonalizationStore.builtinCounterNames(context, section)
    }
    fun saveOrder(context:Context, section:String, names:List<String>) {
        if(section=="Namazlarım") prefs(context).edit().putString("worship_prayer_order",names.distinct().joinToString("\n")).apply()
        else if(section=="Zikirlerim") saveDhikrOrder(context,names)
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

internal fun worshipLabelLines(label:String):String = when {
    label.startsWith("BAŞLADIĞIM CÜZÜN ") -> label.replace("CÜZÜN ","CÜZÜN\n")
    else -> label.substringBeforeLast(" ")+"\n"+label.substringAfterLast(" ")
}

@Composable
internal fun WorshipSummary(context: Context, section: String, item: String, completed: Int, current: Int, hatimInfo: Pair<Int,Int>? = null, pageTarget: Int? = null) {
    val target = pageTarget ?: WorshipGoals.target(context, section, item)
    val noun = WorshipGoals.noun(section)
    val rows = listOf("TOPLAM HEDEFLENEN " + noun to target, "TAMAMLANAN " + noun to completed,
        "TAMAMLANMAYAN " + noun to (target-completed).coerceAtLeast(0)) +
        (if (hatimInfo == null) listOf("ŞU ANKİ TAMAMLANAN " + noun to current)
        else listOf("BAŞLADIĞIM CÜZÜN SAYISI" to hatimInfo.first, "BAŞLADIĞIM CÜZÜN SAYFASI" to hatimInfo.second))
    Column(Modifier.fillMaxWidth().testTag("worship-summary"), verticalArrangement=Arrangement.spacedBy(4.dp)) {

        rows.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                row.forEach { (label, number) ->
                    Surface(Modifier.weight(1f).height(72.dp), shape=androidx.compose.foundation.shape.RoundedCornerShape(9.dp), color=MaterialTheme.colorScheme.surface) {
                        Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                            PrayerFitText(worshipLabelLines(label),MaterialTheme.colorScheme.onSurface,12f,FontWeight.SemiBold,Modifier.fillMaxWidth().weight(1f))
                            PrayerFitText(number.toString(),MaterialTheme.colorScheme.primary,19f,FontWeight.Bold,Modifier.fillMaxWidth().height(24.dp).testTag("summary-value-"+label))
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
    var group by remember(section) { mutableStateOf<String?>(null) }
    if (group == null) {
        when (section) {
            TESBIHAT_SECTION -> {
                TesbihatAnnualSettingsScreen(context, onBack)
                return
            }
            "Namazlarım" -> {
                PrayerAnnualSettingsScreen(context, onBack)
                return
            }
            "Oruçlarım", "Zikirlerim" -> {
                AnnualWorshipSettings(context, section, onBack,
                    if (section == "Zikirlerim") ({ group = "sira" }) else null)
                return
            }
        }
    }
    var names by remember { mutableStateOf(WorshipGoals.names(context,section)) }
    var selected by remember(group) { mutableStateOf<String?>(null) }
    var savedNotice by remember(group) { mutableStateOf(false) }
    androidx.activity.compose.BackHandler { if(group!=null) group=null else onBack() }
    if(group=="hedef") {
        CompactGoalSettings(context,section,names) { group=null }
        return
    }
    LazyColumn(Modifier.fillMaxSize().testTag("worship-settings"),contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item { CustomSettingsHeader(upperTr(section)+" AYARLARI") { if(group!=null) group=null else onBack() } }
        if(group==null) item {
            val choices= listOf(SettingChoice("ad","AD DÜZENLEME"),SettingChoice("hedef","HEDEF VE SAYAÇ"),SettingChoice("ozel","AD VE HEDEF SAYI DÜZENLEME"))+
                when(section) {
                    "Zikirlerim" -> listOf(SettingChoice("sira","SIRALAMA DÜZENLEME"))
                    "Namazlarım" -> listOf(SettingChoice("sira","SIRALAMA DÜZENLEME"))
                    else -> emptyList()
                }
            SettingsMenuList(choices) { if(it=="ozel") onCustom() else group=it }
        } else if(group=="ekle") item {
            var name by remember { mutableStateOf("") }
            OutlinedTextField(name,{name=it.take(50)},label={Text("ZİKİR ADI")},singleLine=true)
            Button(onClick={
                val value=name.trim()
                if(value.isNotBlank() && names.none { it.equals(value,true) }) {
                    names=names+value; WorshipGoals.saveDhikrOrder(context,names); name=""
                }
            },enabled=name.isNotBlank()) { Text("EKLE") }
        } else {
            names.chunked(5).forEachIndexed { rowIndex, rowNames ->
            item(key="settings-row-"+rowIndex) {
                SettingsTileGrid(rowNames.mapIndexed { index,item ->
                    SettingChoice(item,(if(group=="sira") "${rowIndex*5+index+1}. " else "")+upperTr(PersonalizationStore.counterLabel(context,section,item)),selected=selected==item)
                }) { selected=it; savedNotice=false }
            }
            }
            selected?.let { item ->
                item(key="editor-"+item) {
                    val id=PersonalizationStore.counterKey(section,item)
                    var name by remember(item) { mutableStateOf(PersonalizationStore.counterLabel(context,section,item)) }
                    var position by remember(item) { mutableStateOf((names.indexOf(item)+1).toString()) }
                    Text(upperTr(PersonalizationStore.counterLabel(context,section,item)),fontSize=13.sp)
                    if(group=="ad") {
                        OutlinedTextField(name,{name=it.take(64);savedNotice=false},label={Text("AD")},singleLine=true,modifier=Modifier.fillMaxWidth())
                        Button(onClick={PersonalizationStore.saveLabel(context,id,name);savedNotice=true},enabled=name.isNotBlank()) { Text("KAYDET") }
                    } else if(group=="media") {
                        CounterMediaEditor(context,id)
                    } else if(group=="sira") {
                        OutlinedTextField(position,{position=it.filter(Char::isDigit).take(4);savedNotice=false},label={Text("SIRA NUMARASI")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true)
                        Button(onClick={
                            val from=names.indexOf(item)
                            val to=(position.toIntOrNull()?:1)-1
                            names=HomeOrganization.move(names,from,to-from)
                            WorshipGoals.saveOrder(context,section,names)
                            savedNotice=true
                        },enabled=(position.toIntOrNull()?:0) in 1..names.size) { Text("KAYDET") }
                    }
                    if(savedNotice) Text("KAYDEDİLDİ",color=MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

internal fun goalCategory(item:String):String = when {
    item=="Genel" -> "GENEL"
    item.startsWith("Farz") -> "FARZ"
    item.startsWith("Sünnet") -> "SÜNNET"
    item=="Nafile • Vitir" -> "VACİP"
    else -> "NAFİLE"
}

@Composable
private fun CompactGoalSettings(context:Context,section:String,names:List<String>,onBack:()->Unit) {
    androidx.activity.compose.BackHandler { onBack() }
    val categories=if(section=="Namazlarım") listOf("GENEL","FARZ","SÜNNET","VACİP","NAFİLE") else listOf("TÜMÜ")
    var category by remember { mutableStateOf(if(section=="Namazlarım") "FARZ" else "TÜMÜ") }
    var selectedItem by remember(category) { mutableStateOf<String?>(null) }
    val dirty = remember { mutableStateMapOf<String,Boolean>() }
    val visible=names.filter { category=="TÜMÜ" || goalCategory(it)==category }
    val targets=remember { mutableStateMapOf<String,String>().apply { names.forEach { put(it,WorshipGoals.target(context,section,it).toString()) } } }
    val dhikrPrefs=context.getSharedPreferences("ibadet_feature_Zikirlerim",Context.MODE_PRIVATE)
    val counts=remember { mutableStateMapOf<String,String>().apply { if(section=="Zikirlerim") names.forEach { put(it,dhikrPrefs.getInt("dhikr_"+it,ALLAH_DHIKR_BASELINE).toString()) } } }
    var saved by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().testTag("worship-goal-settings").padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        CustomSettingsHeader("HEDEF VE SAYAÇ",onBack)
        if(categories.size>1) SettingsTileGrid(categories.map { SettingChoice(it,it,selected=it==category) }) { category=it; saved=false }
        Text("HEDEF BELİRLE",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf(100,300,500,700,1000).forEach { preset ->
                OutlinedButton(onClick={selectedItem?.let { targets[it]=preset.toString();dirty[it]=true };saved=false},enabled=selectedItem!=null,modifier=Modifier.weight(1f).testTag("goal-preset-"+preset),contentPadding=PaddingValues(2.dp)) { Text(preset.toString(),fontSize=12.sp) }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            items(visible,key={it}) { item ->
                OutlinedButton(onClick={selectedItem=if(selectedItem==item) null else item;saved=false},modifier=Modifier.fillMaxWidth().testTag("goal-select-"+item)) { Text(upperTr(PersonalizationStore.counterLabel(context,section,item)),fontSize=12.sp) }
                if(selectedItem==item) {
                Surface(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                            Text(upperTr(PersonalizationStore.counterLabel(context,section,item).substringAfter(" • ")),modifier=Modifier.weight(1f),fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                            IconButton(onClick={targets[item]=((targets[item]?.toIntOrNull()?:0)-1).coerceAtLeast(0).toString();dirty[item]=true;saved=false},modifier=Modifier.size(34.dp)) { Text("−",fontSize=20.sp,color=MaterialTheme.colorScheme.primary) }
                            OutlinedTextField(targets[item].orEmpty(),{targets[item]=it.filter(Char::isDigit).take(9);dirty[item]=true;saved=false},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.width(89.dp).testTag("worship-goal-"+item),textStyle=androidx.compose.ui.text.TextStyle(fontSize=13.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center))
                            IconButton(onClick={targets[item]=((targets[item]?.toLongOrNull()?:0L)+1L).coerceAtMost(999999999L).toString();dirty[item]=true;saved=false},modifier=Modifier.size(34.dp)) { Text("+",fontSize=20.sp,color=MaterialTheme.colorScheme.primary) }
                        }
                        if(section=="Zikirlerim") OutlinedTextField(counts[item].orEmpty(),{counts[item]=it.filter(Char::isDigit).take(9);dirty[item]=true;saved=false},label={Text("TAMAMLANAN ZİKİRLERİM",fontSize=11.sp)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                    }
                }
            }
        }
        }
        Button(onClick={
            names.filter { it==selectedItem && dirty[it]==true }.forEach { item ->
                targets[item]?.toIntOrNull()?.let { WorshipGoals.save(context,section,item,it) }
                if(section=="Zikirlerim") {
                    val before=dhikrPrefs.getInt("dhikr_"+item,ALLAH_DHIKR_BASELINE)
                    val after=counts[item]?.toIntOrNull()?:before
                    if(before!=after) {
                        dhikrPrefs.edit().putInt("dhikr_"+item,after).apply()
                        CounterHistoryStore.recordChange(context,section,item,before,after,source="SETTINGS")
                    }
                }
            }
            if(section=="Zikirlerim") AllahDhikrWidgetProvider.refreshAll(context)
            selectedItem?.let { dirty.remove(it) }
            saved=true
        },modifier=Modifier.fillMaxWidth().testTag("worship-save-all"),enabled=selectedItem?.let { targets[it]?.toIntOrNull()!=null && (section!="Zikirlerim" || counts[it]?.toIntOrNull()!=null) }==true) { Text(if(saved) "KAYDEDİLDİ" else "KAYDET") }
    }
}

@Composable
private fun CounterMediaEditor(context:Context,id:String) {
    val prefs=remember { context.getSharedPreferences("ibadet_counter_media",Context.MODE_PRIVATE) }
    var description by remember(id) { mutableStateOf(prefs.getString(id+":description","").orEmpty()) }
    var picture by remember(id) { mutableStateOf(prefs.getString(id+":image","").orEmpty()) }
    var audio by remember(id) { mutableStateOf(prefs.getString(id+":audio","").orEmpty()) }
    val imagePicker=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null) { runCatching { context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; picture=uri.toString();prefs.edit().putString(id+":image",picture).apply() } }
    val audioPicker=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null) { runCatching { context.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; audio=uri.toString();prefs.edit().putString(id+":audio",audio).apply() } }
    OutlinedTextField(description,{description=it.take(4000)},label={Text("AÇIKLAMA")},modifier=Modifier.fillMaxWidth())
    Button(onClick={prefs.edit().putString(id+":description",description).apply()}) { Text("AÇIKLAMAYI KAYDET") }
    TextButton(onClick={description="";prefs.edit().remove(id+":description").apply()}) { Text("AÇIKLAMAYI SİL") }
    Row { TextButton(onClick={imagePicker.launch(arrayOf("image/*"))}) { Text(if(picture.isBlank()) "RESİM EKLE" else "RESMİ DEĞİŞTİR") }; TextButton(onClick={picture="";prefs.edit().remove(id+":image").apply()},enabled=picture.isNotBlank()) { Text("SİL") } }
    Row { TextButton(onClick={audioPicker.launch(arrayOf("audio/mpeg","audio/mp3"))}) { Text(if(audio.isBlank()) "SES EKLE" else "SESİ DEĞİŞTİR") }; TextButton(onClick={audio="";prefs.edit().remove(id+":audio").apply()},enabled=audio.isNotBlank()) { Text("SİL") } }
}

@Composable
internal fun CounterMediaPreview(context:Context,id:String) {
    val prefs=context.getSharedPreferences("ibadet_counter_media",Context.MODE_PRIVATE)
    val description=prefs.getString(id+":description","").orEmpty()
    val image=prefs.getString(id+":image","").orEmpty()
    val audio=prefs.getString(id+":audio","").orEmpty()
    var player by remember(id,audio) { mutableStateOf<android.media.MediaPlayer?>(null) }
    var error by remember(id) { mutableStateOf(false) }
    DisposableEffect(id,audio) { onDispose { player?.release(); player=null } }
    if(description.isNotBlank()) Text(description,modifier=Modifier.testTag("counter-media-description"),fontSize=13.sp)
    if(image.isNotBlank()) {
        val bitmap by produceState<android.graphics.Bitmap?>(null,image) {
            value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val uri=android.net.Uri.parse(image)
                    val options=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it,null,options) }
                    var sample=1
                    while(maxOf(options.outWidth,options.outHeight)/sample>1024) sample*=2
                    options.inJustDecodeBounds=false;options.inSampleSize=sample
                    context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it,null,options) }
                }.getOrNull()
            }
        }
        bitmap?.let { androidx.compose.foundation.Image(bitmap=it.asImageBitmap(),contentDescription="Sayaç resmi",modifier=Modifier.fillMaxWidth().heightIn(max=120.dp)) }
    }
    if(audio.isNotBlank()) {
        TextButton(onClick={
            if(player!=null) { player?.release();player=null }
            else {
                val next=android.media.MediaPlayer()
                try {
                    next.setDataSource(context,android.net.Uri.parse(audio))
                    next.setOnPreparedListener { it.start() }
                    next.setOnCompletionListener { it.release();player=null }
                    player=next;next.prepareAsync();error=false
                } catch(e:Exception) { next.release();player=null;error=true }
            }
        }) { Text(if(player==null) "SESİ DİNLE" else "SESİ DURDUR") }
        if(error) Text("Ses dosyası açılamadı.")
    }
}

internal fun prayerCatalogGroups(names:List<String>): Map<String,List<String>> = linkedMapOf(
    "FARZ NAMAZLARIMIN" to names.filter { it.startsWith("Farz • ") },
    "SÜNNET NAMAZLARIMIN" to names.filter { it.startsWith("Sünnet • ") },
    "VACİP VE NAFİLE NAMAZLARIM" to names.filter { it.startsWith("Nafile • ") }
)
internal fun prayerCatalogLabel(item:String):String {
    val name=upperTr(item.substringAfter(" • "))
    return when {
        item.startsWith("Farz • ") -> "$name NAMAZLARIMIN FARZI"
        item.startsWith("Sünnet • ") -> when {
            name.endsWith(" İLK") -> name.removeSuffix(" İLK")+" NAMAZLARIMIN İLK SÜNNETİ"
            name.endsWith(" SON") -> name.removeSuffix(" SON")+" NAMAZLARIMIN SON SÜNNETİ"
            else -> "$name NAMAZLARIMIN SÜNNETİ"
        }
        item.startsWith("Nafile • ") -> "$name NAMAZLARIM"
        else -> item
    }
}
