package com.ibadet.app

import android.Manifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Date
import java.util.Locale

private val featureMuted = Color(0xFF71847E)
internal const val DELETED_NOTE_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L

internal fun encodeDeletedNote(timestamp: Long, entry: String): String = "$timestamp\n$entry"

internal fun deletedNoteEntry(record: String): String = record.substringAfter('\n', "")

internal fun pruneDeletedNoteRecords(records: Set<String>, now: Long): Set<String> =
    records.filterTo(mutableSetOf()) { record ->
        val timestamp = record.substringBefore('\n').toLongOrNull()
        timestamp != null &&
            timestamp >= now - DELETED_NOTE_RETENTION_MS &&
            timestamp <= now &&
            deletedNoteEntry(record).isNotBlank()
    }

internal fun historyUndoRestoredState(currentPresent: Boolean, action: String): Boolean? =
    when (action) {
        "Tamamlandı" -> if (currentPresent) false else null
        "İşaret kaldırıldı" -> if (!currentPresent) true else null
        else -> null
    }

@Composable
fun FeatureSectionScreen(
    context: Context,
    title: String,
    initialItem: String? = null,
    onBack: () -> Unit,
    onDataChanged: () -> Unit = {}
) {
    val prefs = remember(title) {
        context.getSharedPreferences("ibadet_feature_" + title, Context.MODE_PRIVATE)
    }
    var input by remember { mutableStateOf("") }
    var historyDateInput by remember { mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())) }
    var eventDateInput by remember { mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date())) }
    var savedItems by remember {
        mutableStateOf(prefs.getStringSet("items", emptySet())?.toSet() ?: emptySet())
    }
    var selectedDays by remember {
        mutableStateOf(prefs.getStringSet("days", emptySet())?.toSet() ?: emptySet())
    }
    var ramadanYear by remember {
        mutableIntStateOf(prefs.getInt("ramadan_year", HijrahDate.now().get(ChronoField.YEAR_OF_ERA)))
    }
    var ramadanArchives by remember {
        mutableStateOf(prefs.getStringSet("ramadan_archives", emptySet())?.toSet() ?: emptySet())
    }
    var counters by remember {
        mutableStateOf(
            listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
                .associateWith { prefs.getInt("counter_" + it, 0) }
        )
    }
    val defaultDhikrNames = listOf("Allah", "Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
    var dhikrNames by remember {
        mutableStateOf(
            prefs.getString("dhikr_names", null)?.split("\n")?.filter { it.isNotBlank() }
                ?.plus("Allah")?.distinct() ?: defaultDhikrNames
        )
    }
    var newDhikrName by remember { mutableStateOf("") }
    var confirmDhikrReset by remember { mutableStateOf<String?>(null) }
    var confirmPrayerReset by remember { mutableStateOf<String?>(null) }
    var dhikrCounts by remember {
        mutableStateOf(dhikrNames.associateWith { prefs.getInt("dhikr_" + it, ALLAH_DHIKR_BASELINE) })
    }
    LaunchedEffect(title) {
        if (title == "Zikirlerim" && prefs.getInt("dhikr_baseline_version", 0) < 2) {
            val editor = prefs.edit()
            dhikrNames.forEach { editor.putInt("dhikr_" + it, ALLAH_DHIKR_BASELINE) }
            editor.putInt("dhikr_baseline_version", 2).apply()
            dhikrCounts = dhikrNames.associateWith { ALLAH_DHIKR_BASELINE }
        }
    }
    LaunchedEffect(dhikrCounts) {
        if (title == "Zikirlerim") { delay(75); withContext(Dispatchers.IO) { AllahDhikrWidgetProvider.refreshAll(context) } }
    }
    LaunchedEffect(counters, savedItems, selectedDays) {
        delay(75)
        withContext(Dispatchers.IO) { AllahDhikrWidgetProvider.refreshAll(context) }
    }
    var voiceStatus by remember { mutableStateOf("Sesli sayım için cihazda Türkçe çevrimdışı konuşma hizmeti gerekir.") }
    var voiceListening by remember { mutableStateOf(false) }
    var voiceItem by remember { mutableStateOf<String?>(null) }
    var hasMicPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var voiceRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        voiceStatus = if (granted) "Mikrofon izni verildi. Sesli sayımı başlatabilirsin." else "Mikrofon izni verilmedi; elle sayım kullanılabilir."
    }
    DisposableEffect(Unit) {
        onDispose {
            voiceRecognizer?.cancel()
            voiceRecognizer?.destroy()
            voiceRecognizer = null
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(title, initialItem, dhikrNames) {
        if (title == "Zikirlerim" && !initialItem.isNullOrBlank()) {
            val itemIndex = dhikrNames.indexOf(initialItem)
            if (itemIndex >= 0) listState.animateScrollToItem(2 + itemIndex)
        }
    }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var editingEvent by remember { mutableStateOf<String?>(null) }
    var noteSearch by remember { mutableStateOf("") }
    var deletedNotes by remember {
        val now = System.currentTimeMillis()
        val records = prefs.getStringSet("deleted_notes", emptySet())?.toMutableSet() ?: mutableSetOf()
        val legacyEntry = prefs.getString("deleted_note", null)
        if (!legacyEntry.isNullOrBlank()) {
            records.add(encodeDeletedNote(prefs.getLong("deleted_note_at", now), legacyEntry))
        }
        val valid = pruneDeletedNoteRecords(records, now)
        prefs.edit()
            .putStringSet("deleted_notes", valid)
            .remove("deleted_note")
            .remove("deleted_note_at")
            .apply()
        mutableStateOf(valid)
    }
    val historyPrefs = remember(context) {
        context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE)
    }
    var historyEntries by remember(title) {
        mutableStateOf(historyPrefs.getStringSet("entries", emptySet())?.toList()?.sortedByDescending {
            it.substringBefore("|").toLongOrNull() ?: 0L
        } ?: emptyList())
    }

    fun undoHistory(entry: String) {
        val detail = entry.substringAfter("|", "")
        val parts = detail.split(" • ")
        val number = parts.getOrNull(parts.lastIndex - 1)?.toIntOrNull()
        val action = parts.lastOrNull()
        val section = if (parts.size >= 3) parts.dropLast(2).joinToString(" • ") else ""
        if (parts.size < 3 || number == null || action == null || section.isBlank()) {
            Toast.makeText(context, "Bu geçmiş kaydı güvenli biçimde geri alınamıyor.", Toast.LENGTH_LONG).show()
            return
        }
        val trackingPrefs = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
        val completed = trackingPrefs.getStringSet("completed", emptySet())?.toMutableSet() ?: mutableSetOf()
        val beforeCount = completed.count { it.startsWith("$section:") }
        val key = "$section:$number"
        val restoredState = historyUndoRestoredState(key in completed, action)
        if (restoredState == null) {
            Toast.makeText(context, "Bu kayıt sonradan değiştirildi. Başka bir işlemin üzerine yazmamak için geri alma uygulanmadı.", Toast.LENGTH_LONG).show()
            return
        }
        if (restoredState) completed.add(key) else completed.remove(key)
        trackingPrefs.edit().putStringSet("completed", completed.toSet()).apply()
        val afterCount = completed.count { it.startsWith("$section:") }
        CounterHistoryStore.recordChange(
            context, section, "Genel", beforeCount, afterCount, source = "UNDO",
            movement = if (restoredState) 1 else -1
        )
        onDataChanged()
        val next = historyEntries.filterNot { it == entry }
        historyEntries = next
        historyPrefs.edit().putStringSet("entries", next.toSet()).apply()
        AllahDhikrWidgetProvider.refreshAll(context)
    }
    val todayLabel = remember(title) {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale("tr", "TR")).format(Date())
    }
    val historyCounterEntries = run {
        val parsed = runCatching { SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply { isLenient = false }.parse(historyDateInput)?.time }.getOrNull()
        if (parsed == null) emptyList() else {
            val calendar = java.util.Calendar.getInstance().apply { timeInMillis = parsed; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
            val from = calendar.timeInMillis
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            CounterHistoryStore.history(context, from = from, until = calendar.timeInMillis)
        }
    }
    val historyEntriesForDay = run {
        val parsed = runCatching { SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply { isLenient = false }.parse(historyDateInput)?.time }.getOrNull()
        if (parsed == null) emptyList() else {
            val calendar = java.util.Calendar.getInstance().apply { timeInMillis = parsed; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }
            val from = calendar.timeInMillis
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            historyEntries.filter { entry ->
                val timestamp = entry.substringBefore("|").toLongOrNull() ?: 0L
                timestamp >= from && timestamp < calendar.timeInMillis
            }
        }
    }
    val hijriLabel = remember(title) {
        runCatching {
            HijrahDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr", "TR")))
        }.getOrDefault("Hicrî tarih alınamadı")
    }

    fun saveItems(next: Set<String>) {
        savedItems = next
        prefs.edit().putStringSet("items", next).apply()
    }
    fun saveDeletedNotes(next: Set<String>) {
        deletedNotes = pruneDeletedNoteRecords(next, System.currentTimeMillis())
        prefs.edit().putStringSet("deleted_notes", deletedNotes).apply()
    }
    fun saveDays(next: Set<String>) {
        var runningCount = selectedDays.size
        (next - selectedDays).forEach {
            CounterHistoryStore.recordChange(context, title, "Genel", runningCount, runningCount + 1, source = "APP", movement = 1)
            runningCount++
        }
        (selectedDays - next).forEach {
            CounterHistoryStore.recordChange(context, title, "Genel", runningCount, runningCount - 1, source = "APP", movement = -1)
            runningCount--
        }
        selectedDays = next
        prefs.edit().putStringSet("days", next).apply()
        AllahDhikrWidgetProvider.refreshAll(context)
    }

    fun stopVoice() {
        voiceRecognizer?.cancel(); voiceRecognizer?.destroy(); voiceRecognizer=null; voiceListening=false; voiceItem=null
        voiceStatus="Sesli sayım durduruldu."
    }
    fun startVoice(target: String? = null) {
        if (voiceListening) return
        voiceItem=target
        if (!hasMicPermission) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                                            voiceStatus = "Bu cihazda çevrimdışı konuşma hizmeti bulunamadı. Türkçe çevrimdışı dil paketini yükle veya elle say."
                                        } else {
                                            runCatching {
                                                voiceRecognizer?.destroy()
                                                val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                                                voiceRecognizer = recognizer
                                                recognizer.setRecognitionListener(object : RecognitionListener {
                                                    override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Dinliyorum… Bir zikir söyle." }
                                                    override fun onBeginningOfSpeech() {}
                                                    override fun onRmsChanged(rmsdB: Float) {}
                                                    override fun onBufferReceived(buffer: ByteArray?) {}
                                                    override fun onEndOfSpeech() {}
                                                    override fun onError(error: Int) {
                                                        voiceListening = false
                                                        voiceStatus = "Ses algılanamadı. Tekrar deneyebilir veya elle sayabilirsin."
                                                        recognizer.destroy()
                                                        voiceRecognizer = null
                                                    }
                                                    override fun onResults(results: Bundle?) {
                                                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                                                        val normalized = phrase.lowercase(Locale("tr", "TR"))
                                                        val candidates = (if (target != null) listOf(target) else dhikrNames.sortedByDescending { it.length })
                                                        val match = candidates.firstOrNull { candidate ->
                                                            val names = listOf(candidate, PersonalizationStore.counterLabel(context,title,candidate)).distinct()
                                                            names.any { label -> Regex("(?<![\\p{L}])"+Regex.escape(label.lowercase(Locale("tr","TR")))+"(?![\\p{L}])").containsMatchIn(normalized) }
                                                        }
                                                        if (match != null) {
                                                            val previous = dhikrCounts[match] ?: ALLAH_DHIKR_BASELINE
                                                            val next = (previous.toLong()+1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                                                            dhikrCounts = dhikrCounts + (match to next)
                                                            prefs.edit().putInt("dhikr_" + match, next).apply()
                                                            CounterHistoryStore.recordChange(context, title, match, previous, next, source = "VOICE")
                                                            voiceStatus = "Tanınan: $match • 1 artırıldı."
                                                        } else {
                                                            voiceStatus = if (phrase.isBlank()) "Zikir tanınamadı; tekrar dene." else "Tanınan söz: $phrase • Listendeki zikirlerle eşleşmedi."
                                                        }
                                                        voiceListening = false
                                                        recognizer.destroy()
                                                        voiceRecognizer = null
                                                    }
                                                    override fun onPartialResults(partialResults: Bundle?) {}
                                                    override fun onEvent(eventType: Int, params: Bundle?) {}
                                                })
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                                                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                                                }
                                                voiceListening = true
                                                recognizer.startListening(intent)
                                            }.onFailure {
                                                voiceListening = false
                                                voiceStatus = "Sesli sayım başlatılamadı: ${it.message}"
                                            }
                                        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("feature-section-list"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text(PersonalizationStore.label(context,title), color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }

        when (title) {
            "Zikirlerim" -> {
                item { DhikrYearGrid(context) }
                item {
                    Text("Zikir sayaçların ayrı ayrı saklanır. Her dokunuş bir artırır; eksi ile geri alabilirsin.", color = featureMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newDhikrName,
                        onValueChange = { newDhikrName = it.take(50) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Kendi zikrini ekle") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val name = newDhikrName.trim()
                            if (name.isNotEmpty() && dhikrNames.none { it.equals(name, ignoreCase = true) }) {
                                dhikrNames = dhikrNames + name
                                dhikrCounts = dhikrCounts + (name to ALLAH_DHIKR_BASELINE)
                                prefs.edit()
                                    .putString("dhikr_names", dhikrNames.joinToString("\n"))
                                    .putInt("dhikr_" + name, ALLAH_DHIKR_BASELINE)
                                    .apply()
                                newDhikrName = ""
                            }
                        },
                        enabled = newDhikrName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Zikir listeme ekle") }
                }
                items(dhikrNames, key = { it }) { dhikr ->
                    val count = dhikrCounts[dhikr] ?: ALLAH_DHIKR_BASELINE
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(upperTr(PersonalizationStore.counterLabel(context,title,dhikr)), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text(NumberFormat.getIntegerInstance(Locale("tr", "TR")).format(count) + " tekrar", color = featureMuted, fontSize = 12.sp, modifier = Modifier.testTag("zikir-count-$dhikr"))
                            WorshipSummary(context,title,dhikr,count,currentWorshipCount(title,dhikr))
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                OutlinedButton(onClick = {
                                    val next = (count - 1).coerceAtLeast(0)
                                    dhikrCounts = dhikrCounts + (dhikr to next)
                                    prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                                    CounterHistoryStore.recordChange(context, title, dhikr, count, next)
                                }) { Text("−") }
                                Button(onClick = {
                                    val next = (count.toLong()+1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                                    dhikrCounts = dhikrCounts + (dhikr to next)
                                    prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                                    CounterHistoryStore.recordChange(context, title, dhikr, count, next)
                                }) { Text("+") }
                                TextButton(onClick = { confirmDhikrReset = dhikr }) { Text("Sıfırla",fontSize=10.sp) }
                            }
                        }
                    }
                }
            }
            "Notlarım" -> {
                item {
                    Text("Notlarını bu telefonda saklayabilirsin. Kayıtlı notlarında kelime arayabilirsin.", color = featureMuted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = noteSearch,
                        onValueChange = { noteSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notlarda ara") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Yeni not") },
                        minLines = 3
                    )
                    Button(
                        onClick = {
                            val value = input.trim()
                            if (value.isNotEmpty()) {
                                val oldId = editingNoteId
                                val withoutOld = if (oldId == null) savedItems else savedItems.filterNot { it.substringBefore("|") == oldId }.toSet()
                                saveItems(withoutOld + (System.currentTimeMillis().toString() + "|" + value))
                                input = ""
                                editingNoteId = null
                            }
                        },
                        enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth()
                    ) { Text(if (editingNoteId == null) "Notu kaydet" else "Değişiklikleri kaydet") }
                    if (editingNoteId != null) {
                        TextButton(onClick = { input = ""; editingNoteId = null }) { Text("Düzenlemeyi iptal et") }
                    }
                    if (deletedNotes.isNotEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Text(
                                "Silinen notlar 7 gün boyunca burada korunur.",
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                val visibleNotes = savedItems.toList()
                    .filter { it.substringAfter("|", it).contains(noteSearch.trim(), ignoreCase = true) }
                    .sortedByDescending { it.substringBefore("|").toLongOrNull() ?: 0L }
                if (visibleNotes.isEmpty()) {
                    item {
                        Text(
                            if (savedItems.isEmpty()) "Henüz not eklemedin." else "Aramana uygun not bulunamadı.",
                            color = featureMuted,
                            fontSize = 12.sp
                        )
                    }
                }
                items(visibleNotes, key = { it }) { entry ->
                    val note = entry.substringAfter("|", entry)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(note, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            TextButton(onClick = {
                                input = note
                                editingNoteId = entry.substringBefore("|")
                            }) { Text("Düzenle") }
                            TextButton(onClick = {
                                val now = System.currentTimeMillis()
                                saveDeletedNotes(deletedNotes + encodeDeletedNote(now, entry))
                                saveItems(savedItems - entry)
                                if (editingNoteId == entry.substringBefore("|")) {
                                    editingNoteId = null
                                    input = ""
                                }
                            }) { Text("Sil") }
                        }
                    }
                }
                val deletedNoteRecords = deletedNotes.sortedByDescending {
                    it.substringBefore('\n').toLongOrNull() ?: 0L
                }
                items(deletedNoteRecords, key = { "deleted-$it" }) { record ->
                    val deletedEntry = deletedNoteEntry(record)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(deletedEntry.substringAfter("|", deletedEntry), color = MaterialTheme.colorScheme.onSurface)
                                Text("Silinen not • 7 gün içinde geri alınabilir", color = featureMuted, fontSize = 10.sp)
                            }
                            TextButton(onClick = {
                                if (deletedEntry.isNotBlank()) saveItems(savedItems + deletedEntry)
                                saveDeletedNotes(deletedNotes - record)
                            }) { Text("Geri al") }
                        }
                    }
                }
            }
            "Geçmişlerim" -> {
                item {
                    Text("İstediğin günü seçerek sayaç hareketlerini görüntüleyebilirsin.", color = featureMuted, fontSize = 12.sp)
                    OutlinedTextField(value = historyDateInput, onValueChange = { historyDateInput = it.take(10) },
                        label = { Text("Tarih (GG.AA.YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Seçilen gün: " + historyCounterEntries.size + " kayıt", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                items(historyCounterEntries.groupBy { it.section to it.item }.toList(), key = { it.first.first + "-" + it.first.second }) { grouped ->
                    val movements = grouped.second.filter { it.source != "RESET" }
                    val plus = movements.sumOf { it.delta.coerceAtLeast(0) }
                    val minus = movements.sumOf { (-it.delta).coerceAtLeast(0) }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(grouped.first.first + " • " + grouped.first.second, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            Text("Günlük net değişim: ${plus-minus}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                items(historyCounterEntries.filterNot { it.source == "SESSION_START" || it.source == "SESSION_FINISH" }, key = { "counter-" + it.timestamp + "-" + it.section + "-" + it.item + "-" + it.source + "-" + it.sessionId }) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(entry.section + " • " + entry.item, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            Text(entry.before.toString() + " → " + entry.after + "  (" + (if (entry.delta >= 0) "+" else "") + entry.delta + ")", color = MaterialTheme.colorScheme.primary)
                            val sourceLabel = when (entry.source) {
                                "APP" -> "Uygulama"
                                "WIDGET" -> "Widget"
                                "VOICE" -> "Sesli sayım"
                                "RESET" -> "Sıfırlama"
                                "UNDO" -> "Geri alma"
                                "SESSION_START" -> "Oturum başladı"
                                "SESSION_FINISH" -> "Oturum bitirildi"
                                else -> entry.source
                            }
                            Text(SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale("tr", "TR")).format(Date(entry.timestamp)) + " • " + sourceLabel, color = featureMuted, fontSize = 11.sp)
                        }
                    }
                }
                if (historyEntriesForDay.isEmpty()) item { Text("Seçilen günde eski takip kaydı yok.", color = featureMuted) }
                items(historyEntriesForDay, key = { it }) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(entry.substringAfter("|"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Text(
                                runCatching {
                                    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR"))
                                        .format(Date(entry.substringBefore("|").toLong()))
                                }.getOrDefault(""),
                                color = featureMuted, fontSize = 11.sp
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { undoHistory(entry) }) { Text("İşlemi geri al") }
                            }
                        }
                    }
                }
            }
            "Ramazanlarım" -> {
                val doneCount = selectedDays.size
                item {
                    Text("Hicrî $ramadanYear • Ramazan günlerini işaretle. Kayıtların bu telefonda korunur.", color = featureMuted, fontSize = 12.sp)
                    WorshipSummary(context,title,"Genel",doneCount,currentWorshipCount(title,"Genel"))
                    Text("$doneCount / 30 gün", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = doneCount / 30f, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            if (selectedDays.isNotEmpty()) {
                                ramadanArchives = ramadanArchives + "$ramadanYear|${selectedDays.size}|${selectedDays.sorted().joinToString(",")}"
                                prefs.edit().putStringSet("ramadan_archives", ramadanArchives).apply()
                            }
                            val beforeDays = selectedDays.size
                            selectedDays = emptySet()
                            ramadanYear += 1
                            prefs.edit().putStringSet("days", emptySet()).putInt("ramadan_year", ramadanYear).apply()
                            CounterHistoryStore.recordChange(context, title, "Genel", beforeDays, 0, source = "RESET")
                            AllahDhikrWidgetProvider.refreshAll(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Yeni Ramazan başlat ve mevcut dönemi arşivle") }
                }
                if (ramadanArchives.isNotEmpty()) {
                    item { Text("ÖNCEKİ RAMAZANLAR", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    items(ramadanArchives.toList().sortedDescending(), key = { it }) { archive ->
                        val parts = archive.split("|")
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Text("Hicrî ${parts.getOrNull(0)} • ${parts.getOrNull(1)} / 30 gün tamamlandı", modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                items((1..30).toList()) { day ->
                    val key = day.toString()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                saveDays(if (key in selectedDays) selectedDays - key else selectedDays + key)
                            }.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$day. gün", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            Checkbox(checked = key in selectedDays, onCheckedChange = {
                                saveDays(if (it) selectedDays + key else selectedDays - key)
                            })
                        }
                    }
                }
            }
            "Farz Namazlarımın Tesbihatları" -> {
                item { Text("Her vakit için sayaç ayrı tutulur.", color = featureMuted, fontSize = 12.sp) }
                items(listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")) { prayer ->
                    val count = counters[prayer] ?: 0
                    var expanded by remember(prayer) { mutableStateOf(false) }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth().clickable { expanded=!expanded }.padding(8.dp),verticalAlignment=Alignment.CenterVertically) { Text(upperTr(PersonalizationStore.counterLabel(context,title,prayer)),Modifier.weight(1f),fontWeight=FontWeight.SemiBold); Text(if(expanded) "−" else "›") }
                            if(expanded) {
                            TesbihatPages(context,prayer,count) { next ->
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer,next).apply()
                                CounterHistoryStore.recordChange(context,title,prayer,count,next)
                            }
                        }
                        }
                    }
                }
            }
            "Peygamberlerimiz" -> {
                item { Text("Peygamberlerimiz ekranı ayrı sayfada açılır.", color = featureMuted, fontSize = 12.sp) }
            }
            "Takvimim" -> {
                val today = todayLabel
                val hijriYear = HijrahDate.now().get(ChronoField.YEAR_OF_ERA)
                val upcomingIslamicDates = buildList {
                    for (year in hijriYear..(hijriYear + 1)) {
                        val fixedDates = listOf(
                            Triple("Hicrî yılbaşı", 1, 1),
                            Triple("Aşure Günü", 1, 10),
                            Triple("Mevlid Kandili", 3, 12),
                            Triple("Miraç Kandili", 7, 27),
                            Triple("Berat Kandili", 8, 15),
                            Triple("Ramazan başlangıcı", 9, 1),
                            Triple("Kadir Gecesi (27. gece)", 9, 27),
                            Triple("Ramazan Bayramı", 10, 1),
                            Triple("Arefe", 12, 9),
                            Triple("Kurban Bayramı", 12, 10)
                        )
                        fixedDates.forEach { (name, month, day) ->
                            runCatching {
                                val date = LocalDate.ofEpochDay(HijrahDate.of(year, month, day).toEpochDay())
                                if (!date.isBefore(LocalDate.now())) add(name to date)
                            }
                        }
                        runCatching {
                            val firstRajab = LocalDate.ofEpochDay(HijrahDate.of(year, 7, 1).toEpochDay())
                            val daysToFriday = (5 - firstRajab.dayOfWeek.value + 7) % 7
                            val regaip = firstRajab.plusDays(daysToFriday.toLong())
                            if (!regaip.isBefore(LocalDate.now())) add("Regaip Kandili" to regaip)
                        }
                    }
                }.sortedBy { it.second }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("BUGÜN", color = featureMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(today, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Hicrî tarih: $hijriLabel", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Hicrî tarih cihazın takvim hesabına göre gösterilir.", color = featureMuted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("YAKLAŞAN DİNÎ GÜNLER", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Hicrî takvim hesabına dayalı tahminî tarihlerdir; yerel takvim ve hilal gözlemine göre bir gün değişebilir.", color = featureMuted, fontSize = 10.sp)
                    upcomingIslamicDates.take(8).forEach { (name, date) ->
                        val daysLeft = date.toEpochDay() - LocalDate.now().toEpochDay()
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("tr", "TR"))), color = featureMuted, fontSize = 11.sp)
                                }
                                Text(if (daysLeft == 0L) "Bugün" else "$daysLeft gün", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("KİŞİSEL ETKİNLİK EKLE", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Etkinlik adı") }, singleLine = true)
                    OutlinedTextField(value = eventDateInput, onValueChange = { eventDateInput = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") }, singleLine = true)
                    Button(
                        onClick = {
                            val titleValue = input.trim()
                            val dateValue = eventDateInput.trim()
                            val validDate = runCatching {
                                SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply { isLenient = false }.parse(dateValue)
                            }.getOrNull()
                            if (titleValue.isNotEmpty() && validDate != null) {
                                val oldEvent = editingEvent
                                val nextEvents = if (oldEvent == null) savedItems else savedItems - oldEvent
                                saveItems(nextEvents + "$dateValue|$titleValue")
                                input = ""
                                editingEvent = null
                            }
                        },
                        enabled = input.isNotBlank() && eventDateInput.matches(Regex("\\d{2}\\.\\d{2}\\.\\d{4}")),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (editingEvent == null) "Etkinliği kaydet" else "Değişiklikleri kaydet") }
                    if (editingEvent != null) {
                        TextButton(onClick = { editingEvent = null; input = "" }) { Text("Düzenlemeyi iptal et") }
                    }
                }
                items(savedItems.toList().sorted(), key = { it }) { event ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(event.substringAfter("|"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text(event.substringBefore("|"), color = featureMuted, fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                input = event.substringAfter("|")
                                eventDateInput = event.substringBefore("|")
                                editingEvent = event
                            }) { Text("Düzenle") }
                            TextButton(onClick = {
                                saveItems(savedItems - event)
                                if (editingEvent == event) { editingEvent = null; input = "" }
                            }) { Text("Sil") }
                        }
                    }
                }
            }
            "Kur’an-ı Kerim" -> {
                item {
                    Text("Kur’an bölümü için sure ve ayet metinleri güvenilir, doğrulanabilir bir mushaf kaynağıyla eklenmelidir. Yanlış veya eksik ayet göstermemek için doğrulanmamış metin sunulmuyor.", color = featureMuted, fontSize = 13.sp)
                }
            }
            else -> {
                item { Text("Bu bölümün kapsamı ve içerikleri henüz tamamlanmadı.", color = featureMuted, fontSize = 13.sp) }
            }
        }
        item {
            confirmDhikrReset?.let { dhikr ->
                AlertDialog(
                    onDismissRequest = { confirmDhikrReset = null },
                    title = { Text("Zikir sayacını sıfırla?") },
                    text = { Text("$dhikr sayacı başlangıç değeri olan 4.335.660'a döndürülecek.") },
                    confirmButton = {
                        TextButton(onClick = {
                            val before = dhikrCounts[dhikr] ?: ALLAH_DHIKR_BASELINE
                            dhikrCounts = dhikrCounts + (dhikr to ALLAH_DHIKR_BASELINE)
                            prefs.edit().putInt("dhikr_" + dhikr, ALLAH_DHIKR_BASELINE).apply()
                            CounterHistoryStore.recordChange(context, title, dhikr, before, ALLAH_DHIKR_BASELINE, source = "RESET")
                            confirmDhikrReset = null
                        }) { Text("Sıfırla") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDhikrReset = null }) { Text("Vazgeç") }
                    }
                )
            }
            confirmPrayerReset?.let { prayer ->
                AlertDialog(
                    onDismissRequest = { confirmPrayerReset = null },
                    title = { Text("Tesbihat sayacını sıfırla?") },
                    text = { Text("$prayer sayacı sıfır değerine döndürülecek. Bu işlem geri alınamaz.") },
                    confirmButton = {
                        TextButton(onClick = {
                            val before = counters[prayer] ?: 0
                            counters = counters + (prayer to 0)
                            prefs.edit().putInt("counter_" + prayer, 0).apply()
                            CounterHistoryStore.recordChange(context, title, prayer, before, 0, source = "RESET")
                            confirmPrayerReset = null
                        }) { Text("Sıfırla") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmPrayerReset = null }) { Text("Vazgeç") }
                    }
                )
            }
        }
    }
}

