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
            items(names.distinct().chunked(5)) { row ->
                SettingsTileGrid(row.map { SettingChoice(it, PersonalizationStore.label(context,it)) }) {
                    if (counters) section = it else selectedItem = it
                }
            }
        } else if (counters && selectedItem == null && section != null) {
            val active = section!!
            items(PersonalizationStore.builtinCounterNames(context,active).chunked(5)) { row ->
                SettingsTileGrid(row.map { SettingChoice(it, PersonalizationStore.counterLabel(context,active,it)) }) { selectedItem = it }
            }
        } else {
            val activeItem = selectedItem!!
            val key = if (counters) PersonalizationStore.counterKey(section!!,activeItem) else activeItem
            item {
                var value by remember(key) { mutableStateOf(PersonalizationStore.label(context,key,activeItem)) }
                OutlinedTextField(value, { value = it.take(64) }, label = { Text(activeItem) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("display-name-input"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { PersonalizationStore.saveLabel(context,key,""); value=activeItem }, modifier=Modifier.weight(1f)) { Text("Varsayılan") }
                    Button(onClick = { PersonalizationStore.saveLabel(context,key,value); back() }, modifier=Modifier.weight(1f), enabled=value.isNotBlank()) { Text("Kaydet") }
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
        item { CustomSettingsHeader(PersonalizationStore.label(context,"Özel Sayaçlar","ÖZEL SAYAÇLAR"), ::back) }
        val currentScope = scope
        if (currentScope == null) {
            items(PersonalizationStore.counterScopes.chunked(5)) { row ->
                SettingsTileGrid(row.map { SettingChoice(it, PersonalizationStore.scopeLabel(context,it)) }) { scope = it }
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
                Text("ŞU ANKİ TAMAMLANAN SAYI: ${CurrentWorshipCounts.get("Özel Sayaçlar",selected.id)}")
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick={ PersonalizationStore.adjust(context,selected.id,-1); if(selected.value>0) CurrentWorshipCounts.record("Özel Sayaçlar",selected.id,-1); refresh() },modifier=Modifier.weight(1f)) { Text("AZALT") }
                    Button(onClick={ PersonalizationStore.adjust(context,selected.id,1); if(selected.value<Int.MAX_VALUE) CurrentWorshipCounts.record("Özel Sayaçlar",selected.id,1); refresh() },modifier=Modifier.weight(1f)) { Text("ARTIR") }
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
                editor=false;refresh()
            }){Text("KAYDET")} },
            dismissButton={TextButton(onClick={editor=false}){Text("Vazgeç")}})
    }
    if (confirmDelete && selected != null) {
        AlertDialog(onDismissRequest={confirmDelete=false},title={Text("Sayaç kaldırılsın mı?")},text={Text(selected.name)},
            confirmButton={Button(onClick={PersonalizationStore.remove(context,selected.id);selectedId=null;confirmDelete=false;refresh()}){Text("Kaldır")}},
            dismissButton={TextButton(onClick={confirmDelete=false}){Text("Vazgeç")}})
    }
}
