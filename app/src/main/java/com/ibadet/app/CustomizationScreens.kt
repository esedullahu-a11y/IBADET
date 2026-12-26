package com.ibadet.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class SettingChoice(val id: String, val title: String, val colors: List<Color> = emptyList(), val selected: Boolean = false)

private fun breakTitle(title: String): String {
    val words = title.split(" ").filter { it.isNotBlank() }
    val lines = mutableListOf<String>()
    words.forEach { word ->
        if (lines.isEmpty() || lines.last().length + 1 + word.length > 10) lines.add(word)
        else lines[lines.lastIndex] += " $word"
    }
    return lines.joinToString("\n")
}

@Composable
internal fun SettingsTileGrid(choices: List<SettingChoice>, onClick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        choices.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { choice ->
                    Card(
                        Modifier.weight(1f).height(82.dp).testTag("settings-choice-${choice.id}").clickable { onClick(choice.id) },
                        shape = RoundedCornerShape(9.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(if (choice.selected) 2.dp else 1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if(choice.selected) 1f else 0.35f))
                    ) {
                        Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (choice.colors.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().height(20.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                    choice.colors.forEach { color ->
                                        Box(Modifier.weight(1f).fillMaxHeight().background(color, RoundedCornerShape(3.dp)))
                                    }
                                }
                            }
                            PrayerFitText(breakTitle(choice.title), MaterialTheme.colorScheme.onSurface,
                                11f, FontWeight.SemiBold, Modifier.fillMaxWidth().weight(1f))
                        }
                    }
                }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

internal object SettingsMenuStyle {
    const val CARD = "cards"
    const val GROUPED = "grouped"
    const val TILES = "tiles"
    val choices = listOf(SettingChoice(CARD,"TASARIM 1"),SettingChoice(GROUPED,"TASARIM 2"),SettingChoice(TILES,"TASARIM 3"))
    fun normalize(value: String?): String = value?.takeIf { it in listOf(CARD,GROUPED,TILES) } ?: GROUPED
    fun load(context: Context): String = normalize(context.getSharedPreferences("ibadet_preferences",Context.MODE_PRIVATE).getString("settings_menu_style",null))
    fun save(context:Context,value:String) { context.getSharedPreferences("ibadet_preferences",Context.MODE_PRIVATE).edit().putString("settings_menu_style",normalize(value)).apply() }
}
private fun settingsSymbol(id: String): String = when {
    id == "ad" || id.contains("AD DÜZENLEME") || id.contains("Adları") -> "✎"
    id == "hedef" || id.contains("SAYAÇ") || id.contains("Sayaç") -> "◎"
    id == "sira" || id.contains("SIRALA") -> "↕"
    id == "ozel" || id == "ekle" || id.contains("EKLE") -> "+"
    id.contains("RENK") || id.contains("TEMA") -> "◉"
    id.contains("BİLDİRİM") || id.contains("SES") -> "♬"
    id.contains("YEDEK") -> "⇩"
    id.contains("KART") || id.contains("GÖRÜNÜM") || id.contains("TASARIM") -> "▦"
    else -> "⚙"
}

internal fun settingsGroup(id:String):String = when(id) {
    "ARAYÜZ RENK AYARI","AYAR MENÜSÜ TASARIMI","VAKİT KARTLARI ARAYÜZ AYARI","GENEL GÖRÜNÜM" -> "GÖRÜNÜM"
    "AD DÜZENLEME","SAYAÇ DÜZENLEME","SIRALAMA DÜZENLEME" -> "KİŞİSELLEŞTİRME"
    "BİLDİRİMLER","YEDEKLEME" -> "UYGULAMA"
    "ad","hedef","sira" -> "DÜZENLEME"
    "ozel","ekle" -> "KİŞİSEL SAYAÇLAR"
    else -> ""
}

@Composable
private fun MenuChoiceRow(choice:SettingChoice,individual:Boolean,onClick:(String)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=50.dp).testTag("settings-choice-"+choice.id).clickable { onClick(choice.id) }.padding(horizontal=10.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(36.dp).then(if(individual) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha=.11f),RoundedCornerShape(10.dp)) else Modifier),contentAlignment=Alignment.Center) {
            Text(settingsSymbol(choice.id),fontSize=19.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary)
        }
        Text(upperTr(choice.title),modifier=Modifier.weight(1f),fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurface)
        Text("›",fontSize=24.sp,color=MaterialTheme.colorScheme.primary)
    }
}

