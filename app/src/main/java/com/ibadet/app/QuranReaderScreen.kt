package com.ibadet.app

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

private val quranMuted = Color(0xFF71847E)

private data class QuranSuraInfo(
    val index: Int,
    val ayas: Int,
    val start: Int,
    val arabicName: String,
    val latinName: String,
    val revelation: String
)

private data class QuranMarker(val index: Int, val globalStart: Int)

private data class QuranOfflineData(
    val verses: List<String>,
    val suras: List<QuranSuraInfo>,
    val pages: List<QuranMarker>,
    val juzs: List<QuranMarker>
)

private fun readQuranData(context: Context): QuranOfflineData {
    val verses = context.assets.open("quran-uthmani.txt").bufferedReader(Charsets.UTF_8)
        .useLines { sequence -> sequence.filter { it.isNotBlank() && !it.trimStart().startsWith("#") }.toList() }
    val suras = mutableListOf<QuranSuraInfo>()
    val pages = mutableListOf<QuranMarker>()
    val juzs = mutableListOf<QuranMarker>()
    val parser = Xml.newPullParser()
    context.assets.open("quran-data.xml").use { input ->
        parser.setInput(input, "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "sura" -> {
                        suras.add(
                            QuranSuraInfo(
                                index = parser.getAttributeValue(null, "index").toInt(),
                                ayas = parser.getAttributeValue(null, "ayas").toInt(),
                                start = parser.getAttributeValue(null, "start").toInt(),
                                arabicName = parser.getAttributeValue(null, "name") ?: "",
                                latinName = parser.getAttributeValue(null, "tname") ?: "",
                                revelation = parser.getAttributeValue(null, "type") ?: ""
                            )
                        )
                    }
                    "page" -> {
                        val sura = parser.getAttributeValue(null, "sura").toInt()
                        val aya = parser.getAttributeValue(null, "aya").toInt()
                        pages.add(QuranMarker(parser.getAttributeValue(null, "index").toInt(), suras.first { it.index == sura }.start + aya - 1))
                    }
                    "juz" -> {
                        val sura = parser.getAttributeValue(null, "sura").toInt()
                        val aya = parser.getAttributeValue(null, "aya").toInt()
                        juzs.add(QuranMarker(parser.getAttributeValue(null, "index").toInt(), suras.first { it.index == sura }.start + aya - 1))
                    }
                }
            }
            event = parser.next()
        }
    }
    require(verses.size == 6236 && suras.size == 114 && pages.size == 604 && juzs.size == 30)
    return QuranOfflineData(verses, suras, pages, juzs)
}

