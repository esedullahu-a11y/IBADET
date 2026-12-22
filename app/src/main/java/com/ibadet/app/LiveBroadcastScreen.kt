package com.ibadet.app

import android.Manifest
import android.content.Context
import android.media.MediaRecorder
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LiveAccess(val title: String, val description: String, val url: String)

@Composable
fun LiveBroadcastScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("ibadet_live", Context.MODE_PRIVATE) }
    var city by remember { mutableStateOf("MEKKE") }
    var selectedUrl by remember { mutableStateOf("https://www.youtube.com/embed/live_stream?channel=UCos52azQNBgW63_9uDJoPDA") }
    var noteText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(prefs.getStringSet("notes", emptySet())?.toList()?.sortedDescending() ?: emptyList()) }
    var recordings by remember { mutableStateOf(prefs.getStringSet("recordings", emptySet())?.toList()?.sortedDescending() ?: emptyList()) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Canlı yayın hazır.") }
    val mekkeUrl = "https://www.youtube.com/embed/live_stream?channel=UCos52azQNBgW63_9uDJoPDA"
    val medineUrl = "https://www.youtube.com/embed/live_stream?channel=UCROKYPep-UuODNwyipe6JMw"
    val accesses = if (city == "MEKKE") listOf(
        LiveAccess("RESMÎ YOUTUBE", "Suudi Kur’an TV canlı yayını", mekkeUrl),
        LiveAccess("RESMÎ ALOULA", "Aynı resmî yayına alternatif erişim", "https://www.aloula.sa/ar/live/qurantv"),
        LiveAccess("ALTERNATİF OYNATICI", "Haremeyn yayın sayfası", "https://haramain.com/haramain-live/")
    ) else listOf(
        LiveAccess("RESMÎ YOUTUBE", "Suudi Sünnet TV canlı yayını", medineUrl),
        LiveAccess("RESMÎ ALOULA", "Aynı resmî yayına alternatif erişim", "https://www.aloula.sa/ar/live/sunnatvsa"),
        LiveAccess("ALTERNATİF OYNATICI", "Haremeyn yayın sayfası", "https://haramain.com/haramain-live/")
    )

    fun saveNote() {
        val clean = noteText.trim()
        if (clean.isEmpty()) return
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("tr", "TR")).format(Date())
        val updated = (notes + "$stamp|$clean").takeLast(200)
        notes = updated.sortedDescending()
        prefs.edit().putStringSet("notes", updated.toSet()).apply()
        noteText = ""
        status = "Not kaydedildi."
    }

    fun startVoiceRecording() {
        try {
            val file = File(context.filesDir, "canli_ses_" + System.currentTimeMillis() + ".m4a")
            val active = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
            active.setAudioSource(MediaRecorder.AudioSource.MIC)
            active.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            active.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            active.setAudioEncodingBitRate(128000)
            active.setAudioSamplingRate(44100)
            active.setOutputFile(file.absolutePath)
            active.prepare()
            active.start()
            recorder = active
            recordingFile = file
            isRecording = true
            status = "Ses kaydı sürüyor. Canlı yayın oynatılmaya devam eder."
        } catch (error: Exception) {
            try { recorder?.reset(); recorder?.release() } catch (_: Exception) {}
            recorder = null
            recordingFile = null
            isRecording = false
            status = "Ses kaydı başlatılamadı: " + (error.localizedMessage ?: "mikrofon hatası")
        }
    }

    fun stopVoiceRecording() {
        val active = recorder
        val file = recordingFile
        try {
            active?.stop()
            if (file != null && file.exists() && file.length() > 0L) {
                val updated = (recordings + file.name).takeLast(200)
                recordings = updated.sortedDescending()
                prefs.edit().putStringSet("recordings", updated.toSet()).apply()
                status = "Ses kaydı kaydedildi."
            }
        } catch (_: Exception) {
            file?.delete()
            status = "Kayıt tamamlanamadı; boş veya kesilmiş dosya silindi."
        } finally {
            active?.release()
            recorder = null
            recordingFile = null
            isRecording = false
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording() else status = "Ses kaydı için mikrofon izni gerekli."
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.stop() } catch (_: Exception) { recordingFile?.delete() }
            recorder?.release()
            recorder = null
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Geri") }
            Spacer(Modifier.weight(1f))
            Text("CANLI YAYIN", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text("Mekke ve Medine yayınlarını ayrı ayrı izle.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("MEKKE", "MEDİNE").forEach { item ->
                FilterChip(selected = city == item, onClick = {
                    city = item
                    selectedUrl = if (item == "MEKKE") mekkeUrl else medineUrl
                }, label = { Text(if (item == "MEKKE") "MEKKE CANLI YAYINI" else "MEDİNE CANLI YAYINI") })
            }
        }
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(220.dp).background(androidx.compose.ui.graphics.Color.Black, RoundedCornerShape(12.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
                            webViewClient = WebViewClient()
                            loadUrl(selectedUrl)
                        }
                    },
                    update = { view -> if (view.url != selectedUrl) view.loadUrl(selectedUrl) }
                )
                Text("YAYIN SEÇİMİ", style = MaterialTheme.typography.titleSmall)
                accesses.forEach { access ->
                    OutlinedButton(onClick = { selectedUrl = access.url }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(access.title, style = MaterialTheme.typography.labelLarge)
                            Text(access.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text("Üç seçenek aynı şehirdeki yayına farklı erişim yollarıdır; üç bağımsız kamera olduğu doğrulanmamıştır.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("NOT AL", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = noteText, onValueChange = { noteText = it }, modifier = Modifier.fillMaxWidth(), minLines = 3, label = { Text("Canlı yayını izlerken notun…") })
                Button(onClick = ::saveNote, enabled = noteText.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("NOTU KAYDET") }
                if (notes.isNotEmpty()) {
                    Text("KAYITLI NOTLAR", style = MaterialTheme.typography.labelLarge)
                    notes.take(10).forEach { Text(it.replaceFirst("|", " • "), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SESLİ KAYIT", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Mikrofon kaydı, canlı yayını kapatmadan ayrı bir ses dosyası olarak saklanır.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (isRecording) stopVoiceRecording()
                    else if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startVoiceRecording()
                    else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)) {
                    Text(if (isRecording) "KAYDI DURDUR VE KAYDET" else "SESLİ KAYDI BAŞLAT")
                }
                if (recordings.isNotEmpty()) {
                    Text("KAYITLI SES DOSYALARI", style = MaterialTheme.typography.labelLarge)
                    recordings.take(10).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Text("Canlı görüntü kaydı (video + yayın sesi) Android ekran yakalama izni gerektirir. Yayın kaynağı ses yakalamaya izin vermeyebilir; bu nedenle video kaydı henüz etkin değil.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