internal fun dhikrYearNumbers(page: Int): IntRange = (page.coerceIn(0,12)*30+1)..(page.coerceIn(0,12)*30+30)

@Composable
private fun DhikrYearGrid(context: Context) {
    val prefs=remember { context.getSharedPreferences("ibadet_dhikr_years",Context.MODE_PRIVATE) }
    var years by remember { mutableStateOf(((1995..2030).toList()+prefs.getStringSet("extra",emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }).distinct().sorted()) }
    var year by remember { mutableIntStateOf(prefs.getInt("year",1995)) }
    var page by remember(year) { mutableIntStateOf(prefs.getInt("page:"+year,0).coerceIn(0,12)) }
    var selected by remember(year) { mutableStateOf(prefs.getStringSet("cells:"+year,emptySet()).orEmpty().toSet()) }
    var extra by remember { mutableStateOf("") }
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("YILLARA GÖRE ZİKİRLERİM",fontWeight=FontWeight.SemiBold)
        ScrollableTabRow(selectedTabIndex=years.indexOf(year).coerceAtLeast(0),edgePadding=0.dp) {
            years.forEach { y -> Tab(selected=year==y,onClick={year=y;prefs.edit().putInt("year",y).apply()},text={Text(y.toString())}) }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            OutlinedTextField(extra,{extra=it.filter(Char::isDigit).take(4)},label={Text("YIL EKLE")},singleLine=true,modifier=Modifier.weight(1f))
            TextButton(onClick={extra.toIntOrNull()?.takeIf{it in 1..9999}?.let { y -> years=(years+y).distinct().sorted();prefs.edit().putStringSet("extra",years.filter{it !in 1995..2030}.map{it.toString()}.toSet()).putInt("year",y).apply();year=y;extra="" }}) { Text("EKLE") }
        }
        dhikrYearNumbers(page).toList().chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                row.forEach { n -> val done=n.toString() in selected; Surface(color=if(done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,shape=RoundedCornerShape(8.dp),modifier=Modifier.weight(1f).height(38.dp).testTag("dhikr-year-cell-"+n).clickable { selected=if(done) selected-n.toString() else selected+n.toString();prefs.edit().putStringSet("cells:"+year,selected).apply() }) { Box(contentAlignment=Alignment.Center) { Text(n.toString(),fontSize=13.sp) } } }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton(enabled=page>0,onClick={page--;prefs.edit().putInt("page:"+year,page).apply()}) { Text("ÖNCEKİ") }
            Text("${page+1}/13")
            TextButton(enabled=page<12,onClick={page++;prefs.edit().putInt("page:"+year,page).apply()}) { Text("SONRAKİ") }
        }
    }
}