private suspend fun loadTurkishMeal(context: Context, sura: Int): Map<String, String> = withContext(Dispatchers.IO) {
    val prefs = context.getSharedPreferences("ibadet_quran_meal", Context.MODE_PRIVATE)
    val cacheKey = "turkish_rwwad_1.0.4_" + sura
    fun parse(jsonText: String): Map<String, String> {
        val root = JSONObject(jsonText)
        val result = root.getJSONArray("result")
        val values = mutableMapOf<String, String>()
        for (i in 0 until result.length()) {
            val item = result.getJSONObject(i)
            values[item.getString("sura") + ":" + item.getString("aya")] = item.getString("translation")
        }
        return values
    }
    val cached = prefs.getString(cacheKey, null)
    val cachedTranslations = cached?.let { raw ->
        runCatching { parse(raw) }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
    if (cachedTranslations != null) return@withContext cachedTranslations
    if (cached != null) prefs.edit().remove(cacheKey).apply()

    var connection: HttpURLConnection? = null
    try {
        connection = URL("https://quranenc.com/api/v1/translation/sura/turkish_rwwad/$sura")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 12000
        connection.readTimeout = 12000
        connection.requestMethod = "GET"
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val parsed = parse(body)
        if (parsed.isNotEmpty()) prefs.edit().putString(cacheKey, body).apply()
        parsed
    } catch (_: Exception) {
        emptyMap()
    } finally {
        connection?.disconnect()
    }
}

@Volatile private var cachedQuranData: QuranOfflineData? = null

@Composable
fun QuranReaderScreen(context: Context, onBack: () -> Unit) {
    var loading by remember { mutableStateOf(cachedQuranData == null) }
    val loaded = produceState(cachedQuranData, context) {
        if (value == null) value = withContext(Dispatchers.IO) {
            runCatching { readQuranData(context.applicationContext) }.getOrNull()?.also { cachedQuranData = it }
        }
        loading = false
    }
    val data = loaded.value
    val prefs = remember { context.getSharedPreferences("ibadet_quran", Context.MODE_PRIVATE) }
    var mode by remember { mutableStateOf("Sureler") }
    var selectedIndex by remember { mutableIntStateOf(0) }
    val readerMenuState = remember(mode) { LazyListState() }
    var mealTranslations by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var mealLoading by remember { mutableStateOf(false) }
    var bookmarks by remember { mutableStateOf(prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet()) }
    var noteDialogKey by remember { mutableStateOf<String?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var focusAyah by remember { mutableIntStateOf(0) }
    val verseListState = rememberLazyListState()
    var customReciters by remember {
        mutableStateOf(runCatching {
            val saved = JSONArray(prefs.getString("custom_reciters", "[]") ?: "[]")
            (0 until saved.length()).mapNotNull { index ->
                val item = saved.optJSONObject(index) ?: return@mapNotNull null
                val name = item.optString("name").trim()
                val folder = item.optString("folder").trim()
                if (name.isNotEmpty() && folder.matches(Regex("[A-Za-z0-9_.-]+"))) QuranReciterOption(name, folder) else null
            }
        }.getOrDefault(emptyList()))
    }
    val reciters = quranReciters + customReciters
    var showAddReciterDialog by remember { mutableStateOf(false) }
    var newReciterName by remember { mutableStateOf("") }
    var newReciterFolder by remember { mutableStateOf("") }
    var reciterFolder by remember { mutableStateOf(prefs.getString("reciter_folder", DEFAULT_QURAN_AUDIO_FOLDER) ?: DEFAULT_QURAN_AUDIO_FOLDER) }
    var reciterMenuExpanded by remember { mutableStateOf(false) }
    var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val audioTimeoutHandler = remember { Handler(Looper.getMainLooper()) }
    var audioPrepareTimeout by remember { mutableStateOf<Runnable?>(null) }
    var playingVerse by remember { mutableStateOf<String?>(null) }
    var isAudioPaused by remember { mutableStateOf(false) }
    var audioStatus by remember { mutableStateOf("Ayet sesini dinlemek için internet bağlantısı gerekir.") }
    var repeatMode by remember { mutableStateOf(prefs.getString("audio_repeat_mode", "1") ?: "1") }
    var repeatCount by remember { mutableIntStateOf(0) }
    var autoFollow by remember { mutableStateOf(prefs.getBoolean("audio_auto_follow", false)) }
    var audioVolume by remember { mutableFloatStateOf(prefs.getFloat("audio_volume", 1f).coerceIn(0f, 1f)) }
    var audioSpeed by remember { mutableFloatStateOf(prefs.getFloat("audio_speed", 1f).coerceIn(0.5f, 1.5f)) }
    var followGlobalIndex by remember { mutableIntStateOf(-1) }

    DisposableEffect(Unit) {
        onDispose {
            audioPrepareTimeout?.let(audioTimeoutHandler::removeCallbacks)
            audioPrepareTimeout = null
            runCatching { audioPlayer?.release() }
            audioPlayer = null
        }
    }

    fun playVerseAudio(globalIndex: Int, verseKey: String, sourceFolder: String = reciterFolder, allowFallback: Boolean = true) {
        val sura = data?.suras?.lastOrNull { it.start <= globalIndex }
        if (sura == null) {
            audioStatus = "Ayet bilgisi bulunamadı."
            return
        }
        val ayahNumber = globalIndex - sura.start + 1
        val audioUrl = quranVerseAudioUrl(sourceFolder, sura.index, ayahNumber)
        runCatching {
            audioPrepareTimeout?.let(audioTimeoutHandler::removeCallbacks)
            audioPrepareTimeout = null
            runCatching { audioPlayer?.release() }
            repeatCount = 0
            val player = MediaPlayer()
            audioPlayer = player
            playingVerse = verseKey
            audioStatus = "Ayet sesi yükleniyor…"

            fun clearPrepareTimeout() {
                audioPrepareTimeout?.let(audioTimeoutHandler::removeCallbacks)
                audioPrepareTimeout = null
            }

            fun useFallback(reason: String) {
                clearPrepareTimeout()
                runCatching { player.release() }
                if (audioPlayer === player) audioPlayer = null
                if (playingVerse == verseKey) playingVerse = null
                isAudioPaused = false
                val fallbackFolder = quranAudioFallbackFolder(sourceFolder, allowFallback)
                if (fallbackFolder != null) {
                    audioStatus = "$reason Alafasy yedek kaynağı deneniyor."
                    playVerseAudio(globalIndex, verseKey, fallbackFolder, false)
                } else {
                    audioStatus = "Ses açılamadı. İnternet bağlantısını veya ses kaynağını kontrol et."
                }
            }

            player.setOnPreparedListener {
                clearPrepareTimeout()
                isAudioPaused = false
                audioStatus = if (sourceFolder == reciterFolder) "Çalıyor: $verseKey" else "Çalıyor: $verseKey (yedek ses kaynağı)"
                it.setVolume(audioVolume, audioVolume)
                runCatching { it.playbackParams = it.playbackParams.setSpeed(audioSpeed) }
                it.start()
            }
            player.setOnCompletionListener { completedPlayer ->
                clearPrepareTimeout()
                val totalPlays = when (repeatMode) {
                    "10" -> 10
                    "∞" -> Int.MAX_VALUE
                    else -> 1
                }
                if (repeatCount + 1 < totalPlays) {
                    repeatCount += 1
                    runCatching {
                        completedPlayer.seekTo(0)
                        completedPlayer.start()
                    }.onFailure {
                        completedPlayer.release()
                        if (audioPlayer === completedPlayer) audioPlayer = null
                        playingVerse = null
                        audioStatus = "Ayet tekrarlanamadı."
                    }
                } else {
                    completedPlayer.release()
                    if (audioPlayer === completedPlayer) audioPlayer = null
                    if (playingVerse == verseKey) playingVerse = null
                    isAudioPaused = false
                    val nextGlobal = globalIndex + 1
                    val nextSura = data?.suras?.lastOrNull { it.start <= nextGlobal }
                    if (autoFollow && data != null && nextGlobal < data.verses.size && nextSura != null) {
                        val nextAyah = nextGlobal - nextSura.start + 1
                        when (mode) {
                            "Sureler" -> {
                                selectedIndex = nextSura.index
                                focusAyah = nextAyah
                            }
                            "Sayfalar" -> {
                                selectedIndex = data.pages.lastOrNull { it.globalStart <= nextGlobal }?.index ?: selectedIndex
                            }
                            "Cüzler" -> {
                                selectedIndex = data.juzs.lastOrNull { it.globalStart <= nextGlobal }?.index ?: selectedIndex
                            }
                        }
                        prefs.edit().putString("last_location", "$mode:$selectedIndex").apply()
                        followGlobalIndex = nextGlobal
                        playVerseAudio(nextGlobal, "${nextSura.index}:$nextAyah", sourceFolder, allowFallback)
                    } else {
                        audioStatus = "Ayet tamamlandı."
                    }
                }
            }
            player.setOnErrorListener { _, _, _ ->
                useFallback("Seçilen hafızın ses kaynağı açılamadı;")
                true
            }
            player.setDataSource(audioUrl)
            player.prepareAsync()

            // Some missing EveryAyah files never return an HTTP error.
            // Bound preparation time so playback cannot stall indefinitely.
            val timeout = Runnable {
                if (audioPlayer === player) {
                    useFallback("Ses kaynağı 20 saniye içinde yanıt vermedi;")
                }
            }
            audioPrepareTimeout = timeout
            audioTimeoutHandler.postDelayed(timeout, 20_000L)
        }.onFailure {
            audioPrepareTimeout?.let(audioTimeoutHandler::removeCallbacks)
            audioPrepareTimeout = null
            runCatching { audioPlayer?.release() }
            audioPlayer = null
            playingVerse = null
            isAudioPaused = false
            val fallbackFolder = quranAudioFallbackFolder(sourceFolder, allowFallback)
            if (fallbackFolder != null) {
                audioStatus = "Seçilen hafızın ses kaynağı açılamadı; Alafasy yedek kaynağı deneniyor."
                playVerseAudio(globalIndex, verseKey, fallbackFolder, false)
            } else {
                audioStatus = "Ses başlatılamadı: ${it.message ?: "bağlantı hatası"}"
            }
        }
    }

    fun stopVerseAudio() {
        audioPrepareTimeout?.let(audioTimeoutHandler::removeCallbacks)
        audioPrepareTimeout = null
        runCatching { audioPlayer?.release() }
        audioPlayer = null
        playingVerse = null
        isAudioPaused = false
        audioStatus = "Ses durduruldu."
    }

    fun openLast() {
        val savedLocation = prefs.getString("last_location", "Sayfalar:1") ?: "Sayfalar:1"
        val savedMode = savedLocation.substringBefore(":")
        val savedIndex = savedLocation.substringAfter(":", "1").toIntOrNull() ?: 1
        val maxIndex = when (savedMode) {
            "Sureler" -> 114
            "Sayfalar" -> 604
            "Cüzler" -> 30
            else -> 604
        }
        mode = if (savedMode in setOf("Sureler", "Sayfalar", "Cüzler")) savedMode else "Sayfalar"
        selectedIndex = savedIndex.coerceIn(1, maxIndex)
    }

    fun goBack() {
        if (selectedIndex > 0) {
            stopVerseAudio()
            selectedIndex = 0
        } else onBack()
    }
    BackHandler { goBack() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                modifier = Modifier.clickable { goBack() }.padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(PersonalizationStore.label(context,"Kur’an-ı Kerim","KUR'AN'I KERİM"), color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Çevrimdışı Uthmani mushaf", color = quranMuted, fontSize = 11.sp)
            }
            TextButton(onClick = { openLast() }) { Text("Kaldığım yer") }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("HAFIZLAR", color = quranMuted, fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
            Box {
                OutlinedButton(onClick = { reciterMenuExpanded = true }) {
                    Text(reciters.firstOrNull { it.folder == reciterFolder }?.name ?: "Hafız seç")
                }
                DropdownMenu(expanded = reciterMenuExpanded, onDismissRequest = { reciterMenuExpanded = false }) {
                    reciters.forEach { (name, folder) ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                reciterFolder = folder
                                prefs.edit().putString("reciter_folder", folder).apply()
                                reciterMenuExpanded = false
                                stopVerseAudio()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("＋ Hafız Ekle") },
                        onClick = {
                            reciterMenuExpanded = false
                            newReciterName = ""
                            newReciterFolder = ""
                            showAddReciterDialog = true
                        }
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { stopVerseAudio() }, enabled = audioPlayer != null) { Text("Sesi durdur") }
        }
        Text(
            audioStatus,
            color = quranMuted,
            fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ses", color = quranMuted, fontSize = 11.sp)
            Slider(
                value = audioVolume,
                onValueChange = {
                    audioVolume = it
                    prefs.edit().putFloat("audio_volume", it).apply()
                    runCatching { audioPlayer?.setVolume(it, it) }
                },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            Text("${(audioVolume * 100).toInt()}%", color = quranMuted, fontSize = 10.sp)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Hız", color = quranMuted, fontSize = 11.sp)
            Slider(
                value = audioSpeed,
                onValueChange = {
                    audioSpeed = it
                    prefs.edit().putFloat("audio_speed", it).apply()
                    runCatching {
                        audioPlayer?.let { player -> player.playbackParams = player.playbackParams.setSpeed(it) }
                    }
                },
                valueRange = 0.5f..1.5f,
                modifier = Modifier.weight(1f)
            )
            Text(String.format(java.util.Locale.US, "%.1fx", audioSpeed), color = quranMuted, fontSize = 10.sp)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tekrar", color = quranMuted, fontSize = 11.sp)
            listOf("1", "10", "∞").forEach { value ->
                FilterChip(
                    selected = repeatMode == value,
                    onClick = {
                        repeatMode = value
                        prefs.edit().putString("audio_repeat_mode", value).apply()
                    },
                    label = { Text(value) }
                )
            }
            Spacer(Modifier.weight(1f))
            Text("Ayet takibi", color = quranMuted, fontSize = 10.sp)
            Switch(
                checked = autoFollow,
                onCheckedChange = {
                    autoFollow = it
                    prefs.edit().putBoolean("audio_auto_follow", it).apply()
                }
            )
        }

        if (data == null) {
            Text(if (loading) "Kur’an metni yükleniyor…" else "Kur’an metni açılamadı. Uygulama dosyalarının eksiksiz yüklendiğini kontrol et.", modifier = Modifier.padding(18.dp), color = quranMuted)
        } else if (selectedIndex == 0) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Sureler", "Sayfalar", "Cüzler", "Yer imleri").forEach { tab ->
                    FilterChip(
                        selected = mode == tab,
                        onClick = { mode = tab },
                        label = { Text(tab) }
                    )
                }
            }
            Text(
                "114 sure • 6.236 ayet • 604 sayfa • 30 cüz",
                color = quranMuted, fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
            when (mode) {
                "Yer imleri" -> {
                    val orderedBookmarks = bookmarks.sortedWith(compareBy({ it.substringBefore(":").toIntOrNull() ?: 999 }, { it.substringAfter(":").toIntOrNull() ?: 999 }))
                    LazyColumn(
                        state = readerMenuState,
                        modifier = Modifier.heightIn(max = 600.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (orderedBookmarks.isEmpty()) {
                            item { Text("Henüz yer imi eklemedin.", color = quranMuted, modifier = Modifier.padding(18.dp)) }
                        }
                        items(orderedBookmarks, key = { it }) { key ->
                            val suraNo = key.substringBefore(":").toIntOrNull() ?: 1
                            val ayaNo = key.substringAfter(":").toIntOrNull() ?: 1
                            val suraInfo = data.suras.getOrNull(suraNo - 1)
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    mode = "Sureler"
                                    selectedIndex = suraNo
                                    focusAyah = ayaNo
                                    prefs.edit().putString("last_location", "Sureler:$suraNo").apply()
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text("${suraInfo?.latinName ?: "Sure $suraNo"} • Ayet $ayaNo", modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                "Sureler" -> LazyColumn(state = readerMenuState, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(data.suras, key = { it.index }) { sura ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedIndex = sura.index
                                prefs.edit().putString("last_location", "Sureler:${sura.index}").apply()
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(sura.index.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(sura.latinName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("${sura.ayas} ayet • ${if (sura.revelation == "Meccan") "Mekkî" else "Medenî"}", color = quranMuted, fontSize = 11.sp)
                                }
                                Text(sura.arabicName, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                            }
                        }
                    }
                }
                "Sayfalar" -> LazyColumn(state = readerMenuState, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(data.pages, key = { it.index }) { page ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedIndex = page.index
                                prefs.edit().putString("last_location", "Sayfalar:${page.index}").apply()
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text("Mushaf sayfası ${page.index}", modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                else -> LazyColumn(state = readerMenuState, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(data.juzs, key = { it.index }) { juz ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedIndex = juz.index
                                prefs.edit().putString("last_location", "Cüzler:${juz.index}").apply()
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text("${juz.index}. Cüz", modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        } else {
            val range = when (mode) {
                "Sureler" -> {
                    val sura = data.suras.getOrNull(selectedIndex - 1)
                    if (sura == null) 0..-1 else sura.start until (sura.start + sura.ayas)
                }
                "Sayfalar" -> {
                    val marker = data.pages.getOrNull(selectedIndex - 1)
                    if (marker == null) 0..-1 else {
                        val end = data.pages.getOrNull(selectedIndex)?.globalStart ?: data.verses.size
                        marker.globalStart until end
                    }
                }
                else -> {
                    val marker = data.juzs.getOrNull(selectedIndex - 1)
                    if (marker == null) 0..-1 else {
                        val end = data.juzs.getOrNull(selectedIndex)?.globalStart ?: data.verses.size
                        marker.globalStart until end
                    }
                }
            }
            val title = when (mode) {
                "Sureler" -> data.suras.getOrNull(selectedIndex - 1)?.latinName ?: "Sure"
                "Sayfalar" -> "Mushaf sayfası $selectedIndex"
                else -> "$selectedIndex. Cüz"
            }
            LaunchedEffect(followGlobalIndex, mode, selectedIndex) {
                if (mode != "Sureler" && followGlobalIndex in range) {
                    runCatching { verseListState.animateScrollToItem(followGlobalIndex - range.first) }
                }
            }
            val neededSuras = range.mapNotNull { globalIndex ->
                data.suras.lastOrNull { it.start <= globalIndex }?.index
            }.distinct()
            LaunchedEffect(mode, selectedIndex, focusAyah) {
                if (focusAyah > 0 && mode == "Sureler") {
                    runCatching { verseListState.animateScrollToItem((focusAyah - 1).coerceAtLeast(0)) }
                    focusAyah = 0
                }
                mealLoading = true
                val loaded = mutableMapOf<String, String>()
                neededSuras.forEach { suraNumber ->
                    loaded.putAll(loadTurkishMeal(context, suraNumber))
                }
                mealTranslations = loaded
                mealLoading = false
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { selectedIndex = 0 }) { Text("Listeye dön") }
            }
            if (!mealLoading && mealTranslations.isEmpty()) {
                Text(
                    "Türkçe meal ilk indirmede internet bağlantısı ister. Daha önce indirilen sureler çevrimdışı görüntülenebilir.",
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                    color = quranMuted,
                    fontSize = 11.sp
                )
            }
            LazyColumn(
                state = verseListState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(range.toList()) { globalIndex ->
                    val sura = data.suras.lastOrNull { it.start <= globalIndex }
                    val ayahNumber = if (sura != null) globalIndex - sura.start + 1 else 0
                    Column(Modifier.fillMaxWidth()) {
                        if (mode != "Sureler") {
                            Text("${sura?.latinName ?: ""} • Ayet $ayahNumber", color = quranMuted, fontSize = 10.sp)
                        } else {
                            Text("﴿$ayahNumber﴾", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                        }
                        Text(
                            data.verses.getOrElse(globalIndex) { "" },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 25.sp,
                            lineHeight = 43.sp,
                            textAlign = TextAlign.Right
                        )
                        val verseKey = "${sura?.index}:$ayahNumber"
                        val meal = mealTranslations[verseKey]
                        if (meal != null) {
                            Text(meal, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, lineHeight = 23.sp)
                        } else if (mealLoading) {
                            Text("Meal yükleniyor…", color = quranMuted, fontSize = 10.sp)
                        }
                        val existingNote = prefs.getString("note_" + verseKey, null)
                        if (existingNote != null) {
                            Text("Not: $existingNote", color = quranMuted, fontSize = 11.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                if (playingVerse == verseKey && audioPlayer != null) {
                                    runCatching {
                                        if (isAudioPaused) {
                                            audioPlayer?.start()
                                            isAudioPaused = false
                                            audioStatus = "Çalıyor: $verseKey"
                                        } else if (audioPlayer?.isPlaying == true) {
                                            audioPlayer?.pause()
                                            isAudioPaused = true
                                            audioStatus = "Duraklatıldı: $verseKey"
                                        } else {
                                            playVerseAudio(globalIndex, verseKey)
                                        }
                                    }.onFailure { audioStatus = "Ses kontrol edilemedi." }
                                } else {
                                    playVerseAudio(globalIndex, verseKey)
                                }
                            }) {
                                Text(
                                    if (playingVerse != verseKey) "Ayet sesini dinle"
                                    else if (isAudioPaused) "Devam et"
                                    else "Duraklat"
                                )
                            }
                            TextButton(onClick = {
                                bookmarks = if (verseKey in bookmarks) bookmarks - verseKey else bookmarks + verseKey
                                prefs.edit().putStringSet("bookmarks", bookmarks).apply()
                            }) { Text(if (verseKey in bookmarks) "Yer imini kaldır" else "Yer imi ekle") }
                            TextButton(onClick = {
                                noteDraft = existingNote ?: ""
                                noteDialogKey = verseKey
                            }) { Text(if (existingNote == null) "Not ekle" else "Notu düzenle") }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { if (selectedIndex > 1) { selectedIndex--; prefs.edit().putString("last_location", "$mode:$selectedIndex").apply() } }) { Text("Önceki") }
                Text("$selectedIndex", color = quranMuted)
                Button(onClick = {
                    val max = when (mode) { "Sureler" -> 114; "Sayfalar" -> 604; else -> 30 }
                    if (selectedIndex < max) selectedIndex++
                    prefs.edit().putString("last_location", "$mode:$selectedIndex").apply()
                }) { Text("Sonraki") }
            }
        }

        if (showAddReciterDialog) {
            AlertDialog(
                onDismissRequest = { showAddReciterDialog = false },
                title = { Text("Hafız Ekle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = newReciterName, onValueChange = { newReciterName = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Hafızın adı") })
                        OutlinedTextField(value = newReciterFolder, onValueChange = { newReciterFolder = it.trim() }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("EveryAyah ses klasörü") }, supportingText = { Text("Örnek: Alafasy_128kbps") })
                        Text("Eklenen kaynak mevcut ayet çalma, otomatik ayet takibi ve yedek ses sistemiyle birlikte çalışır. Klasör adı EveryAyah kataloğunda bulunmalıdır.", color = quranMuted, fontSize = 11.sp)
                    }
                },
                confirmButton = {
                    TextButton(enabled = newReciterName.isNotBlank() && newReciterFolder.matches(Regex("[A-Za-z0-9_.-]+")) && reciters.none { it.folder.equals(newReciterFolder, ignoreCase = true) }, onClick = {
                        val added = QuranReciterOption(newReciterName.trim(), newReciterFolder.trim())
                        customReciters = customReciters + added
                        val json = JSONArray()
                        customReciters.forEach { item -> json.put(JSONObject().put("name", item.name).put("folder", item.folder)) }
                        prefs.edit().putString("custom_reciters", json.toString()).putString("reciter_folder", added.folder).apply()
                        reciterFolder = added.folder
                        showAddReciterDialog = false
                        stopVerseAudio()
                    }) { Text("Kaydet") }
                },
                dismissButton = { TextButton(onClick = { showAddReciterDialog = false }) { Text("Vazgeç") } }
            )
        }
        if (noteDialogKey != null) {
            AlertDialog(
                onDismissRequest = { noteDialogKey = null },
                title = { Text("Ayet notu") },
                text = {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        label = { Text("Kişisel notun") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val key = noteDialogKey
                        if (key != null) {
                            if (noteDraft.isBlank()) prefs.edit().remove("note_" + key).apply()
                            else prefs.edit().putString("note_" + key, noteDraft.trim()).apply()
                        }
                        noteDialogKey = null
                    }) { Text("Kaydet") }
                },
                dismissButton = {
                    TextButton(onClick = { noteDialogKey = null }) { Text("Vazgeç") }
                }
            )
        }
        Text(
            "Arapça: Tanzil Project, Uthmani 1.1 • Türkçe anlam: Rowwad Tercüme Merkezi, QuranEnc v1.0.4 • Ayet sesleri: EveryAyah.com. Ses akışı internet ister; indirilen meal sureleri çevrimdışı açılır.",
            color = quranMuted, fontSize = 9.sp,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            textAlign = TextAlign.Center
        )
    }
}
