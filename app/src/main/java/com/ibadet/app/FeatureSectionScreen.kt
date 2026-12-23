package com.ibadet.app

import android.Manifest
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
    var sessionRevision by remember { mutableIntStateOf(0) }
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
    var showSectionSettings by remember { mutableStateOf(false) }
    val sharedTrackingPrefs = remember(context) { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    var sectionTargetInput by remember { mutableStateOf(sharedTrackingPrefs.getInt("target_" + title, prefs.getInt("target_general", 0)).toString()) }
    var confirmDhikrReset by remember { mutableStateOf<String?>(null) }
    var confirmPrayerReset by remember { mutableStateOf<String?>(null) }
    var dhikrCounts by remember {
        mutableStateOf(dhikrNames.associateWith { prefs.getInt("dhikr_" + it, ALLAH_DHIKR_BASELINE) })
    }
    var dhikrTargets by remember {
        mutableStateOf(dhikrNames.associateWith { prefs.getInt("target_dhikr_" + it, 0) })
    }
    var prayerTargets by remember {
        mutableStateOf(listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
            .associateWith { prefs.getInt("target_counter_" + it, 0) })
    }
    LaunchedEffect(title, dhikrNames) {
        if (title == "Zikirlerim") dhikrNames.forEach { CounterHistoryStore.beginVisit(context, title, it) }
    }
    LaunchedEffect(title) {
        when (title) {
            "Farz Namazlarımın Tesbihatları" ->
                listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı")
                    .forEach { CounterHistoryStore.beginVisit(context, title, it) }
            "Namazlarım", "Hatimlerim", "Oruçlarım", "Ramazanlarım" ->
                CounterHistoryStore.beginVisit(context, title, "Genel")
        }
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
        if (title == "Zikirlerim") AllahDhikrWidgetProvider.refreshAll(context)
    }
    LaunchedEffect(counters, savedItems, selectedDays) {
        AllahDhikrWidgetProvider.refreshAll(context)
    }
    var voiceStatus by remember { mutableStateOf("Sesli sayım için cihazda Türkçe çevrimdışı konuşma hizmeti gerekir.") }
    var voiceListening by remember { mutableStateOf(false) }
    var hasMicPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var voiceRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var lastVoicePhrase by remember { mutableStateOf("") }
    var lastVoicePhraseAt by remember { mutableLongStateOf(0L) }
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
        sessionRevision++
        AllahDhikrWidgetProvider.refreshAll(context)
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
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { showSectionSettings = true }) { Text("⚙", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp) }
            }
        }

        when (title) {
            "Zikirlerim" -> {
                items(dhikrNames, key = { it }) { dhikr ->
                    val count = dhikrCounts[dhikr] ?: ALLAH_DHIKR_BASELINE
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                val visit = CounterHistoryStore.visit(context, title, dhikr)
                                val target = dhikrTargets[dhikr] ?: 0
                                Text(dhikr, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text("Tamamlanan sayı: " + NumberFormat.getIntegerInstance(Locale("tr", "TR")).format(count), color = featureMuted, fontSize = 12.sp, modifier = Modifier.testTag("zikir-count-$dhikr"))
                                Text("Hedeflenen sayı: $target • Tamamlanmayan sayı: ${(target - count).coerceAtLeast(0)}", color = featureMuted, fontSize = 11.sp)
                                Text("Şu an okunan sayı: ${visit.currentVisitCount}", color = featureMuted, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = {
                                val current = dhikrCounts[dhikr] ?: prefs.getInt("dhikr_" + dhikr, ALLAH_DHIKR_BASELINE)
                                val next = (current - 1).coerceAtLeast(0)
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                                CounterHistoryStore.recordChange(context, title, dhikr, current, next)
                                sessionRevision++
                            }) { Text("−") }
                            Button(onClick = {
                                val current = dhikrCounts[dhikr] ?: prefs.getInt("dhikr_" + dhikr, ALLAH_DHIKR_BASELINE)
                                val next = current + 1
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                                CounterHistoryStore.recordChange(context, title, dhikr, current, next)
                                sessionRevision++
                            }) { Text("+") }
                            TextButton(onClick = { confirmDhikrReset = dhikr }) { Text("Sıfırla") }
                        }
                    }
                }
                item {
                    Text("Zikir sayaçların ayrı ayrı saklanır. Her dokunuş bir artırır; eksi ile geri alabilirsin.", color = featureMuted, fontSize = 12.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("ÇEVRİMDIŞI SESLİ SAYIM", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(voiceStatus, color = featureMuted, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (!hasMicPermission) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else if (Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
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
                                                    override fun onEndOfSpeech() { /* Recognition results restart listening below. */ }
                                                    override fun onError(error: Int) {
                                                        if (voiceListening && voiceRecognizer === recognizer &&
                                                            error != SpeechRecognizer.ERROR_RECOGNIZER_BUSY &&
                                                            error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                                                            voiceStatus = "Dinlemeye devam ediyorum…"
                                                            recognizer.cancel()
                                                            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                                                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                                                                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                                                            })
                                                        } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                                                            voiceListening = false
                                                            voiceStatus = "Mikrofon izni gerekli."
                                                        }
                                                    }
                                                    override fun onResults(results: Bundle?) {
                                                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                                                        fun normalizeSpeech(value: String) = value.lowercase(Locale("tr", "TR"))
                                                            .replace("ı", "i").replace("â", "a").replace("û", "u")
                                                            .replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
                                                        val normalized = normalizeSpeech(phrase)
                                                        val now = System.currentTimeMillis()
                                                        val duplicateResult = normalized.isNotBlank() && normalized == lastVoicePhrase && now - lastVoicePhraseAt < 1400L
                                                        if (normalized.isNotBlank() && !duplicateResult) {
                                                            lastVoicePhrase = normalized
                                                            lastVoicePhraseAt = now
                                                        }
                                                        val match = if (duplicateResult) null else dhikrNames.firstOrNull { name ->
                                                            val spoken = normalizeSpeech(name)
                                                            normalized == spoken || normalized.contains(spoken) ||
                                                                (spoken.startsWith("el ") && normalized.contains(spoken.removePrefix("el ")))
                                                        }
                                                        if (match != null) {
                                                            val spoken = normalizeSpeech(match)
                                                            val occurrences = Regex("(?<![a-z0-9])" + Regex.escape(spoken) + "(?![a-z0-9])")
                                                                .findAll(normalized).count().coerceAtLeast(1)
                                                            val before = dhikrCounts[match] ?: prefs.getInt("dhikr_" + match, ALLAH_DHIKR_BASELINE)
                                                            val next = before + occurrences
                                                            dhikrCounts = dhikrCounts + (match to next)
                                                            prefs.edit().putInt("dhikr_" + match, next).apply()
                                                            CounterHistoryStore.recordChange(context, title, match, before, next, source = "VOICE")
                                                            sessionRevision++
                                                            voiceStatus = "Tanınan: $match • $occurrences tekrar sayıldı. Dinliyorum…"
                                                        } else if (phrase.isNotBlank()) {
                                                            voiceStatus = "Tanınan söz: $phrase • Dinlemeye devam ediyorum…"
                                                        }
                                                        if (voiceListening && voiceRecognizer === recognizer) {
                                                            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                                                                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                                                                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                                                            })
                                                        }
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
                                    },
                                    enabled = !voiceListening,
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (hasMicPermission) "Sesli say" else "Mikrofon izni") }
                                OutlinedButton(
                                    onClick = {
                                        voiceRecognizer?.cancel()
                                        voiceRecognizer?.destroy()
                                        voiceRecognizer = null
                                        voiceListening = false
                                        voiceStatus = "Sesli sayım durduruldu."
                                    },
                                    enabled = voiceListening
                                ) { Text("Durdur") }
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
                            Text("Günlük toplam: +$plus / −$minus", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                items(historyCounterEntries, key = { "counter-" + it.timestamp + "-" + it.section + "-" + it.item + "-" + it.source + "-" + it.sessionId }) { entry ->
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
                            sessionRevision++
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
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                val visit = CounterHistoryStore.visit(context, title, prayer)
                                val target = prayerTargets[prayer] ?: 0
                                Text(prayer, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("Tamamlanan sayı: $count • Tamamlanmayan sayı: ${(target - count).coerceAtLeast(0)}", color = featureMuted, fontSize = 12.sp)
                                Text("Hedeflenen sayı: $target • Şu an okunan sayı: ${visit.currentVisitCount}", color = featureMuted, fontSize = 11.sp)
                                
                            }
                            OutlinedButton(onClick = {
                                val next = (count - 1).coerceAtLeast(0)
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                                CounterHistoryStore.recordChange(context, title, prayer, count, next)
                                sessionRevision++
                            }) { Text("−") }
                            Button(onClick = {
                                val next = count + 1
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                                CounterHistoryStore.recordChange(context, title, prayer, count, next)
                                sessionRevision++
                            }) { Text("+") }
                            TextButton(onClick = { confirmPrayerReset = prayer }) { Text("Sıfırla") }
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
                            sessionRevision++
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
                            sessionRevision++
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
    if (showSectionSettings) {
        AlertDialog(
            onDismissRequest = { showSectionSettings = false },
            title = { Text(title + " ayarları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                    if (title == "Zikirlerim") {
                        Text("ZİKİR EKLE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = newDhikrName, onValueChange = { newDhikrName = it.take(50) }, label = { Text("Yeni zikir adı") }, singleLine = true)
                        Button(onClick = {
                            val name = newDhikrName.trim()
                            if (name.isNotEmpty() && dhikrNames.none { it.equals(name, ignoreCase = true) }) {
                                dhikrNames = dhikrNames + name
                                dhikrCounts = dhikrCounts + (name to ALLAH_DHIKR_BASELINE)
                                dhikrTargets = dhikrTargets + (name to 0)
                                prefs.edit().putString("dhikr_names", dhikrNames.joinToString("\n")).putInt("dhikr_" + name, ALLAH_DHIKR_BASELINE).apply()
                                newDhikrName = ""
                            }
                        }, enabled = newDhikrName.isNotBlank()) { Text("Zikir ekle") }
                        Text("ZİKİR HEDEFLERİ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        dhikrNames.forEach { name ->
                            var value by remember(name) { mutableStateOf((dhikrTargets[name] ?: 0).toString()) }
                            OutlinedTextField(value = value, onValueChange = {
                                value = it.filter(Char::isDigit).take(8)
                                val target = value.toIntOrNull() ?: 0
                                dhikrTargets = dhikrTargets + (name to target)
                                prefs.edit().putInt("target_dhikr_" + name, target).apply()
                            }, label = { Text(name + " hedefi") }, singleLine = true)
                        }
                    } else if (title == "Farz Namazlarımın Tesbihatları") {
                        prayerTargets.keys.forEach { prayer ->
                            var value by remember(prayer) { mutableStateOf((prayerTargets[prayer] ?: 0).toString()) }
                            OutlinedTextField(value = value, onValueChange = {
                                value = it.filter(Char::isDigit).take(8)
                                val target = value.toIntOrNull() ?: 0
                                prayerTargets = prayerTargets + (prayer to target)
                                prefs.edit().putInt("target_counter_" + prayer, target).apply()
                            }, label = { Text(prayer + " hedefi") }, singleLine = true)
                        }
                    } else {
                        OutlinedTextField(
                            value = sectionTargetInput,
                            onValueChange = { sectionTargetInput = it.filter(Char::isDigit).take(8) },
                            label = { Text("Hedeflenen sayı") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = sectionTargetInput.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    prefs.edit().putInt("target_general", target).apply()
                    sharedTrackingPrefs.edit().putInt("target_" + title, target).apply()
                    if (title == "Oruçlarım") sharedTrackingPrefs.edit().putInt("fasting_target", target).apply()
                    showSectionSettings = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showSectionSettings = false }) { Text("Vazgeç") } }
        )
    }
}