/** The three designs affect navigation menus only, not five-column palette/value pickers. */
@Composable
internal fun SettingsMenuList(choices: List<SettingChoice>, onClick: (String) -> Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current
    val style=SettingsMenuStyle.load(context)
    Column(Modifier.fillMaxWidth().testTag("settings-menu-"+style),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        if(style==SettingsMenuStyle.CARD) {
            choices.forEach { choice ->
                Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface,
                    border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.12f))) {
                    MenuChoiceRow(choice,true,onClick)
                }
            }
        } else {
            choices.groupBy { settingsGroup(it.id) }.forEach { (group,entries) ->
                if(group.isNotEmpty()) Text(group,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,fontSize=11.sp,modifier=Modifier.padding(horizontal=4.dp))
                if(style==SettingsMenuStyle.GROUPED) {
                    Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface) {
                        Column(Modifier.fillMaxWidth()) {
                            entries.forEachIndexed { i,choice ->
                                MenuChoiceRow(choice,false,onClick)
                                if(i<entries.lastIndex) HorizontalDivider(Modifier.padding(horizontal=12.dp),color=MaterialTheme.colorScheme.primary.copy(alpha=.1f))
                            }
                        }
                    }
                } else entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        row.forEach { choice ->
                            Surface(Modifier.weight(1f).heightIn(min=88.dp).testTag("settings-choice-"+choice.id).clickable{onClick(choice.id)},shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface) {
                                Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                    Text(settingsSymbol(choice.id),fontSize=23.sp,color=MaterialTheme.colorScheme.primary)
                                    Text(upperTr(choice.title),fontSize=12.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        if(row.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsMenuStylePicker(context:Context) {
    var style by remember { mutableStateOf(SettingsMenuStyle.load(context)) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        SettingsMenuStyle.choices.forEach { choice ->
            Card(Modifier.weight(1f).testTag("settings-choice-"+choice.id).clickable { style=choice.id;SettingsMenuStyle.save(context,choice.id) },
                shape=RoundedCornerShape(12.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),
                border=androidx.compose.foundation.BorderStroke(if(style==choice.id) 2.dp else 1.dp,MaterialTheme.colorScheme.primary.copy(alpha=if(style==choice.id) 1f else .25f))) {
                Column(Modifier.padding(5.dp),verticalArrangement=Arrangement.spacedBy(3.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Column(Modifier.fillMaxWidth().height(80.dp).background(MaterialTheme.colorScheme.background,RoundedCornerShape(7.dp)).padding(4.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        when(choice.id) {
                            SettingsMenuStyle.CARD -> repeat(4) { Box(Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surface,RoundedCornerShape(4.dp)).padding(3.dp)) { Box(Modifier.width(18.dp).height(3.dp).background(MaterialTheme.colorScheme.primary)) } }
                            SettingsMenuStyle.GROUPED -> repeat(2) { Column(Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surface,RoundedCornerShape(4.dp)).padding(4.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) { Box(Modifier.width(18.dp).height(3.dp).background(MaterialTheme.colorScheme.primary));HorizontalDivider();Box(Modifier.width(24.dp).height(3.dp).background(MaterialTheme.colorScheme.primary)) } }
                            else -> repeat(3) { Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(3.dp)) { repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surface,RoundedCornerShape(4.dp)).padding(3.dp)){Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary))} } } }
                        }
                    }
                    Text(choice.title,fontSize=12.sp,fontWeight=FontWeight.Bold)
                    if(choice.id==SettingsMenuStyle.GROUPED) Text("VARSAYILAN",fontSize=9.sp,color=MaterialTheme.colorScheme.primary)
                    if(style==choice.id) Text("SEÇİLİ",fontSize=9.sp,color=MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
internal fun CustomSettingsHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("‹", Modifier.clickable(onClick = onBack).padding(end = 12.dp), color = MaterialTheme.colorScheme.primary, fontSize = 32.sp)
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun LabelSettingsScreen(context: Context, counters: Boolean, groupsOnly: Boolean = false, onBack: () -> Unit) {
    var section by remember { mutableStateOf<String?>(null) }
    var selectedItem by remember { mutableStateOf<String?>(null) }
    fun back() {
        if (selectedItem != null) selectedItem = null else if (section != null) section = null else onBack()
    }
    BackHandler(enabled = section != null || selectedItem != null) { back() }
    LazyColumn(Modifier.fillMaxSize().testTag("label-settings"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { CustomSettingsHeader(PersonalizationStore.label(context,if(groupsOnly) "Grup Adları" else if(counters) "Sayaç Adları" else "Bölüm Adları",if(groupsOnly) "GRUP ADLARI" else if(counters) "SAYAÇ ADLARI" else "BÖLÜM ADLARI"), ::back) }
        if (section == null && selectedItem == null) {
            val names = if (groupsOnly) HomeOrganization.groups.keys.toList() + settingsGroups.map { it.first } else if (counters) PersonalizationStore.sections.filter { PersonalizationStore.builtinCounterNames(context,it).isNotEmpty() } else PersonalizationStore.sections + settingsGroups.map { it.first } + settingsChildren.values.flatten() + listOf("VAKİT KARTLARIN TASARIMI", "VAKİT KARTLARIN RENKLERİ", "Vakit Adları", "Bölüm Adları", "Sayaç Adları", "Özel Sayaçlar")
            item {
                SettingsTileGrid(names.distinct().map { SettingChoice(it, PersonalizationStore.label(context,it)) }) {
                    if (counters) section = it else selectedItem = it
                }
            }
        } else if (counters && selectedItem == null && section != null) {
            val active = section!!
            item {
                SettingsTileGrid(WorshipGoals.names(context,active).map { SettingChoice(it, PersonalizationStore.counterLabel(context,active,it)) }) { selectedItem = it }
            }
        } else {
            val activeItem = selectedItem!!
            val key = if (counters) PersonalizationStore.counterKey(section!!,activeItem) else activeItem
            item {
                var value by remember(key) { mutableStateOf(PersonalizationStore.label(context,key,activeItem)) }
                OutlinedTextField(value, { value = it.take(64) }, label = { Text(activeItem) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("display-name-input"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { PersonalizationStore.saveLabel(context,key,""); value=activeItem }, modifier=Modifier.weight(1f)) { Text("Varsayılan") }
                    Button(onClick = { PersonalizationStore.saveLabel(context,key,value); android.widget.Toast.makeText(context,"KAYDEDİLDİ",android.widget.Toast.LENGTH_SHORT).show(); back() }, modifier=Modifier.weight(1f), enabled=value.isNotBlank()) { Text("Kaydet") }
                }
            }
        }
    }
}

@Composable
internal fun PersonalCounterScreen(context: Context, initialScope: String?, onBack: () -> Unit) {
    var scope by remember(initialScope) { mutableStateOf(initialScope) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf(PersonalizationStore.counters(context)) }
    var editor by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val selected = rows.firstOrNull { it.id == selectedId }
    fun refresh() { rows = PersonalizationStore.counters(context) }
    fun back() {
        if (selectedId != null) selectedId = null
        else if (scope != null && initialScope == null) scope = null
        else onBack()
    }
    BackHandler(enabled = selectedId != null || (scope != null && initialScope == null)) { back() }
    LazyColumn(Modifier.fillMaxSize().testTag("personal-counter-screen"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { CustomSettingsHeader("AD VE HEDEF SAYI DÜZENLEME", ::back) }
        val currentScope = scope
        if (currentScope == null) {
            item {
                SettingsMenuList(PersonalizationStore.counterScopes.map { SettingChoice(it, PersonalizationStore.scopeLabel(context,it)) }) { scope = it }
            }
        } else if (selected == null) {
            item {
                Text(PersonalizationStore.scopeLabel(context,currentScope), fontWeight = FontWeight.Bold)
                Button(onClick = { editor = true }, modifier = Modifier.fillMaxWidth().testTag("custom-add-counter")) { Text("SAYAÇ EKLE") }
            }
            val sectionRows = rows.filter { it.section == currentScope }
            items(sectionRows.chunked(5)) { row ->
                SettingsTileGrid(row.map { SettingChoice(it.id,it.name + "\n" + it.value) }) { selectedId = it }
            }
            if (sectionRows.isEmpty()) item { Text("Henüz özel sayaç yok.", color=MaterialTheme.colorScheme.onSurface) }
        } else {
            item {
                Text(selected.name, fontSize=20.sp,fontWeight=FontWeight.Bold)
                Text("HEDEFLENEN SAYI: ${selected.target}")
                Text("TAMAMLANAN SAYI: ${selected.value}")
                Text("TAMAMLANMAYAN SAYI: ${(selected.target-selected.value).coerceAtLeast(0)}")
                Text("ŞU ANKİ TAMAMLANAN SAYI: ${currentWorshipCount("Özel Sayaçlar",selected.id)}")
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick={ PersonalizationStore.adjust(context,selected.id,-1); if(selected.value>0) CurrentWorshipCounts.record("Özel Sayaçlar",selected.id,-1); refresh() },modifier=Modifier.size(width=48.dp,height=44.dp),contentPadding=PaddingValues(0.dp)) { Text("−",fontSize=23.sp) }
                    Button(onClick={ PersonalizationStore.adjust(context,selected.id,1); if(selected.value<Int.MAX_VALUE) CurrentWorshipCounts.record("Özel Sayaçlar",selected.id,1); refresh() },modifier=Modifier.size(width=48.dp,height=44.dp),contentPadding=PaddingValues(0.dp)) { Text("+",fontSize=23.sp) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick={ editor=true },modifier=Modifier.weight(1f)) { Text("DÜZENLE") }
                    OutlinedButton(onClick={ confirmDelete=true },modifier=Modifier.weight(1f)) { Text("KALDIR") }
                }
            }
        }
    }
    if (editor && scope != null) {
        var name by remember { mutableStateOf(selected?.name ?: "") }
        var target by remember { mutableStateOf(selected?.target?.toString() ?: "0") }
        var value by remember { mutableStateOf(selected?.value?.toString() ?: "0") }
        AlertDialog(onDismissRequest = { editor=false }, title={ Text(if(selected==null) "SAYAÇ EKLE" else "SAYAÇ DÜZENLE") },
            text={ Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(name,{name=it.take(64)},label={Text("Sayaç adı")},singleLine=true,modifier=Modifier.testTag("custom-counter-name"))
                OutlinedTextField(target,{target=it.filter(Char::isDigit).take(9)},label={Text("Hedef sayı")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                OutlinedTextField(value,{value=it.filter(Char::isDigit).take(9)},label={Text("Şu anki sayı")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            } },
            confirmButton={ Button(enabled=name.isNotBlank(),onClick={
                if(selected==null) selectedId=PersonalizationStore.add(context,scope!!,name,target.toIntOrNull()?:0,value.toIntOrNull()?:0).id
                else PersonalizationStore.edit(context,selected.id,name,target.toIntOrNull()?:0,value.toIntOrNull()?:0)
                editor=false;refresh();android.widget.Toast.makeText(context,"KAYDEDİLDİ",android.widget.Toast.LENGTH_SHORT).show()
            }){Text("KAYDET")} },
            dismissButton={TextButton(onClick={editor=false}){Text("Vazgeç")}})
    }
    if (confirmDelete && selected != null) {
        AlertDialog(onDismissRequest={confirmDelete=false},title={Text("Sayaç kaldırılsın mı?")},text={Text(selected.name)},
            confirmButton={Button(onClick={PersonalizationStore.remove(context,selected.id);selectedId=null;confirmDelete=false;refresh()}){Text("Kaldır")}},
            dismissButton={TextButton(onClick={confirmDelete=false}){Text("Vazgeç")}})
    }
}

@Composable
internal fun SectionPersonalCounters(context:Context, section:String) {
    var rows by remember(section) { mutableStateOf(PersonalizationStore.counters(context).filter { it.section==section }) }
    var selected by remember(section) { mutableStateOf<String?>(null) }
    if(rows.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp).testTag("section-personal-counters")) {
        
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            rows.forEach { row ->
                Button(onClick={selected=row.id},modifier=Modifier.fillMaxWidth().testTag("section-counter-"+row.id)) { Text(row.name+" • "+row.value) }
            }
        }
    }
    val row=rows.firstOrNull { it.id==selected }
    if(row!=null) AlertDialog(onDismissRequest={selected=null},title={Text(row.name)},text={
        Column {
            Text("HEDEFLENEN SAYI: "+row.target)
            Text("TAMAMLANAN SAYI: "+row.value)
            Text("TAMAMLANMAYAN SAYI: "+(row.target-row.value).coerceAtLeast(0))
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick={PersonalizationStore.adjust(context,row.id,-1);rows=PersonalizationStore.counters(context).filter { it.section==section }},modifier=Modifier.size(width=48.dp,height=44.dp),contentPadding=PaddingValues(0.dp)) { Text("−",fontSize=23.sp) }
                Button(onClick={PersonalizationStore.adjust(context,row.id,1);rows=PersonalizationStore.counters(context).filter { it.section==section }},modifier=Modifier.size(width=48.dp,height=44.dp),contentPadding=PaddingValues(0.dp)) { Text("+",fontSize=23.sp) }
            }
        }
    },confirmButton={TextButton(onClick={selected=null}) { Text("KAPAT") }})
}
