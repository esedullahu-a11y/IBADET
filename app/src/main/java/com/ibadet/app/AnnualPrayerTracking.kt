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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign

private val annualGreen = Color(0xFF17694F)

@Composable
internal fun AnnualPrayerTrackingScreen(context: Context, onSettings: () -> Unit, onBack: () -> Unit,
    tesbihat: Boolean = false
) {
    val tag = if (tesbihat) "tesbihat" else "prayer"
    val title = if (tesbihat) upperTr(TESBIHAT_SECTION) else "NAMAZLARIM"
    var year by remember { mutableStateOf<Int?>(null) }
    var prayer by remember { mutableStateOf<String?>(null) }
    var month by remember { mutableStateOf<Int?>(null) }
    val store = remember(context, tesbihat) { AnnualPrayerStore(context, tesbihat) }
    val years = remember(store) { store.years() }
    val yearState = rememberLazyListState()
    val groupState = key(year) { rememberLazyListState() }
    var expanded by remember(year) { mutableIntStateOf(-1) }
    fun back() { when { month!=null -> month=null; prayer!=null -> prayer=null; year!=null -> year=null; else -> onBack() } }
    BackHandler { back() }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp, vertical=8.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("‹",Modifier.testTag("$tag-year-back").clickable { back() }.padding(end=10.dp),fontSize=32.sp,color=MaterialTheme.colorScheme.primary)
            Text(title, Modifier.weight(1f), fontSize = if (tesbihat) 15.sp else 20.sp,
                lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick=onSettings,modifier=Modifier.testTag("$tag-year-settings")) { Text("⚙", Modifier.semantics { contentDescription = "Ayarlar" }, fontSize = 19.sp) }
        }
        when {
            year==null -> {
                Text("YIL SEÇ",fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary)
                LazyColumn(Modifier.weight(1f).testTag("$tag-year-list"), state = yearState,
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(years, key = { it }) { y ->
                        PrayerYearRow(y.toString(), "$tag-year-$y", store.yearDone(y)) { year = y }
                    }
                }
            }
            prayer == null -> {
                val y = requireNotNull(year)
                val groups = remember(y) { store.groups(y) }
                Text(y.toString(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                LazyColumn(Modifier.weight(1f).testTag("$tag-name-list"), state = groupState,
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (tesbihat) {
                        groups.forEachIndexed { index, group ->
                            items(group.names, key = { "tesbihat-$index-$it" }) { name ->
                                val base = name == group.title
                                val rowTag = if (base) "tesbihat-time-$index" else "tesbihat-name-$name"
                                PrayerYearRow(name, rowTag, store.prayerDone(name, y), highlighted = base) {
                                    prayer = name
                                }
                            }
                        }
                    } else groups.forEachIndexed { index, group ->
                        item(key = "header-$index") {
                            PrayerYearRow(group.title, "annual-prayer-group-$index", store.groupDone(group, y),
                                expanded = expanded == index) {
                                expanded = if (expanded == index) -1 else index
                            }
                        }
                        if (expanded == index) {
                            items(group.names, key = { "name-$index-$it" }) { name ->
                                PrayerYearRow(name, "$tag-name-${name.hashCode()}", store.prayerDone(name, y)) {
                                    prayer = name
                                }
                            }
                        }
                    }
                }
            }
            month == null -> {
                val y = requireNotNull(year)
                val name = requireNotNull(prayer)
                Text("$y • $name", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f).testTag("$tag-month-list"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(prayerMonths.size) { i ->
                        PrayerYearRow(prayerMonths[i], "$tag-month-$i", store.monthDone(name, y, i)) { month = i }
                    }
                }
            }
            else -> {
                val selectedYear=year!!
                val selectedPrayer=prayer!!
                val selectedMonth=month!!
                val key=prayerAnnualKey(selectedPrayer,selectedYear,selectedMonth)
                var marks by remember(key) { mutableStateOf(store.marks(selectedPrayer, selectedYear, selectedMonth)) }
                Text("$selectedYear • $selectedPrayer • ${prayerMonths[selectedMonth]}",fontSize=14.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("TAMAMLANAN GÜNLER",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurface)
                    Text("${marks.size}/30",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary,modifier=Modifier.testTag("$tag-month-progress"))
                }
                LazyVerticalGrid(columns=GridCells.Fixed(5),modifier=Modifier.weight(1f).fillMaxWidth().testTag("$tag-day-grid"),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(30) { index ->
                        val n=index+1
                        val done=n in marks
                        Surface(shape = RoundedCornerShape(10.dp),
                            color = if (done) annualGreen else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.height(48.dp).testTag("$tag-day-$n").clickable {
                                marks = if (n in marks) marks - n else marks + n
                                store.saveMarks(selectedPrayer, selectedYear, selectedMonth, marks)
                            }) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(n.toString(), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                    color = if (done) Color.White else MaterialTheme.colorScheme.onSurface)
                                if (done) AnnualTick("$tag-day-$n", Modifier.align(Alignment.TopEnd))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnnualTick(tag: String, modifier: Modifier = Modifier) {
    Box(modifier.size(17.dp).background(Color.White, CircleShape).testTag("$tag-complete")
        .semantics { contentDescription = "Tamamlandı" }, contentAlignment = Alignment.Center) {
        Text("✓", color = Color(0xFF148344), fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PrayerYearRow(label: String, tag: String, done: Boolean, expanded: Boolean? = null, highlighted: Boolean = false, onClick: () -> Unit) {
    val header = expanded != null || highlighted
    Surface(shape = RoundedCornerShape(10.dp),
        color = if (header) annualGreen else MaterialTheme.colorScheme.surface,
        border = if (header) null else BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .22f)),
        modifier = Modifier.fillMaxWidth().testTag(tag).clickable(onClick = onClick)) {
        Row(Modifier.heightIn(min = 46.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f, fill = false), fontSize = 13.sp, lineHeight = 17.sp,
                fontWeight = if (header) FontWeight.SemiBold else FontWeight.Medium,
                color = if (header) Color.White else MaterialTheme.colorScheme.onSurface)
            if (done) AnnualTick(tag)
            if (!header) Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AnnualOption(label: String, tag: String, selected: Boolean, modifier: Modifier,
                         done: Boolean = false, onClick: () -> Unit) {
    Surface(modifier.testTag(tag).selectable(selected, onClick = onClick),
        shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, annualGreen.copy(alpha = .45f)),
        color = if (selected) annualGreen else MaterialTheme.colorScheme.surface) {
        Row(Modifier.heightIn(min = 39.dp).padding(4.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
            Text(label, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
            if (done) AnnualTick(tag)
        }
    }
}

@Composable
private fun AnnualSaveButton(label: String, tag: String, fraction: Float, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth(fraction).heightIn(min = 38.dp).testTag(tag),
        shape = CircleShape, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = annualGreen, contentColor = Color.White)) {
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun PrayerAnnualSettingsScreen(context: Context, onBack: () -> Unit) {
    val store = remember(context) { AnnualPrayerStore(context) }
    AnnualEntrySettings("NAMAZLARIM", "NAMAZ", "prayer", listOf("FARZ", "SÜNNET", "VACİP VE NAFİLE"),
        { prayerAnnualYears(context) }, store::addYear, store::addPrayer, store::yearDone, onBack)
}

@Composable
internal fun TesbihatAnnualSettingsScreen(context: Context, onBack: () -> Unit) {
    val store = remember(context) { AnnualPrayerStore(context, tesbihat = true) }
    var previous by remember { mutableStateOf(false) }
    if (previous) {
        BackHandler { previous = false }
        FeatureSectionScreen(context, TESBIHAT_SECTION, onBack = { previous = false })
        return
    }
    val times = remember(store) { store.groups(null).map { it.title } }
    AnnualEntrySettings(upperTr(TESBIHAT_SECTION), "TESBİHAT", "tesbihat", times,
        store::years, store::addYear, store::addPrayer, store::yearDone, onBack,
        onPrevious = { previous = true })
}

@Composable
internal fun AnnualWorshipSettings(context: Context, section: String, onBack: () -> Unit, onSort: (() -> Unit)?) {
    val store = remember(context, section) { AnnualWorshipStore(context, section) }
    AnnualEntrySettings(upperTr(section), if (store.fasting) "ORUÇ" else "ZİKİR",
        if (store.fasting) "fast" else "dhikr", store.categories, store::years, store::addYear,
        store::addEntry, store::yearDone, onBack, onSort)
}

@Composable
private fun AnnualEntrySettings(
    title: String, noun: String, tag: String, categories: List<String>,
    loadYears: () -> List<Int>, addYear: (Int) -> Boolean,
    addEntry: (String, Int, Set<Int>?) -> Boolean, yearDone: (Int) -> Boolean,
    onBack: () -> Unit, onSort: (() -> Unit)? = null, onPrevious: (() -> Unit)? = null
) {
    BackHandler { onBack() }
    val requiresFutureYear = tag == "prayer" || tag == "tesbihat"
    val focus = LocalFocusManager.current
    var yearInput by remember { mutableStateOf("") }
    var entryInput by remember { mutableStateOf("") }
    var years by remember { mutableStateOf(loadYears()) }
    var group by remember { mutableIntStateOf(if (tag == "tesbihat") 0 else categories.lastIndex) }
    var limited by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var yearMessage by remember { mutableStateOf("") }
    var entryMessage by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", Modifier.testTag("$tag-settings-back").clickable(onClick = onBack).padding(end = 14.dp),
                fontSize = 28.sp, color = accent)
            Text("$title AYARLARI", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("SENE EKLE", Modifier.align(Alignment.Start), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = accent)
            OutlinedTextField(yearInput, { yearInput = it.filter(Char::isDigit).take(4); yearMessage = "" },
                label = { Text("YENİ SENE", fontSize = 12.sp) }, singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth().testTag("$tag-add-year-input"))
            AnnualSaveButton("SENEYİ EKLE", "$tag-add-year", .68f, yearInput.isNotEmpty() && (!requiresFutureYear || yearInput.length == 4)) {
                focus.clearFocus()
                val y = yearInput.toIntOrNull() ?: 0
                if (addYear(y)) {
                    years = loadYears()
                    yearInput = ""
                    yearMessage = "$y eklendi."
                } else yearMessage = if (requiresFutureYear) "2030’dan büyük, listede olmayan bir sene girin."
                    else "Listede olmayan geçerli bir sene girin."
            }
            if (yearMessage.isNotEmpty()) Text(yearMessage, fontSize = 12.sp)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text("$noun EKLE", Modifier.align(Alignment.Start), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = accent)
            OutlinedTextField(entryInput, { entryInput = it; entryMessage = "" },
                label = { Text("$noun ADI", fontSize = 12.sp) }, singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth().testTag("$tag-add-name-input"))
            categories.indices.chunked(if (categories.size == 4) 2 else 3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { i ->
                        val width = if (categories[i].length > 10) 1.8f else 1f
                        AnnualOption(categories[i], "$tag-add-group-$i", group == i, Modifier.weight(width)) {
                            focus.clearFocus()
                            group = i
                            entryMessage = ""
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("BÜTÜN SENELER", "SEÇİLİ SENELER").forEachIndexed { i, label ->
                    AnnualOption(label, "$tag-scope-$i", limited == (i == 1), Modifier.weight(1f)) {
                        focus.clearFocus()
                        limited = i == 1
                        entryMessage = ""
                    }
                }
            }
            Text(if (limited) "Seçilen sene sayısı • ${selected.size}" else "Sonradan eklenen seneler de dahildir.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnnualSaveButton(if (limited) "SEÇİLİ SENELERE EKLE" else "BÜTÜN SENELERE EKLE",
                "$tag-add-name", .78f, entryInput.isNotBlank() && (!limited || selected.isNotEmpty())) {
                focus.clearFocus()
                val name = entryInput.trim()
                if (addEntry(name, group, if (limited) selected else null)) {
                    revision++
                    entryMessage = "$name kaydedildi."
                    entryInput = ""
                    selected = emptySet()
                } else entryMessage = "Bu ad zaten kayıtlı. Grubu ve seneleri kontrol edin."
            }
            if (entryMessage.isNotBlank()) Text(entryMessage, fontSize = 12.sp)
            if (limited) {
                years.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { y ->
                            val complete = remember(y, revision) { yearDone(y) }
                            AnnualOption(y.toString(), "$tag-select-year-$y", y in selected, Modifier.weight(1f), complete) {
                                selected = if (y in selected) selected - y else selected + y
                                entryMessage = ""
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (onPrevious != null) {
                TextButton(onClick = onPrevious, modifier = Modifier.testTag("tesbihat-previous")) {
                    Text("ÖNCEKİ SAYAÇLAR", fontSize = 12.sp)
                }
            }
            if (onSort != null) {
                TextButton(onClick = onSort) { Text("SIRALAMA DÜZENLEME", fontSize = 12.sp) }
            }
        }
    }
}