internal fun tesbihatPageNumbers(page:Int):IntRange {
    val start=page.coerceIn(0,12)*30+1
    return start..minOf(start+29,370)
}
@Composable
internal fun TesbihatPages(context:Context,prayer:String,count:Int,onCountChange:(Int)->Unit) {
    val prefs=remember { context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları",Context.MODE_PRIVATE) }
    var page by remember(prayer) { mutableIntStateOf(prefs.getInt("tesbihat_page_"+prayer,0).coerceIn(0,12)) }
    var marks by remember(prayer) { mutableStateOf(prefs.getStringSet("tesbihat_marks_"+prayer,null)?.mapNotNull { it.toIntOrNull() }?.toSet() ?: (1..count.coerceIn(0,370)).toSet()) }
    var jump by remember(prayer) { mutableStateOf("") }
    val numbers=tesbihatPageNumbers(page)
    fun go(next:Int) { page=next.coerceIn(0,12);prefs.edit().putInt("tesbihat_page_"+prayer,page).apply() }
    WorshipSummary(context,"Farz Namazlarımın Tesbihatları",prayer,numbers.count { it in marks },currentWorshipCount("Farz Namazlarımın Tesbihatları",prayer),pageTarget=numbers.count())
    numbers.toList().chunked(5).forEach { row ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            row.forEach { n ->
                Surface(modifier=Modifier.weight(1f).height(36.dp).testTag("tesbihat-number-"+n).clickable {
                    val adding=n !in marks
                    marks=if(adding) marks+n else marks-n
                    prefs.edit().putStringSet("tesbihat_marks_"+prayer,marks.map { it.toString() }.toSet()).apply()
                    onCountChange((count+if(adding) 1 else -1).coerceAtLeast(0))
                },shape=RoundedCornerShape(6.dp),color=if(n in marks) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant) {
                    Box(contentAlignment=Alignment.Center) { Text(n.toString(),fontSize=13.sp,color=if(n in marks) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            repeat(5-row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        TextButton(onClick={go(page-1)},enabled=page>0) { Text("ÖNCEKİ",fontSize=10.sp) }
        Text("SAYFA "+(page+1)+" • "+numbers.first+"–"+numbers.last,Modifier.weight(1f),fontSize=10.sp)
        TextButton(onClick={go(page+1)},enabled=page<12) { Text("SONRAKİ",fontSize=10.sp) }
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        OutlinedTextField(jump,{jump=it.filter(Char::isDigit).take(2)},label={Text("SAYFA NUMARASI")},singleLine=true,modifier=Modifier.weight(1f))
        TextButton(onClick={jump.toIntOrNull()?.takeIf { it in 1..13 }?.let { go(it-1);jump="" }}) { Text("GİT") }
    }
}

internal val annualMonthNames=listOf("OCAK","ŞUBAT","MART","NİSAN","MAYIS","HAZİRAN","TEMMUZ","AĞUSTOS","EYLÜL","EKİM","KASIM","ARALIK")
internal fun annualMonthKey(year:Int,month:Int)="month:"+year+":"+month
internal fun annualDayCount(fasting:Boolean):Int=30
internal fun normalizeAnnualMarks(marks:Set<String>,dayCount:Int):Set<String> = marks.filterTo(mutableSetOf()) { it.toIntOrNull()?.let { day -> day in 1..dayCount } == true }
internal fun dhikrDayKey(dhikr:String?,year:Int,month:Int,day:Int)="dhikr-day:"+dhikr.orEmpty()+":"+year+":"+month+":"+day
internal fun normalizeDhikrDayMarks(marks:Set<String>):Set<Int> = marks.mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 1..100 } }.toSet()
internal fun nextDhikrMark(marks:Set<Int>):Set<Int> {
    if(marks.size>=100) return marks
    val next=(1..100).firstOrNull { it !in marks } ?: return marks
    return marks+next
}
internal fun previousDhikrMark(marks:Set<Int>):Set<Int> {
    val last=marks.maxOrNull() ?: return marks
    return marks-last
}

@Composable
internal fun AnnualWorshipScreen(context:Context,section:String,onSettings:()->Unit,onBack:()->Unit) {
    val fasting=section=="Oruçlarım"
    val prefs=remember(section) { context.getSharedPreferences(if(fasting) "ibadet_fasting_years" else "ibadet_dhikr_years",Context.MODE_PRIVATE) }
    var group by remember { mutableStateOf("") }
    var dhikr by remember { mutableStateOf<String?>(null) }
    val custom = PersonalizationStore.counters(context).filter { it.section==section }
    var year by remember { mutableStateOf<Int?>(null) }
    var month by remember { mutableStateOf<Int?>(null) }
    var selectedDay by remember { mutableIntStateOf(0) }
    var extra by remember { mutableStateOf("") }
    var years by remember { mutableStateOf(((1995..2030).toList()+prefs.getStringSet("extra",emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }).distinct().sorted()) }
    fun back() { when { selectedDay>0 -> selectedDay=0; month!=null -> month=null;year!=null -> year=null;group!="" -> { group="";dhikr=null };else -> onBack() } }
    androidx.activity.compose.BackHandler { back() }
    if(group=="RAMAZAN") {
        FeatureSectionScreen(context,"Ramazanlarım",onBack={group=""})
        return
    }
    if(group=="ZİKİR") {
        FeatureSectionScreen(context,"Zikirlerim",onBack={group="YILLIK"})
        return
    }
    Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("‹",Modifier.testTag("annual-back").clickable { back() }.padding(end=8.dp),fontSize=32.sp,color=MaterialTheme.colorScheme.primary)
            Text(upperTr(section),Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick=onSettings,modifier=Modifier.testTag("section-settings")) { Text("⚙") }
        }
        if(group=="" && !fasting) {
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                items(PersonalizationStore.builtinCounterNames(context,section)) { name -> AnnualCatalogRow(upperTr(PersonalizationStore.counterLabel(context,section,name))) { dhikr=name;group="YILLIK" } }
                items(custom) { row -> AnnualCatalogRow(upperTr(row.name)) { dhikr="custom:"+row.id;group="YILLIK" } }
            }
        } else if(group=="") {
            if(custom.isNotEmpty()) AnnualCatalogRow("ÖZEL SAYAÇLAR") { group="ÖZEL" }
            AnnualCatalogRow("RAMAZAN ORUÇLARIM") { group="RAMAZAN" }
            AnnualCatalogRow("YILLIK ORUÇLARIM") { group="YILLIK" }
        } else if(group=="ÖZEL") {
            Text("ÖZEL SAYAÇLAR",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            SectionPersonalCounters(context,section)
        } else if(year==null) {
            if(!fasting) Text(custom.firstOrNull { "custom:"+it.id==dhikr }?.name ?: dhikr.orEmpty(),fontWeight=FontWeight.Bold)
            Row(verticalAlignment=Alignment.CenterVertically) {
                OutlinedTextField(extra,{extra=it.filter(Char::isDigit).take(4)},label={Text("YIL EKLE")},singleLine=true,modifier=Modifier.weight(1f))
                TextButton(onClick={extra.toIntOrNull()?.takeIf { it in 1..9999 }?.let { y -> years=(years+y).distinct().sorted();prefs.edit().putStringSet("extra",years.filter { it !in 1995..2030 }.map { it.toString() }.toSet()).apply();extra="" }}) { Text("EKLE") }
            }
            LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.weight(1f).testTag("annual-year-list")) {
                items(years) { y -> AnnualCatalogRow(y.toString()) { year=y } }
            }
        } else if(month==null) {
            Text(year.toString(),fontWeight=FontWeight.Bold)
            LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),modifier=Modifier.weight(1f).testTag("annual-month-list")) {
                items(annualMonthNames.indices.toList()) { i -> AnnualCatalogRow(annualMonthNames[i]) { month=i } }
            }
        } else if(!fasting && selectedDay>0) {
            val y=year!!
            val mo=month!!
            val numberKey=dhikrDayKey(dhikr,y,mo,selectedDay)
            var numberMarks by remember(numberKey) {
                mutableStateOf(normalizeDhikrDayMarks(prefs.getStringSet(numberKey,emptySet()).orEmpty()))
            }
            var numberPage by remember(numberKey) {
                mutableIntStateOf(prefs.getInt(numberKey+":page",0).coerceIn(0,3))
            }
            val pageStart=numberPage*30+1
            val pageEnd=minOf(pageStart+29,100)
            Text((upperTr(custom.firstOrNull { "custom:"+it.id==dhikr }?.name ?: dhikr.orEmpty())+" • "+y+" • "+annualMonthNames[mo]+" • "+selectedDay+". GÜN"),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Text("TAMAMLANAN",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.SemiBold)
                Text(numberMarks.size.toString()+"/100",fontSize=20.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,modifier=Modifier.testTag("dhikr-day-progress"))
            }
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns=androidx.compose.foundation.lazy.grid.GridCells.Fixed(5),
                modifier=Modifier.weight(1f).fillMaxWidth().testTag("dhikr-day-number-grid"),
                horizontalArrangement=Arrangement.spacedBy(5.dp),
                verticalArrangement=Arrangement.spacedBy(5.dp)
            ) {
                items(pageEnd-pageStart+1) { index ->
                    val n=pageStart+index
                    val done=n in numberMarks
                    Surface(
                        shape=RoundedCornerShape(9.dp),
                        color=if(done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier=Modifier.height(42.dp).testTag("dhikr-day-number-"+n).clickable {
                            numberMarks=if(done) numberMarks-n else numberMarks+n
                            prefs.edit().putStringSet(numberKey,numberMarks.map { it.toString() }.toSet()).apply()
                        }
                    ) {
                        Box(contentAlignment=Alignment.Center) {
                            Text(n.toString(),fontSize=14.sp,fontWeight=FontWeight.Medium,color=if(done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                TextButton(
                    onClick={numberPage=(numberPage-1).coerceAtLeast(0);prefs.edit().putInt(numberKey+":page",numberPage).apply()},
                    enabled=numberPage>0,
                    modifier=Modifier.testTag("dhikr-day-page-previous")
                ) { Text("ÖNCEKİ") }
                Text("$pageStart–$pageEnd / 100",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.primary,modifier=Modifier.testTag("dhikr-day-page-label"))
                TextButton(
                    onClick={numberPage=(numberPage+1).coerceAtMost(3);prefs.edit().putInt(numberKey+":page",numberPage).apply()},
                    enabled=numberPage<3,
                    modifier=Modifier.testTag("dhikr-day-page-next")
                ) { Text("SONRAKİ") }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
                OutlinedButton(
                    onClick={
                        numberMarks=previousDhikrMark(numberMarks)
                        prefs.edit().putStringSet(numberKey,numberMarks.map { it.toString() }.toSet()).apply()
                    },
                    enabled=numberMarks.isNotEmpty(),
                    modifier=Modifier.weight(1f).height(48.dp).testTag("dhikr-day-minus")
                ) { Text("−",fontSize=25.sp,fontWeight=FontWeight.Bold) }
                Button(
                    onClick={
                        numberMarks=nextDhikrMark(numberMarks)
                        prefs.edit().putStringSet(numberKey,numberMarks.map { it.toString() }.toSet()).apply()
                    },
                    enabled=numberMarks.size<100,
                    modifier=Modifier.weight(1f).height(48.dp).testTag("dhikr-day-plus")
                ) { Text("+",fontSize=25.sp,fontWeight=FontWeight.Bold) }
            }
        } else {
            val y=year!!
            val mo=month!!
            val key=if(fasting) annualMonthKey(y,mo) else "dhikr:"+dhikr+":"+annualMonthKey(y,mo)
            val dayCount=annualDayCount(fasting)
            var marks by remember(key) { mutableStateOf(normalizeAnnualMarks(
                prefs.getStringSet(key,null)?.toSet() ?: if(!fasting && dhikr=="Allah") prefs.getStringSet(annualMonthKey(y,mo),null) ?: prefs.getStringSet("cells:"+y,emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in (mo*31+1)..(mo*31+31) }.map { (it-mo*31).toString() }.toSet() else emptySet(),
                dayCount
            )) }
            var current by remember(key) { mutableIntStateOf(0) }
            Text((if(fasting) "" else upperTr(custom.firstOrNull { "custom:"+it.id==dhikr }?.name ?: dhikr.orEmpty())+" • ")+y.toString()+" • "+annualMonthNames[mo],fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
            if(fasting) WorshipSummary(context,section,dhikr ?: "Genel",marks.size,current,pageTarget=dayCount)
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns=androidx.compose.foundation.lazy.grid.GridCells.Fixed(5),modifier=Modifier.weight(1f).testTag("annual-day-grid"),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                items(dayCount) { index ->
                    val n=(index+1).toString()
                    val done=n in marks
                    val dailyCount=if(fasting) 0 else normalizeDhikrDayMarks(prefs.getStringSet(dhikrDayKey(dhikr,y,mo,index+1),emptySet()).orEmpty()).size
                    Surface(shape=RoundedCornerShape(9.dp),color=if(fasting && done || !fasting && dailyCount>0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,modifier=Modifier.height(44.dp).testTag("annual-day-"+n).clickable {
                        if(fasting) {
                            marks=if(done) marks-n else marks+n
                            current=(current+if(done) -1 else 1).coerceAtLeast(0)
                            prefs.edit().putStringSet(key,marks).apply()
                        } else {
                            selectedDay=index+1
                        }
                    }) { Box(contentAlignment=Alignment.Center) { Text(n,fontSize=15.sp,color=if(fasting && done || !fasting && dailyCount>0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) } }
                }
            }
        }
    }
}
@Composable
private fun AnnualCatalogRow(label:String,onClick:()->Unit) {
    Surface(shape=RoundedCornerShape(9.dp),color=MaterialTheme.colorScheme.primary,modifier=Modifier.fillMaxWidth().testTag("annual-catalog-"+label).clickable(onClick=onClick)) {
        Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),fontSize=13.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onPrimary)
            Text("›",color=MaterialTheme.colorScheme.onPrimary)
        }
    }
}
