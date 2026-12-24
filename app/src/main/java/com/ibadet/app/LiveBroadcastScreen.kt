package com.ibadet.app

import android.Manifest
import android.content.Context
import android.content.ContentValues
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.media.MediaRecorder
import android.graphics.Color
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
    var notes by remember { mutableStateOf<List<String>>(prefs.getStringSet("notes", emptySet())?.toList()?.sortedDescending() ?: emptyList()) }
    var recordings by remember { mutableStateOf<List<String>>(prefs.getStringSet("recordings", emptySet())?.toList()?.sortedDescending() ?: emptyList()) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingUri by remember { mutableStateOf<Uri?>(null) }
    var recordingDescriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var recordingDisplayName by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Canlı yayın hazır.") }
    var webViewGeneration by remember { mutableStateOf(0) }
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
        var pendingUri: Uri? = null
        var pendingDescriptor: ParcelFileDescriptor? = null
        var pendingRecorder: MediaRecorder? = null
        try {
            val displayName = "IBADET_Canli_Mikrofon_" + System.currentTimeMillis() + ".m4a"
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/IBADET")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            pendingUri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Telefonun medya alanında kayıt oluşturulamadı.")
            pendingDescriptor = context.contentResolver.openFileDescriptor(pendingUri, "w")
                ?: throw IllegalStateException("Kayıt dosyası açılamadı.")
            pendingRecorder = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
            pendingRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            pendingRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            pendingRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            pendingRecorder.setAudioEncodingBitRate(128000)
            pendingRecorder.setAudioSamplingRate(44100)
            pendingRecorder.setOutputFile(pendingDescriptor.fileDescriptor)
            pendingRecorder.prepare()
            pendingRecorder.start()
            recorder = pendingRecorder
            recordingUri = pendingUri
            recordingDescriptor = pendingDescriptor
            recordingDisplayName = displayName
            isRecording = true
            status = "Mikrofon kaydı Music/IBADET klasörüne ve İBADET kayıt listesine kaydedilecek. Bu kayıt yayın sesini doğrudan almaz."
        } catch (error: Exception) {
            try { pendingRecorder?.reset() } catch (_: Exception) {}
            try { pendingRecorder?.release() } catch (_: Exception) {}
            try { pendingDescriptor?.close() } catch (_: Exception) {}
            pendingUri?.let { context.contentResolver.delete(it, null, null) }
            recorder = null
            recordingDescriptor = null
            recordingUri = null
            recordingDisplayName = null
            isRecording = false
            status = "Mikrofon kaydı başlatılamadı: " + (error.localizedMessage ?: "kayıt hatası")
        }
    }

    fun stopVoiceRecording() {
        val active = recorder
        val uri = recordingUri
        val descriptor = recordingDescriptor
        val displayName = recordingDisplayName
        var completed = false
        try {
            active?.stop()
            descriptor?.close()
            if (uri != null) {
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    val values = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                    context.contentResolver.update(uri, values, null, null)
                }
                val updated = (recordings + ((displayName ?: "Ses kaydı") + "|" + uri.toString())).takeLast(200)
                recordings = updated.sortedDescending()
                prefs.edit().putStringSet("recordings", updated.toSet()).apply()
                status = "Ses kaydı telefonun Music/IBADET klasörüne kaydedildi."
                completed = true
            }
        } catch (_: Exception) {
            status = "Kayıt tamamlanamadı."
        } finally {
            if (!completed && uri != null) context.contentResolver.delete(uri, null, null)
            active?.release()
            descriptor?.close()
            recorder = null
            recordingUri = null
            recordingDescriptor = null
            recordingDisplayName = null
            isRecording = false
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording() else status = "Ses kaydı için mikrofon izni gerekli."
    }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.stop() } catch (_: Exception) { recordingUri?.let { context.contentResolver.delete(it, null, null) } }
            recorder?.release()
            recordingDescriptor?.close()
            recorder = null
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Geri") }
            Spacer(Modifier.weight(1f))
            Text(PersonalizationStore.label(context,"Canlı Yayın","CANLI YAYIN"), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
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
                key(webViewGeneration) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(240.dp)
                            .background(androidx.compose.ui.graphics.Color.Black, RoundedCornerShape(12.dp))
                            .testTag("live-broadcast-webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(Color.BLACK)
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadsImagesAutomatically = true
                                    blockNetworkImage = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    safeBrowsingEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = true
                                    javaScriptCanOpenWindowsAutomatically = false
                                    setSupportMultipleWindows(false)
                                }
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                webChromeClient = object : WebChromeClient() {
                                    override fun onPermissionRequest(request: PermissionRequest) {
                                        request.deny()
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        status = "Yayın sayfası yükleniyor…"
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        status = "Yayın sayfası yüklendi. Görüntü ve sesi başlatmak için oynat düğmesine dokun."
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            status = "Yayın sayfası yüklenemedi: ${error?.description ?: "Ağ hatası"}"
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: android.webkit.WebResourceResponse?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            status = "Yayın sunucusu HTTP ${errorResponse?.statusCode ?: "?"} yanıtı verdi."
                                        }
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: android.webkit.RenderProcessGoneDetail?
                                    ): Boolean {
                                        status = "Yayın oynatıcısı beklenmedik şekilde kapandı; yeniden açılıyor…"
                                        webViewGeneration += 1
                                        return true
                                    }
                                }
                                loadUrl(selectedUrl)
                            }
                        },
                        update = { view ->
                            if (view.url != selectedUrl) {
                                status = "Seçilen yayın açılıyor…"
                                view.stopLoading()
                                view.loadUrl(selectedUrl)
                            }
                        },
                        onRelease = { view ->
                            view.stopLoading()
                            view.onPause()
                            view.removeAllViews()
                            view.destroy()
                        }
                    )
                }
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
                Text("MİKROFON KAYDI", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Bu bölüm yalnızca mikrofonu kaydeder; canlı yayının kendi sesini doğrudan kaydetmez. Dosya Music/IBADET klasörüne ve İBADET içindeki kayıt listesine eklenir.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (isRecording) stopVoiceRecording()
                    else if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startVoiceRecording()
                    else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)) {
                    Text(if (isRecording) "KAYDI DURDUR VE KAYDET" else "SESLİ KAYDI BAŞLAT")
                }
                if (recordings.isNotEmpty()) {
                    Text("KAYITLI SES DOSYALARI", style = MaterialTheme.typography.labelLarge)
                    recordings.take(10).forEach { entry ->
                        val parts = entry.split("|", limit = 2)
                        Text(parts.first(), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Text("Canlı görüntü kaydı (video + yayın sesi) Android ekran yakalama izni gerektirir. Yayın kaynağı ses yakalamaya izin vermeyebilir; bu nedenle video kaydı henüz etkin değil.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
