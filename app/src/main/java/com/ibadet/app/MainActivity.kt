package com.ibadet.app

import com.batoulapps.adhan2.Madhab

import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.graphics.BitmapFactory
import android.widget.Toast
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.Handler
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import android.view.View
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Emerald = Color(0xFF087F68)
private val Ink = Color(0xFF173B35)
private val Muted = Color(0xFF71847E)
private val trackingSections = listOf(
    "Namazlarım" to "Farz, sünnet ve nafile namaz takibi",
    "Oruçlarım" to "Oruç günlerini ve hedeflerini takip et",
    "Zikirlerim" to "Zikir sayaçları ve kişisel hedefler",
    "Hatimlerim" to "Kur’an hatimlerini sayfa sayfa takip et"
)

private data class AppTheme(
    val id: String,
    val title: String,
    val description: String,
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val surface: Color,
    val onSurface: Color
)

private val appThemes = listOf(
    AppTheme("emerald", "Zümrüt", "Klasik yeşil ve beyaz", Color(0xFF087F68), Color(0xFF39A995), Color(0xFFF5F9F7), Color.White, Color(0xFF173B35)),
    AppTheme("mint", "Nane", "Yumuşak mint ve beyaz", Color(0xFF318878), Color(0xFF75BDAE), Color(0xFFF1F8F6), Color.White, Color(0xFF24443E)),
    AppTheme("night", "Gece mavisi", "Lacivert ve mavi tonları", Color(0xFF315C91), Color(0xFF6D9BCB), Color(0xFF101B2A), Color(0xFF1B2A3D), Color(0xFFEAF1FA)),
    AppTheme("purple", "Ametist", "Mor ve açık lila", Color(0xFF7651A6), Color(0xFFA78BCB), Color(0xFFF7F4FA), Color.White, Color(0xFF352746)),
    AppTheme("gold", "Siyah ve altın", "Siyah zemin ve altın vurgular", Color(0xFFB38A36), Color(0xFFD4B56B), Color(0xFF171717), Color(0xFF242424), Color(0xFFF5F0E4)),
    AppTheme("ocean", "Okyanus", "Turkuaz ve derin mavi", Color(0xFF087F91), Color(0xFF4DB7C2), Color(0xFFF1F8F9), Color.White, Color(0xFF173B42))
)

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_SECTION = "com.ibadet.app.extra.OPEN_SECTION"
        const val EXTRA_OPEN_ITEM = "com.ibadet.app.extra.OPEN_ITEM"
    }

    private var hadLocationPermission: Boolean? = null

    override fun onResume() {
        super.onResume()
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val previousPermission = hadLocationPermission
        hadLocationPermission = hasLocationPermission
        PrayerAlarmScheduler.schedule(this)
        PrayerWidgetProvider.refreshAll(this)
        // Recreate the dashboard if Android settings changed location access
        // while the activity was in the background, so cached times disappear.
        if (previousPermission != null && previousPermission != hasLocationPermission) {
            recreate()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Widget PendingIntents use CLEAR_TOP. Recreate so a running app
        // consumes the newest section/action intent and reloads the pending queue.
        setIntent(intent)
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val preferences = remember {
                getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
            }
            var themeId by remember {
                mutableStateOf(preferences.getString("theme_id", "emerald") ?: "emerald")
            }
            var textScale by remember { mutableFloatStateOf(preferences.getFloat("text_scale", 1.0f).coerceIn(0.8f, 1.5f)) }
            var imageScale by remember { mutableFloatStateOf(preferences.getFloat("image_scale", 1.0f).coerceIn(0.85f, 1.3f)) }
            val baseDensity = LocalDensity.current
            val scaledDensity = Density(baseDensity.density * imageScale * 0.90f, baseDensity.fontScale * textScale)
            val palette = appThemes.firstOrNull { it.id == themeId } ?: appThemes.first()
            SideEffect {
                window.statusBarColor = palette.background.toArgb()
                window.navigationBarColor = palette.background.toArgb()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                val useDarkSystemIcons = palette.background.luminance() > 0.5f
                window.decorView.systemUiVisibility = if (useDarkSystemIcons) {
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                } else {
                    0
                }
            }
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MaterialTheme(colorScheme = lightColorScheme(
                    primary = palette.primary,
                    secondary = palette.secondary,
                    background = palette.background,
                    surface = palette.surface,
                    onSurface = palette.onSurface
                )) {
                    Surface(
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        color = palette.background
                    ) {
                        IbadetApp(
                            applicationContext,
                            themeId,
                            textScale = textScale,
                            imageScale = imageScale,
                            onTextScaleChange = {
                                textScale = it.coerceIn(0.8f, 1.5f)
                                preferences.edit().putFloat("text_scale", textScale).apply()
                                PrayerWidgetProvider.refreshAll(applicationContext)
                            },
                            onImageScaleChange = {
                                imageScale = it.coerceIn(0.85f, 1.3f)
                                preferences.edit().putFloat("image_scale", imageScale).apply()
                                PrayerWidgetProvider.refreshAll(applicationContext)
                            },
                            onThemeChange = {
                                themeId = it
                                preferences.edit().putString("theme_id", it).apply()
                                PrayerWidgetProvider.refreshAll(applicationContext)
                                AllahDhikrWidgetProvider.refreshAll(applicationContext)
                            },
                            initialSection = intent.getStringExtra(EXTRA_OPEN_SECTION),
                            initialItem = intent.getStringExtra(EXTRA_OPEN_ITEM)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IbadetApp(context: Context, themeId: String, textScale: Float, imageScale: Float, onTextScaleChange: (Float) -> Unit, onImageScaleChange: (Float) -> Unit, onThemeChange: (String) -> Unit, initialSection: String? = null, initialItem: String? = null) {
    var selectedSection by remember { mutableStateOf(initialSection ?: WidgetActionStore.pending(context).firstOrNull()?.section) }
    var page by remember { mutableIntStateOf(0) }
    var lastHomeBackPress by remember { mutableLongStateOf(0L) }
    val screenStateHolder = rememberSaveableStateHolder()

    BackHandler {
        if (selectedSection != null) {
            selectedSection = null
        } else {
            val now = System.currentTimeMillis()
            if (now - lastHomeBackPress <= 2_000L) {
                (context as? android.app.Activity)?.finish()
            } else {
                lastHomeBackPress = now
                Toast.makeText(context, "Çıkmak için geri tuşuna tekrar bas.", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val preferences = remember { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    var completed by remember { mutableStateOf(preferences.getStringSet("completed", emptySet())?.toSet() ?: emptySet()) }
    var pendingWidgetActions by remember { mutableStateOf(WidgetActionStore.pending(context)) }
    var widgetActionHistory by remember { mutableStateOf(WidgetActionStore.history(context)) }

    fun refreshWidgetActionLists() {
        pendingWidgetActions = WidgetActionStore.pending(context)
        widgetActionHistory = WidgetActionStore.history(context)
    }

    fun isDone(section: String, number: Int) = "$section:$number" in completed
    fun toggle(section: String, number: Int) {
        val key = "$section:$number"
        val beforeCount = completed.count { it.startsWith("$section:") }
        val updated = completed.toMutableSet()
        if (key in updated) updated.remove(key) else updated.add(key)
        val afterCount = updated.count { it.startsWith("$section:") }
        completed = updated
        preferences.edit().putStringSet("completed", updated.toSet()).apply()
        val historyPrefs = context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE)
        val history = historyPrefs.getStringSet("entries", emptySet())?.toMutableSet() ?: mutableSetOf()
        val action = if (key in updated) "Tamamlandı" else "İşaret kaldırıldı"
        history.add("${System.currentTimeMillis()}|$section • $number • $action")
        historyPrefs.edit().putStringSet("entries", history.toSet()).apply()
        CounterHistoryStore.recordChange(
            context, section, "Genel", beforeCount, afterCount, source = "APP",
            movement = if (key in updated) 1 else -1
        )
        AllahDhikrWidgetProvider.refreshAll(context)
    }

    fun applyWidgetAction(action: PendingWidgetAction) {
        if (applyApprovedWidgetCounterAction(context, action)) return
        if (applyApprovedWidgetTrackingAction(context, action)) {
            completed = preferences.getStringSet("completed", emptySet())?.toSet() ?: emptySet()
            return
        }
        if (WidgetActionStore.action(context, action.id)?.decision != "BEKLIYOR") return
    }

    fun undoWidgetAction(action: PendingWidgetAction): Boolean {
        if (WidgetActionStore.action(context, action.id)?.let { it.decision == "ONAYLANDI" && it.applied } != true) return false
        val values = WidgetActionStore.rollback(context, action.id) ?: return false
        if (action.operation.startsWith("RAMADAN_")) {
            val rawDay = WidgetActionStore.recordKey(context, action.id).removePrefix("day:")
            val day = rawDay.toIntOrNull() ?: return false
            val ramadanPrefs = context.getSharedPreferences("ibadet_feature_Ramazanlarım", Context.MODE_PRIVATE)
            val days = ramadanPrefs.getStringSet("days", emptySet())?.toMutableSet() ?: mutableSetOf()
            val beforeCount = days.size
            val wasPresent = values.first == "PRESENT"
            val expectedPresent = values.second == "PRESENT"
            val currentPresent = day.toString() in days
            val restoredPresence = widgetTrackValueAfterUndo(currentPresent, wasPresent, expectedPresent) ?: return false
            if (restoredPresence) days.add(day.toString()) else days.remove(day.toString())
            ramadanPrefs.edit().putStringSet("days", days.toSet()).commit()
            val afterCount = days.size
            CounterHistoryStore.recordChange(
                context, "Ramazanlarım", "Genel", beforeCount, afterCount, source = "UNDO",
                movement = if (restoredPresence) 1 else -1
            )
        } else if (action.operation.startsWith("ZIKIR_")) {
            val zikirPrefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
            val key = "dhikr_" + action.item
            val current = zikirPrefs.getInt(key, ALLAH_DHIKR_BASELINE)
            val expectedAfter = values.second.toIntOrNull()
            val before = values.first.toIntOrNull() ?: return false
            val after = expectedAfter ?: return false
            val restored = widgetCounterValueAfterUndo(current, before, after, action.operation)
            zikirPrefs.edit().putInt(key, restored).apply()
            CounterHistoryStore.recordChange(context, "Zikirlerim", action.item, current, restored, source = "UNDO")
        } else if (action.operation.startsWith("COUNTER_")) {
            val counterPrefs = context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", Context.MODE_PRIVATE)
            val key = "counter_" + action.item
            val current = counterPrefs.getInt(key, 0)
            val expectedAfter = values.second.toIntOrNull()
            val before = values.first.toIntOrNull() ?: return false
            val after = expectedAfter ?: return false
            val restored = widgetCounterValueAfterUndo(current, before, after, action.operation)
            counterPrefs.edit().putInt(key, restored).apply()
            CounterHistoryStore.recordChange(context, "Farz Namazlarımın Tesbihatları", action.item, current, restored, source = "UNDO")
        } else if (action.operation.startsWith("TRACK_")) {
            val recordKey = WidgetActionStore.recordKey(context, action.id)
            if (recordKey.isBlank()) return false
            val updated = preferences.getStringSet("completed", emptySet())?.toMutableSet() ?: mutableSetOf()
            val sectionKey = recordKey.substringBeforeLast(":")
            val beforeTrackCount = updated.count { it.startsWith("$sectionKey:") }
            val beforePresent = values.first == "PRESENT"
            val afterPresent = values.second == "PRESENT"
            val currentPresent = recordKey in updated
            val restoredPresence = widgetTrackValueAfterUndo(currentPresent, beforePresent, afterPresent)
            if (restoredPresence == null) {
                Toast.makeText(context, "Bu kayıt sonradan değiştirildi. Başka bir işlemin üzerine yazmamak için geri alma uygulanmadı.", Toast.LENGTH_LONG).show()
                return false
            }
            if (restoredPresence) updated.add(recordKey) else updated.remove(recordKey)
            preferences.edit().putStringSet("completed", updated.toSet()).apply()
            completed = updated
            val afterTrackCount = updated.count { it.startsWith("$sectionKey:") }
            CounterHistoryStore.recordChange(
                context, sectionKey, "Genel", beforeTrackCount, afterTrackCount, source = "UNDO",
                movement = if (restoredPresence) 1 else -1
            )
        }
        WidgetActionStore.decide(context, action.id, "GERI_ALINDI")
        AllahDhikrWidgetProvider.refreshAll(context)
        return true
    }

    screenStateHolder.SaveableStateProvider(if (pendingWidgetActions.isNotEmpty()) "__widget_pending__" else selectedSection ?: "__home__") {
    if (pendingWidgetActions.isNotEmpty()) {
        WidgetApprovalScreen(
            pending = pendingWidgetActions,
            history = widgetActionHistory,
            onApprove = { action ->
                applyWidgetAction(action)
                refreshWidgetActionLists()
            },
            onReject = { action ->
                if (WidgetActionStore.action(context, action.id)?.decision == "BEKLIYOR") {
                    WidgetActionStore.decide(context, action.id, "REDDEDILDI")
                }
                AllahDhikrWidgetProvider.refreshAll(context)
                refreshWidgetActionLists()
            },
            onUndo = { action ->
                undoWidgetAction(action)
                refreshWidgetActionLists()
            },
            onReopen = { action ->
                WidgetActionStore.reopen(context, action.id)
                AllahDhikrWidgetProvider.refreshAll(context)
                refreshWidgetActionLists()
            },
            onBack = { selectedSection = null }
        )
    } else when {
        selectedSection == "Widget İşlem Geçmişi" -> WidgetApprovalScreen(
            pending = emptyList(),
            history = widgetActionHistory,
            onApprove = {},
            onReject = {},
            onUndo = { action ->
                undoWidgetAction(action)
                refreshWidgetActionLists()
            },
            onReopen = { action ->
                WidgetActionStore.reopen(context, action.id)
                refreshWidgetActionLists()
            },
            onBack = { selectedSection = null }
        )
        selectedSection == null -> HomeScreen(context) { selectedSection = it; page = 0 }
        selectedSection == "Kur’an-ı Kerim" -> QuranReaderScreen(context) { selectedSection = null }
        selectedSection == "Peygamberlerimiz" -> ProphetsScreen { selectedSection = null }
        selectedSection == "Allah" -> AllahNamesScreen(context, initialItem) { selectedSection = null }
        selectedSection == "Canlı Yayın" -> LiveBroadcastScreen { selectedSection = null }
        selectedSection == "Zikirlerim" -> FeatureSectionScreen(context, "Zikirlerim", initialItem = initialItem, onBack = { selectedSection = null })
        selectedSection == "Geçmişlerim" -> FeatureSectionScreen(
            context = context,
            title = "Geçmişlerim",
            onBack = { selectedSection = null },
            onDataChanged = {
                completed = preferences.getStringSet("completed", emptySet())?.toSet() ?: emptySet()
            }
        )
        selectedSection == "Başlık Görünümleri" -> HeadingAppearanceScreen(context) { selectedSection = null }
        selectedSection == "Ayarlarım" -> SettingsScreen(
            context = context,
            themeId = themeId,
            onThemeChange = onThemeChange,
            textScale = textScale,
            imageScale = imageScale,
            onTextScaleChange = onTextScaleChange,
            onImageScaleChange = onImageScaleChange,
            onBack = { selectedSection = null }
        )
        selectedSection in trackingSections.map { it.first } -> TrackingScreen(
            context = context,
            title = selectedSection!!,
            page = page,
            initialItem = initialItem,
            completedCount = completed.count { it.startsWith("${selectedSection!!}:") || (selectedSection == "Namazlarım" && it.startsWith("Namazlarım •")) },
            pageCompletedCount = (page * 30 + 1..minOf(page * 30 + 30, 100)).count { isDone(selectedSection!!, it) },
            isDone = { section, number -> isDone(section, number) },
            onToggle = { section, number -> toggle(section, number) },
            onPageChange = { page = it },
            onBack = { selectedSection = null }
        )
        else -> FeatureSectionScreen(context, selectedSection!!, onBack = { selectedSection = null })
    }
    }
}

@Composable
private fun HomeScreen(context: Context, onOpen: (String) -> Unit) {
    val sectionCustomizationPrefs = remember(context) { context.getSharedPreferences("ibadet_section_customization", Context.MODE_PRIVATE) }
    val prayerCardPrefs = remember(context) { context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE) }
    var prayerCardShape by remember { mutableStateOf(prayerCardPrefs.getString("prayer_card_shape", "classic") ?: "classic") }
    var prayerCardColor by remember { mutableStateOf(prayerCardPrefs.getString("prayer_card_color", "classic") ?: "classic") }
    var showPrayerCardSettings by remember { mutableStateOf(false) }
    var location by remember(context) {
        mutableStateOf(
            context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE).let { saved ->
                if (saved.contains("lat") && saved.contains("lon")) {
                    Location("saved").apply {
                        latitude = saved.getFloat("lat", 0f).toDouble()
                        longitude = saved.getFloat("lon", 0f).toDouble()
                    }
                } else null
            }
        )
    }
    var locationStatus by remember { mutableStateOf("Namaz vakitleri için konum izni gerekli.") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun clearStoredLocation() {
        location = null
        context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
            .edit().remove("lat").remove("lon").apply()
        PrayerAlarmScheduler.schedule(context)
        PrayerWidgetProvider.refreshAll(context)
    }

    fun loadLocation() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationStatus = "Konum izni verilmedi. Kayıtlı konum kullanılıyor."
            return
        }
        try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = when {
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider == null) {
                locationStatus = "Telefonun konum hizmetini aç."
                return
            }
            val cachedLocation = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                .mapNotNull { name -> runCatching { manager.getLastKnownLocation(name) }.getOrNull() }
                .maxByOrNull { it.time }
            var fallbackListener: LocationListener? = null
            fun applyResolvedLocation(result: Location) {
                location = result
                context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE).edit()
                    .putFloat("lat", result.latitude.toFloat()).putFloat("lon", result.longitude.toFloat()).apply()
                fallbackListener?.let { listener -> runCatching { manager.removeUpdates(listener) } }
                PrayerWidgetProvider.refreshAll(context)
                PrayerAlarmScheduler.schedule(context)
                locationStatus = "Konum hazır"
            }
            fallbackListener = object : LocationListener {
                override fun onLocationChanged(result: Location) = applyResolvedLocation(result)
                override fun onProviderEnabled(providerName: String) {}
                override fun onProviderDisabled(providerName: String) {
                    if (location == null) locationStatus = "Konum sağlayıcısı kapatıldı."
                }
                @Deprecated("Deprecated by Android")
                override fun onStatusChanged(providerName: String?, status: Int, extras: Bundle?) {}
            }
            manager.requestLocationUpdates(provider, 0L, 0f, fallbackListener!!, Looper.getMainLooper())
            if (cachedLocation != null) applyResolvedLocation(cachedLocation)
            locationStatus = if (cachedLocation != null) "Kayıtlı konumla vakitler gösteriliyor; konum güncelleniyor…" else "Konum alınıyor…"
            Handler(Looper.getMainLooper()).postDelayed({
                fallbackListener?.let { listener -> runCatching { manager.removeUpdates(listener) } }
                if (locationStatus.startsWith("Konum alınıyor")) {
                    locationStatus = "Konum alınamadı. Konum iznini ve GPS'i kontrol edip yeniden dene."
                } else if (locationStatus.contains("konum güncelleniyor")) {
                    locationStatus = "Kayıtlı konumla vakitler gösteriliyor."
                }
            }, 15_000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.getCurrentLocation(provider, null, context.mainExecutor) { result ->
                    if (result != null) applyResolvedLocation(result)
                    else if (cachedLocation == null) locationStatus = "Konum alınamadı. Yeniden deneyebilirsin."
                }
            } else {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(provider, object : LocationListener {
                    override fun onLocationChanged(result: Location) {
                        applyResolvedLocation(result)
                    }
                    @Deprecated("Deprecated by Android")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            locationStatus = "Konum izni gerekli."
        } catch (_: Exception) {
            locationStatus = "Konum alınamadı. Konum hizmetini kontrol et."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) loadLocation()
        else {
            locationStatus = "Konum izni verilmedi. Kayıtlı konum varsa kullanılmaya devam edilecek."
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) loadLocation()
    }

    var prayerBase by remember { mutableStateOf<PrayerDashboardState?>(null) }
    LaunchedEffect(location) {
        val currentLocation = location
        if (currentLocation == null) {
            prayerBase = null
        } else {
            while (true) {
                prayerBase = runCatching {
                    PrayerTimeEngine.calculate(
                        currentLocation.latitude,
                        currentLocation.longitude,
                        nowMillis = System.currentTimeMillis(),
                        madhab = if (context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString("madhab", "HANAFI") == "SHAFI") Madhab.SHAFI else Madhab.HANAFI
                    )
                }.getOrNull()
                delay(60_000)
            }
        }
    }
    val prayerState = prayerBase?.copy(nowMillis = nowMillis)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home-sections-list"),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {


        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("VAKİTLER", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Günlük vakit durumun", color = Muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { showPrayerCardSettings = true }) {
                        Text("KART TASARIMI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                prayerState?.let { state ->
                    val scheduleByName = PrayerTimeEngine.dailyDisplayItems(state, nowMillis).associateBy { it.name }
                    val schedule = PrayerScheduleOrder.load(context).mapNotNull { scheduleByName[it] }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("VAKİTLER VE KERAhat VAKİTLERİ".uppercase(), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        schedule.chunked(2).forEachIndexed { rowIndex, rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val cardPalette = when (prayerCardColor) {
                                        "turquoise_white" -> Color(0xFF078C91) to Color(0xFFF4FFFF)
                                        "white_green_blue" -> Color(0xFF237C65) to Color(0xFFF2F8FF)
                                        "turquoise_green" -> Color(0xFF087F78) to Color(0xFFEAF8F3)
                                        else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.surface
                                    }
                                    val accent = if (item.isKerahat) Color(0xFFD32F2F) else cardPalette.first
                                    val timeParts = item.timeText.split("–").map { it.trim() }
                                    val itemIndex = schedule.indexOf(item)
                                    val nextItemStart = schedule.getOrNull(itemIndex + 1)
                                        ?.timeText?.substringBefore("–")?.trim()
                                    val startTime = item.startMillis?.let { PrayerTimeEngine.formatClock(it) }
                                        ?: timeParts.firstOrNull().orEmpty().ifBlank { "—" }
                                    val endTime = item.endMillis?.let { PrayerTimeEngine.formatClock(it) }
                                        ?: timeParts.getOrNull(1).orEmpty().ifBlank { nextItemStart ?: "—" }
                                    Card(
                                        modifier = Modifier.weight(1f).height(154.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (item.isKerahat) Color(0xFFFFEBEE) else cardPalette.second
                                        ),
                                        shape = when (prayerCardShape) {
                                            "square" -> RoundedCornerShape(0.dp)
                                            "micro" -> RoundedCornerShape(5.dp)
                                            "soft" -> RoundedCornerShape(10.dp)
                                            "classic" -> RoundedCornerShape(14.dp)
                                            "round" -> RoundedCornerShape(22.dp)
                                            "extra_round" -> RoundedCornerShape(30.dp)
                                            "capsule" -> RoundedCornerShape(100)
                                            "oval" -> RoundedCornerShape(50)
                                            "cut" -> androidx.compose.foundation.shape.CutCornerShape(14.dp)
                                            "soft_cut" -> androidx.compose.foundation.shape.CutCornerShape(7.dp)
                                            "top_round" -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                                            "bottom_round" -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                                            "top_flat" -> RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                                            "bottom_flat" -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                                            "arch" -> RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                                            "seccade" -> androidx.compose.foundation.shape.GenericShape { size, _ ->
                                                moveTo(0f, size.height)
                                                lineTo(0f, size.height * 0.24f)
                                                quadraticTo(0f, size.height * 0.16f, size.width * 0.18f, size.height * 0.12f)
                                                lineTo(size.width * 0.5f, 0f)
                                                lineTo(size.width * 0.82f, size.height * 0.12f)
                                                quadraticTo(size.width, size.height * 0.16f, size.width, size.height * 0.24f)
                                                lineTo(size.width, size.height)
                                                close()
                                            }
                                            "slanted" -> androidx.compose.foundation.shape.GenericShape { size, _ ->
                                                moveTo(size.width * 0.08f, 0f)
                                                lineTo(size.width, 0f)
                                                lineTo(size.width * 0.92f, size.height)
                                                lineTo(0f, size.height)
                                                close()
                                            }
                                            "hex" -> androidx.compose.foundation.shape.GenericShape { size, _ ->
                                                moveTo(size.width * 0.12f, 0f)
                                                lineTo(size.width * 0.88f, 0f)
                                                lineTo(size.width, size.height * 0.5f)
                                                lineTo(size.width * 0.88f, size.height)
                                                lineTo(size.width * 0.12f, size.height)
                                                lineTo(0f, size.height * 0.5f)
                                                close()
                                            }
                                            else -> RoundedCornerShape(11.dp)
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().height(34.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    PrayerScheduleOrder.displayName(context, item.name),
                                                    color = accent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 12.sp,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text("BAŞLANGIÇ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                                                    Text("SAATİ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                                    Text(startTime, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text("BİTİŞ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                                    Text("SAATİ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                                    Text(endTime, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                                }
                                            }
                                            Spacer(Modifier.weight(1f))
                                            if (item.detailText.isNotBlank()) {
                                                Text(
                                                    item.detailText.lineSequence().firstOrNull().orEmpty(),
                                                    color = accent,
                                                    fontSize = 8.sp,
                                                    lineHeight = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("GEÇEN", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text("KALAN", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                repeat(2 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Text(
                            "Uygulamada üç kerahat aralığının her biri 60 dakika olarak gösterilir; bildirim saatleri bu aralıkların başlangıçlarına göre hesaplanır. Kırmızı kartlarda kalan süre saniye saniye güncellenir. Kabir Nur için sabit saat gösterilmez.",
                            color = Muted, fontSize = 9.sp, lineHeight = 13.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(locationStatus, color = Muted, fontSize = 11.sp)
                        Text("Türkiye hesaplama yöntemi • Cihazda çevrimdışı", color = Muted, fontSize = 9.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) loadLocation()
                            else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                    ) { Text(if (location == null) "Konumu al" else "Yenile", fontSize = 11.sp) }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("İBADET ALANLARIM", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text("BÖLÜMLER", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        items(trackingSections.size) { index ->
            val section = trackingSections[index]
            ConfigurableSectionCard(context, section.first, if (section.first == "Namazlarım") "NAMAZLARIM" else section.first, section.second) { onOpen(section.first) }
        }
        item { ConfigurableSectionCard(context, "Kur’an-ı Kerim", "KUR'AN'I KERİM", "Sureler, ayetler ve kaldığın yer") { onOpen("Kur’an-ı Kerim") } }
        item { ConfigurableSectionCard(context, "Peygamberlerimiz", "Peygamberlerimiz", "Kur’an’da adı geçen peygamberler") { onOpen("Peygamberlerimiz") } }
        item { ConfigurableSectionCard(context, "Allah", "Allah", "Allah’ın güzel isimleri ve zikir sayaçları") { onOpen("Allah") } }
        item { ConfigurableSectionCard(context, "Canlı Yayın", "Canlı Yayın", "Mekke ve Medine canlı yayınları") { onOpen("Canlı Yayın") } }
        item { ConfigurableSectionCard(context, "Notlarım", "Notlarım", "Kişisel notlarını düzenle") { onOpen("Notlarım") } }
        item { ConfigurableSectionCard(context, "Geçmişlerim", "Geçmişlerim", "İşlem ve takip geçmişin") { onOpen("Geçmişlerim") } }
        item { ConfigurableSectionCard(context, "Ramazanlarım", "Ramazanlarım", "Ramazan günlerini ve kayıtlarını takip et") { onOpen("Ramazanlarım") } }
        item { ConfigurableSectionCard(context, "Farz Namazlarımın Tesbihatları", "Farz Namazlarımın Tesbihatları", "Beş vakit namazın tesbihat sayaçları") { onOpen("Farz Namazlarımın Tesbihatları") } }
        item { ConfigurableSectionCard(context, "Takvimim", "Takvimim", "Hicrî ve miladî günler, özel günler") { onOpen("Takvimim") } }
        item { ConfigurableSectionCard(context, "Ayarlarım", "Ayarlarım", "Tema ve uygulama tercihleri") { onOpen("Ayarlarım") } }
        item { ConfigurableSectionCard(context, "Başlık Görünümleri", "Başlık Görünümleri", "Bölüm simgelerini görsel veya yazı olarak kişiselleştir") { onOpen("Başlık Görünümleri") } }
        item { ConfigurableSectionCard(context, "Widget İşlem Geçmişi", "Widget İşlem Geçmişi", "Widget onaylarını, retleri ve geri alınabilir işlemleri görüntüle") { onOpen("Widget İşlem Geçmişi") } }
        item {
            Text(
                "Vakitler konumuna göre hesaplanır. Konum izni verilmeden gerçek vakit gösterilmez.",
                color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
    if (showPrayerCardSettings) {
        val shapeOptions = listOf(
            "classic" to "KLASİK", "square" to "KARE", "micro" to "İNCE KÖŞE",
            "soft" to "YUMUŞAK", "round" to "YUVARLAK", "extra_round" to "GENİŞ YUVARLAK",
            "capsule" to "KAPSÜL", "oval" to "OVAL", "cut" to "KESİK KÖŞE",
            "soft_cut" to "HAFİF KESİK", "top_round" to "ÜST YUVARLAK", "bottom_round" to "ALT YUVARLAK",
            "arch" to "KEMERLİ", "seccade" to "SECCADE"
        )
        val colorOptions = listOf(
            "turquoise_white" to ("TURKUAZ + BEYAZ" to (Color(0xFF078C91) to Color(0xFFF4FFFF))),
            "white_green_blue" to ("BEYAZ + YEŞİL + MAVİ" to (Color(0xFF237C65) to Color(0xFFF2F8FF))),
            "turquoise_green" to ("TURKUAZ + YEŞİL" to (Color(0xFF087F78) to Color(0xFFEAF8F3)))
        )
        AlertDialog(
            onDismissRequest = { showPrayerCardSettings = false },
            title = { Text("VAKİT KARTI GÖRÜNÜMÜ", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("VAKİT KARTLARIN TASARIMI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    shapeOptions.chunked(7).forEach { rowOptions ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowOptions.forEach { (key, label) ->
                                Card(
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable {
                                        prayerCardShape = key
                                        prayerCardPrefs.edit().putString("prayer_card_shape", key).apply()
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (prayerCardShape == key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(label, fontWeight = if (prayerCardShape == key) FontWeight.Bold else FontWeight.Medium, fontSize = 10.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            repeat(7 - rowOptions.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Divider()
                    Text("VAKİT KARTLARIN RENKLERİ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    colorOptions.chunked(3).forEach { rowOptions ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowOptions.forEach { (key, data) ->
                                val (label, colors) = data
                                val (accent, background) = colors
                                Card(
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable {
                                        prayerCardColor = key
                                        prayerCardPrefs.edit().putString("prayer_card_color", key).apply()
                                        PrayerWidgetProvider.refreshAll(context)
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (prayerCardColor == key) background else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.fillMaxWidth(0.55f).height(5.dp).background(accent, RoundedCornerShape(50)))
                                        Text(label, fontWeight = if (prayerCardColor == key) FontWeight.Bold else FontWeight.Medium, fontSize = 10.sp, textAlign = TextAlign.Center, color = if (prayerCardColor == key) accent else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                            if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrayerCardSettings = false }) { Text("TAMAM") }
            }
        )
    }
}

@Composable
private fun ConfigurableSectionCard(
    context: Context,
    sectionId: String,
    defaultTitle: String,
    defaultSubtitle: String,
    onClick: () -> Unit
) {
    val prefs = remember(context) { context.getSharedPreferences("ibadet_section_customization", Context.MODE_PRIVATE) }
    val visible = prefs.getBoolean("visible_$sectionId", true)
    if (visible) {
        val title = prefs.getString("title_$sectionId", defaultTitle) ?: defaultTitle
        val subtitle = prefs.getString("content_$sectionId", "")?.takeIf { it.isNotBlank() } ?: defaultSubtitle
        SectionCard(title, subtitle, onClick, sectionId)
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, onClick: () -> Unit, sectionId: String = title) {
    val symbol = when (sectionId) {
        "Namazlarım" -> "۞"
        "Oruçlarım" -> "☾"
        "Zikirlerim" -> "ت"
        "Hatimlerim" -> "۝"
        "Kur’an-ı Kerim" -> "ق"
        "Peygamberlerimiz" -> "✧"
        "Allah" -> "ALLAH"
        "Canlı Yayın" -> "▶"
        "Notlarım" -> "✎"
        "Geçmişlerim" -> "↶"
        "Ramazanlarım" -> "☪"
        "Farz Namazlarımın Tesbihatları" -> "ت"
        "Takvimim" -> "▦"
        "Ayarlarım" -> "⚙"
        else -> "•"
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("section-$sectionId"),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                HeadingAppearanceIcon(title, symbol)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 25.sp, fontWeight = FontWeight.Light)
        }
    }
}

@Composable
private fun HeadingAppearanceIcon(title: String, defaultSymbol: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("ibadet_heading_appearance", Context.MODE_PRIVATE) }
    val mode = prefs.getString("mode_$title", "default") ?: "default"
    val customText = prefs.getString("text_$title", "") ?: ""
    val imageUri = prefs.getString("image_$title", null)
    when (mode) {
        "text" -> Text(customText.ifBlank { title.take(5).uppercase(Locale("tr", "TR")) }, color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        "image" -> {
            val bitmap = remember(imageUri) {
                imageUri?.let { value ->
                    runCatching {
                        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                        context.contentResolver.openInputStream(android.net.Uri.parse(value))?.use {
                            BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            if (bitmap != null) Image(bitmap = bitmap, contentDescription = title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(defaultSymbol, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        else -> Text(defaultSymbol, color = MaterialTheme.colorScheme.primary, fontSize = if (title == "Allah") 12.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun HeadingAppearanceScreen(context: Context, onBack: () -> Unit) {
    val prefs = remember(context) { context.getSharedPreferences("ibadet_heading_appearance", Context.MODE_PRIVATE) }
    val headings = listOf("Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim", "Kur’an-ı Kerim", "Peygamberlerimiz", "Allah", "Canlı Yayın", "Notlarım", "Geçmişlerim", "Ramazanlarım", "Farz Namazlarımın Tesbihatları", "Takvimim", "Ayarlarım")
    var selected by remember { mutableStateOf(headings.first()) }
    var mode by remember(selected) { mutableStateOf(prefs.getString("mode_$selected", "default") ?: "default") }
    var label by remember(selected) { mutableStateOf(prefs.getString("text_$selected", "") ?: "") }
    var imageUri by remember(selected) { mutableStateOf(prefs.getString("image_$selected", null)) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            imageUri = uri.toString()
            mode = "image"
            prefs.edit().putString("image_$selected", imageUri).putString("mode_$selected", mode).apply()
        }
    }
    fun saveMode(value: String) { mode = value; prefs.edit().putString("mode_$selected", value).apply() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text("Başlık Görünümleri", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Text("Her bölümün solundaki alanı ayrı ayrı görsel veya yazı olarak düzenleyebilirsin. Bölüm adı sağda değişmeden kalır.", color = Muted, fontSize = 12.sp)
        }
        item {
            Text("BÖLÜM SEÇ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            var expanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selected) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    headings.forEach { heading -> DropdownMenuItem(text = { Text(heading) }, onClick = { selected = heading; expanded = false }) }
                }
            }
        }
        item {
            Text("SOL TARAFTAKİ GÖRÜNÜM", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            listOf("default" to "Varsayılan simge", "image" to "Görsel kullan", "text" to "Yalnızca yazı").forEach { (value, title) ->
                Row(Modifier.fillMaxWidth().clickable { saveMode(value) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == value, onClick = { saveMode(value) })
                    Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                }
            }
        }
        item {
            if (mode == "image") {
                OutlinedButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text(if (imageUri == null) "Telefondan görsel seç" else "Görseli değiştir") }
                Text("Seçtiğin görsel yalnızca bu başlığın solundaki simge alanında gösterilir.", color = Muted, fontSize = 11.sp)
            } else if (mode == "text") {
                OutlinedTextField(value = label, onValueChange = { label = it.take(12); prefs.edit().putString("text_$selected", label).apply() }, label = { Text("Gösterilecek kısa yazı") }, placeholder = { Text("Örn. VAKİT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    prefs.edit().remove("mode_$selected").remove("text_$selected").remove("image_$selected").apply()
                    mode = "default"; label = ""; imageUri = null
                }, modifier = Modifier.weight(1f)) { Text("Varsayılana dön") }
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Tamam") }
            }
        }
    }
}

@Composable
private fun SettingsScreen(context: Context, themeId: String, onThemeChange: (String) -> Unit, textScale: Float, imageScale: Float, onTextScaleChange: (Float) -> Unit, onImageScaleChange: (Float) -> Unit, onBack: () -> Unit) {
    val appPreferences = remember {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
    }
    var gridSize by remember {
        mutableStateOf(appPreferences.getString("grid_size", "large") ?: "large")
    }
    var gridColumns by remember { mutableIntStateOf(appPreferences.getInt("grid_columns", 5).coerceIn(3, 5)) }
    var mushafEdition by remember {
        mutableStateOf(MushafEdition.fromStorage(appPreferences.getString("mushaf_edition", "TURKEY")))
    }
    var mushafMenuExpanded by remember { mutableStateOf(false) }
    val sectionCustomizationPrefs = remember {
        context.getSharedPreferences("ibadet_section_customization", Context.MODE_PRIVATE)
    }
    val managedSections = listOf(
        "Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim", "Kur’an-ı Kerim",
        "Peygamberlerimiz", "Allah", "Canlı Yayın", "Notlarım", "Geçmişlerim",
        "Ramazanlarım", "Farz Namazlarımın Tesbihatları", "Takvimim", "Ayarlarım",
        "Başlık Görünümleri", "Widget İşlem Geçmişi"
    )
    var managedSection by remember { mutableStateOf(managedSections.first()) }
    var managedTabName by remember(managedSection) {
        mutableStateOf(sectionCustomizationPrefs.getString("title_$managedSection", if (managedSection == "Namazlarım") "NAMAZLARIM" else managedSection) ?: if (managedSection == "Namazlarım") "NAMAZLARIM" else managedSection)
    }
    var managedTabContent by remember(managedSection) {
        mutableStateOf(sectionCustomizationPrefs.getString("content_$managedSection", "") ?: "")
    }
    var managedTabVisible by remember(managedSection) {
        mutableStateOf(sectionCustomizationPrefs.getBoolean("visible_$managedSection", true))
    }
    var managedSummaryVisible by remember(managedSection) {
        mutableStateOf(sectionCustomizationPrefs.getBoolean("summary_$managedSection", true))
    }
    var managedNestedVisible by remember(managedSection) {
        mutableStateOf(sectionCustomizationPrefs.getBoolean("nested_$managedSection", true))
    }
    var managedMenuExpanded by remember { mutableStateOf(false) }
    val notificationPrefs = remember {
        context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
    }
    val prayerNames = PrayerAlarmScheduler.prayerNames()
    var displayNames by remember { mutableStateOf(PrayerScheduleOrder.defaultOrder.associateWith { PrayerScheduleOrder.displayName(context, it) }) }
    var enabledPrayers by remember {
        mutableStateOf(prayerNames.associateWith { notificationPrefs.getBoolean("enabled_" + it, true) })
    }
    var soundEnabled by remember {
        mutableStateOf(prayerNames.associateWith { notificationPrefs.getBoolean("sound_" + it, true) })
    }
    var vibrationEnabled by remember {
        mutableStateOf(prayerNames.associateWith { notificationPrefs.getBoolean("vibration_" + it, true) })
    }
    var leadMinutes by remember { mutableIntStateOf(notificationPrefs.getInt("lead_minutes", 0)) }
    var customSoundUri by remember { mutableStateOf(notificationPrefs.getString("custom_sound_uri", null)) }
    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose { previewPlayer?.release(); previewPlayer = null }
    }
    val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            customSoundUri = uri.toString()
            notificationPrefs.edit().putString("custom_sound_uri", customSoundUri).apply()
            prayerNames.forEach { PrayerNotificationReceiver.refreshChannel(context, it) }
        }
    }
    var notificationPermissionGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationPermissionGranted = granted }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val data = LocalBackupManager.createBackup(context)
                context.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                    ?: error("Yedek dosyası oluşturulamadı.")
            }.onSuccess {
                Toast.makeText(context, "İBADET yedeği kaydedildi.", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Yedekleme başarısız: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val data = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Yedek dosyası okunamadı.")
                LocalBackupManager.restoreBackup(context, data)
                PrayerAlarmScheduler.schedule(context)
                PrayerWidgetProvider.refreshAll(context)
                AllahDhikrWidgetProvider.refreshAll(context)
            }.onSuccess {
                Toast.makeText(context, "Yedek geri yüklendi. Görünüm değişiklikleri için uygulamayı yeniden aç.", Toast.LENGTH_LONG).show()
                onBack()
            }.onFailure {
                Toast.makeText(context, "Geri yükleme başarısız: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text("Ayarlarım", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text("HATİM TAKİP MUSHAFI", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Cüz sayfaları seçtiğin Mushaf düzenine göre hesaplanır. Aktif hatim başladığı düzeni korur; yeni seçimin sonraki hatimde uygulanır. Mekke seçeneği doğrulanan Mushaf Makkah sayfa eşleştirmesini kullanır.", color = Muted, fontSize = 12.sp)
            Box {
                OutlinedButton(onClick = { mushafMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(mushafEdition.displayName)
                }
                DropdownMenu(expanded = mushafMenuExpanded, onDismissRequest = { mushafMenuExpanded = false }) {
                    MushafEdition.entries.forEach { edition ->
                        DropdownMenuItem(text = { Text(edition.displayName) }, onClick = {
                            mushafEdition = edition
                            appPreferences.edit().putString("mushaf_edition", edition.storageKey).apply()
                            mushafMenuExpanded = false
                        })
                    }
                }
            }
        }
        item {
            Text("SEKME, İÇERİK VE KART YÖNETİMİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Ana ekrandaki bölümlerin adını, açıklamasını ve görünürlüğünü; takip ekranlarının özet kartını buradan düzenleyebilirsin.", color = Muted, fontSize = 12.sp)
            Box {
                OutlinedButton(onClick = { managedMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(managedSection) }
                DropdownMenu(expanded = managedMenuExpanded, onDismissRequest = { managedMenuExpanded = false }) {
                    managedSections.forEach { section ->
                        DropdownMenuItem(text = { Text(section) }, onClick = {
                            managedSection = section
                            managedMenuExpanded = false
                        })
                    }
                }
            }
            OutlinedTextField(
                value = managedTabName,
                onValueChange = { managedTabName = it.take(60) },
                label = { Text("Sekme adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = managedTabContent,
                onValueChange = { managedTabContent = it.take(180) },
                label = { Text("Sekme açıklaması / içeriği") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ana ekranda sekme kartı gösterilsin", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                Switch(checked = managedTabVisible, onCheckedChange = { managedTabVisible = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Takip ekranında özet kartı gösterilsin", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                Switch(checked = managedSummaryVisible, onCheckedChange = { managedSummaryVisible = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sekmenin alt kartları ve takip listesi gösterilsin", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                Switch(checked = managedNestedVisible, onCheckedChange = { managedNestedVisible = it })
            }
            Button(onClick = {
                sectionCustomizationPrefs.edit()
                    .putString("title_$managedSection", managedTabName.trim().ifBlank { managedSection })
                    .putString("content_$managedSection", managedTabContent.trim())
                    .putBoolean("visible_$managedSection", managedTabVisible)
                    .putBoolean("summary_$managedSection", managedSummaryVisible)
                    .putBoolean("nested_$managedSection", managedNestedVisible)
                    .apply()
                Toast.makeText(context, "$managedSection görünüm ayarları kaydedildi.", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Sekme ve kart ayarlarını kaydet") }
        }
        item {
            val counterPermissionPrefs = context.getSharedPreferences("ibadet_counter_permissions", Context.MODE_PRIVATE)
            var allowAddCounters by remember { mutableStateOf(counterPermissionPrefs.getBoolean("allow_add", true)) }
            var allowRemoveCounters by remember { mutableStateOf(counterPermissionPrefs.getBoolean("allow_remove", true)) }
            var allowRenameCounters by remember { mutableStateOf(counterPermissionPrefs.getBoolean("allow_rename", true)) }
            Text("SAYAÇ YÖNETİM İZİNLERİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Sayaç oluşturma, kaldırma ve ad değiştirme işlemlerini ayrı ayrı kontrol et.", color = Muted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sayaç eklemeye izin ver", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(checked = allowAddCounters, onCheckedChange = { allowAddCounters = it; counterPermissionPrefs.edit().putBoolean("allow_add", it).apply() })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sayaç kaldırmaya izin ver", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(checked = allowRemoveCounters, onCheckedChange = { allowRemoveCounters = it; counterPermissionPrefs.edit().putBoolean("allow_remove", it).apply() })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Sayaç adını değiştirmeye izin ver", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(checked = allowRenameCounters, onCheckedChange = { allowRenameCounters = it; counterPermissionPrefs.edit().putBoolean("allow_rename", it).apply() })
            }
        }
        item {
            Text("TAKİP HEDEFLERİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Hedefleri buradan ilgili takip sekmesi için belirleyebilirsin.", color = Muted, fontSize = 12.sp)
        }
        items(listOf("Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim", "Ramazanlarım", "Farz Namazlarımın Tesbihatları")) { section ->
            val targetPrefs = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            var targetInput by remember(section) {
                mutableStateOf(targetPrefs.getInt("target_" + section, targetPrefs.getInt(if (section == "Oruçlarım") "fasting_target" else "target_" + section, 0)).takeIf { it > 0 }?.toString() ?: "")
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter(Char::isDigit).take(8) },
                        label = { Text("$section hedef sayısı") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val target = targetInput.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        targetPrefs.edit().putInt("target_" + section, target).apply()
                        if (section == "Oruçlarım") targetPrefs.edit().putInt("fasting_target", target).apply()
                        Toast.makeText(context, "$section hedefi kaydedildi.", Toast.LENGTH_SHORT).show()
                    }) { Text("Kaydet") }
                }
            }
        }
        item {
            val zikirTargetPrefs = remember {
                context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
            }
            val zikirNames = remember {
                zikirTargetPrefs.getString("dhikr_names", null)?.split("\n")?.filter { it.isNotBlank() }
                    ?.plus("Allah")?.distinct()
                    ?: listOf("Allah", "Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
            }
            val tesbihatTargetPrefs = remember {
                context.getSharedPreferences("ibadet_feature_Farz Namazlarımın Tesbihatları", Context.MODE_PRIVATE)
            }
            Text("ZİKİR VE TESBİHAT ALT HEDEFLERİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Her zikir ve her namaz tesbihatının hedefini merkezi olarak düzenleyebilirsin.", color = Muted, fontSize = 12.sp)
            zikirNames.forEach { dhikr ->
                var targetInput by remember(dhikr) {
                    mutableStateOf(zikirTargetPrefs.getInt("target_dhikr_" + dhikr, 0).toString())
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter(Char::isDigit).take(8) },
                        label = { Text("$dhikr hedefi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        zikirTargetPrefs.edit().putInt("target_dhikr_" + dhikr, targetInput.toIntOrNull()?.coerceAtLeast(0) ?: 0).apply()
                        Toast.makeText(context, "$dhikr hedefi kaydedildi.", Toast.LENGTH_SHORT).show()
                    }) { Text("Kaydet") }
                }
            }
            listOf("Sabah", "Öğlen", "İkindi", "Akşam", "Yatsı").forEach { prayer ->
                var targetInput by remember(prayer) {
                    mutableStateOf(tesbihatTargetPrefs.getInt("target_counter_" + prayer, 0).toString())
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter(Char::isDigit).take(8) },
                        label = { Text("$prayer tesbihat hedefi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        tesbihatTargetPrefs.edit().putInt("target_counter_" + prayer, targetInput.toIntOrNull()?.coerceAtLeast(0) ?: 0).apply()
                        Toast.makeText(context, "$prayer tesbihat hedefi kaydedildi.", Toast.LENGTH_SHORT).show()
                    }) { Text("Kaydet") }
                }
            }
        }
        item {
            Text("YAZI BOYUTU", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Küçükten büyüğe: ${(textScale * 100).toInt()}% • Tüm sekmelere uygulanır.", color = Muted, fontSize = 12.sp)
            Slider(value = textScale, onValueChange = onTextScaleChange, valueRange = 0.8f..1.5f, steps = 13)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("A− Küçük", color = Muted, fontSize = 11.sp)
                Text("A+ Büyük", color = Muted, fontSize = 11.sp)
            }
        }
        item {
            Text("GÖRÜNÜM / GÖRSEL YAKINLAŞTIRMA", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Ekran öğeleri ve görseller: ${(imageScale * 100).toInt()}% • Tüm sekmelere uygulanır.", color = Muted, fontSize = 12.sp)
            Slider(value = imageScale, onValueChange = onImageScaleChange, valueRange = 0.85f..1.3f, steps = 8)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Uzaklaştır", color = Muted, fontSize = 11.sp)
                Text("Yakınlaştır", color = Muted, fontSize = 11.sp)
            }
            Text("Bu iki ayar ana ekran widget'ının yazı ve iç boşluk ölçeğine de uygulanır.", color = Muted, fontSize = 10.sp)
        }
        item {
            Text("UYGULAMA TEMASI", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Seçtiğin tema uygulama yeniden açıldığında da korunur.", color = Muted, fontSize = 12.sp)
        }
        items(appThemes.size) { index ->
            val theme = appThemes[index]
            val selected = theme.id == themeId
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onThemeChange(theme.id) },
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Row(
                    Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier.size(38.dp).background(theme.primary, CircleShape).border(2.dp, theme.secondary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(theme.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(theme.description, color = Muted, fontSize = 12.sp)
                    }
                    if (selected) Text("Seçili", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text("YEDEKLEME", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Takipler, notlar, ayarlar, konum ve indirilen meal kayıtlarını tek bir dosyada sakla. Dosya şifrelenmez; güvenli yerde tutabilir ve Drive'a kendin yükleyebilirsin.", color = Muted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        backupLauncher.launch("IBADET_yedek_$stamp.json")
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Yedek oluştur") }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/json")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Yedeği yükle") }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text("TAKİP KUTUSU SÜTUN SAYISI", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (3..5).forEach { columns ->
                    Row(Modifier.weight(1f).clickable {
                        gridColumns = columns
                        appPreferences.edit().putInt("grid_columns", columns).apply()
                    }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = gridColumns == columns, onClick = {
                            gridColumns = columns
                            appPreferences.edit().putInt("grid_columns", columns).apply()
                        })
                        Text("$columns", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text("TAKİP KUTUSU BOYUTU", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f).clickable {
                    gridSize = "compact"
                    appPreferences.edit().putString("grid_size", gridSize).apply()
                }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = gridSize == "compact", onClick = {
                        gridSize = "compact"
                        appPreferences.edit().putString("grid_size", gridSize).apply()
                    })
                    Text("11–15 sırası", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                }
                Row(Modifier.weight(1f).clickable {
                    gridSize = "large"
                    appPreferences.edit().putString("grid_size", gridSize).apply()
                }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = gridSize == "large", onClick = {
                        gridSize = "large"
                        appPreferences.edit().putString("grid_size", gridSize).apply()
                    })
                    Text("1–5 sırası", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
                }
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text("VAKİT İSİMLERİNİ DÜZENLE", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Buradaki değişiklikler yalnızca uygulama ve widget üzerindeki görünen isimleri değiştirir. Hesaplanan vakit saatleri, konum, sıralama ve bildirim zamanları değişmez. Varsayılan isme dönmek için alanı boş bırak.", color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
            PrayerScheduleOrder.defaultOrder.forEach { canonicalName ->
                OutlinedTextField(
                    value = displayNames[canonicalName] ?: canonicalName,
                    onValueChange = { value ->
                        val safeValue = value.take(24)
                        displayNames = displayNames + (canonicalName to safeValue)
                        PrayerScheduleOrder.saveDisplayName(context, canonicalName, safeValue)
                    },
                    label = { Text(canonicalName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            Text("NAMAZ VAKTİ BİLDİRİMLERİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Her vakit için bildirimi ayrı açıp kapatabilirsin. Konum bilgisi alındığında alarmlar cihazda kurulur.", color = Muted, fontSize = 12.sp)
            if (!notificationPermissionGranted) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Bildirim iznini ver") }
            }
        }
        items(prayerNames.size) { index ->
            val prayer = prayerNames[index]
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    if (prayer == "KABİR NUR") {
                        Text("KABİR NUR", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("Uyumadan önce kılınır. Sabit vakti olmadığı için saatli bildirim kurulmaz.", color = Muted, fontSize = 12.sp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$prayer bildirimi", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = enabledPrayers[prayer] == true,
                                onCheckedChange = { checked ->
                                    enabledPrayers = enabledPrayers + (prayer to checked)
                                    notificationPrefs.edit().putBoolean("enabled_" + prayer, checked).apply()
                                    PrayerAlarmScheduler.schedule(context)
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Ses", modifier = Modifier.weight(1f), color = Muted, fontSize = 12.sp)
                            Switch(
                                checked = soundEnabled[prayer] == true,
                                onCheckedChange = { checked ->
                                    soundEnabled = soundEnabled + (prayer to checked)
                                    notificationPrefs.edit().putBoolean("sound_" + prayer, checked).apply()
                                    PrayerNotificationReceiver.refreshChannel(context, prayer)
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Titreşim", modifier = Modifier.weight(1f), color = Muted, fontSize = 12.sp)
                            Switch(
                                checked = vibrationEnabled[prayer] == true,
                                onCheckedChange = { checked ->
                                    vibrationEnabled = vibrationEnabled + (prayer to checked)
                                    notificationPrefs.edit().putBoolean("vibration_" + prayer, checked).apply()
                                    PrayerNotificationReceiver.refreshChannel(context, prayer)
                                }
                            )
                        }
                    }
                }
            }
        }
        item {
            Text("BİLDİRİM SESİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                if (customSoundUri == null) "Telefonun varsayılan bildirim sesi kullanılıyor." else "Özel ses seçildi.",
                color = Muted, fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { soundPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) {
                    Text("Ses dosyası seç")
                }
                OutlinedButton(onClick = {
                    customSoundUri = null
                    notificationPrefs.edit().remove("custom_sound_uri").apply()
                    prayerNames.forEach { PrayerNotificationReceiver.refreshChannel(context, it) }
                }, modifier = Modifier.weight(1f)) {
                    Text("Varsayılana dön")
                }
            }
            if (customSoundUri != null) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            previewPlayer?.release()
                            previewPlayer = MediaPlayer.create(context, android.net.Uri.parse(customSoundUri))
                            previewPlayer?.setOnCompletionListener { player ->
                                player.release()
                                previewPlayer = null
                            }
                            previewPlayer?.start()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Seçilen sesi dinle") }
            }
        }
        item {
            Text("HATIRLATMA SÜRESİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                if (leadMinutes == 0) "Tam vakit girince bildir" else "Vakit girmeden $leadMinutes dakika önce bildir",
                color = Muted, fontSize = 12.sp
            )
            Slider(
                value = leadMinutes.toFloat(),
                onValueChange = { value ->
                    leadMinutes = value.toInt()
                    notificationPrefs.edit().putInt("lead_minutes", leadMinutes).apply()
                    PrayerAlarmScheduler.schedule(context)
                },
                valueRange = 0f..60f,
                steps = 11
            )
        }
        item {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Kesin alarm iznini kontrol et") }
            }
            Text(
                "Ses ve titreşim her namaz vakti için ayrı ayarlanır. Android'in sistem bildirim ayarları bu tercihleri ayrıca kısıtlayabilir; kesin alarm izni verilmezse bildirim gecikebilir.",
                color = Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun TrackingScreen(
    context: Context,
    title: String,
    page: Int,
    initialItem: String? = null,
    completedCount: Int,
    pageCompletedCount: Int,
    isDone: (String, Int) -> Boolean,
    onToggle: (String, Int) -> Unit,
    onPageChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val namazCategories = widgetPrayerCategories
    val sectionCustomizationPrefs = remember(context) { context.getSharedPreferences("ibadet_section_customization", Context.MODE_PRIVATE) }
    val showSummaryCard = sectionCustomizationPrefs.getBoolean("summary_$title", true)
    val showNestedCards = sectionCustomizationPrefs.getBoolean("nested_$title", true)
    var selectedNamazCategory by remember(title, initialItem) {
        mutableStateOf(if (title == "Namazlarım") widgetPrayerCategoryForItem(initialItem.orEmpty()) else "Genel")
    }
    var namazMenuExpanded by remember { mutableStateOf(false) }
    val trackingKey = if (title == "Namazlarım" && selectedNamazCategory != "Genel") "$title • $selectedNamazCategory" else title
    LaunchedEffect(selectedNamazCategory) { if (title == "Namazlarım") onPageChange(0) }
    var selectedJuz by remember(title) { mutableIntStateOf(0) }
    val gridSize = remember(title) {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString("grid_size", "large") ?: "large"
    }
    val cellSize = if (title == "Hatimlerim" && selectedJuz == 0) 54.dp else if (gridSize == "compact") 52.dp else 58.dp
    val gridColumns = if (title == "Hatimlerim") {
        5
    } else remember(title) {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getInt("grid_columns", 5).coerceIn(3, 5)
    }
    val trackingPrefs = remember(context) { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    val mushafPreferences = remember(context) { context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE) }
    val preferredMushaf = MushafEdition.fromStorage(mushafPreferences.getString("mushaf_edition", "TURKEY"))
    BackHandler(enabled = title == "Hatimlerim" && selectedJuz > 0) { selectedJuz = 0 }
    var hatimCycle by remember { mutableIntStateOf(trackingPrefs.getInt("hatim_current_cycle", 1).coerceAtLeast(1)) }
    // A hatim cycle keeps the Mushaf edition it started with. Changing Settings
    // applies to the next cycle, so existing page marks are never reinterpreted. 
    val hatimEdition = MushafEdition.fromStorage(
        trackingPrefs.getString("hatim_edition_cycle_$hatimCycle", preferredMushaf.storageKey)
    )
    var hatimPageMarks by remember(hatimCycle) {
        mutableStateOf(trackingPrefs.getStringSet("hatim_pages_cycle_$hatimCycle", emptySet())?.toSet() ?: emptySet())
    }
    var completedHatimCycles by remember {
        mutableStateOf(trackingPrefs.getStringSet("hatim_completed_cycles", emptySet())?.toSet() ?: emptySet())
    }
    val completedPagesByJuz = (1..MushafProgress.TOTAL_JUZ).associateWith { juz ->
        hatimPageMarks.filter { it.startsWith("$juz:") }.mapNotNull { it.substringAfter(":").toIntOrNull() }.toSet()
    }
    val completedJuzCount = MushafProgress.completedJuzCount(hatimEdition, completedPagesByJuz)
    val activeJuz = selectedJuz.takeIf { it in 1..30 }
        ?: trackingPrefs.getInt("hatim_active_juz_$hatimCycle", 0).takeIf { it in 1..30 }
        ?: (1..30).firstOrNull { juz -> hatimPageMarks.any { it.startsWith("$juz:") } }
        ?: 0
    val activeJuzReadPages = completedPagesByJuz[activeJuz].orEmpty().size
    val activeJuzPageTotal = if (activeJuz in 1..30) MushafProgress.pageCount(activeJuz, hatimEdition) else 0
    var activeJuzLastPage by remember(hatimCycle, activeJuz) {
        mutableIntStateOf(trackingPrefs.getInt("hatim_last_page_cycle_${hatimCycle}_$activeJuz", 0))
    }
    val sectionDoneCount = trackingPrefs.getStringSet("completed", emptySet()).orEmpty().count { it.startsWith("$trackingKey:") }
    var showTargetSettings by remember { mutableStateOf(false) }
    var targetValue by remember(title) { mutableStateOf(trackingPrefs.getInt("target_" + title, 0).takeIf { it > 0 }?.toString() ?: "") }
    val sectionTarget = trackingPrefs.getInt("target_" + title, 0)
    var fastingTarget by remember { mutableIntStateOf(trackingPrefs.getInt("fasting_target", 0)) }
    var fastingTargetInput by remember { mutableStateOf(if (fastingTarget > 0) fastingTarget.toString() else "") }
    val first = page * 30 + 1
    val totalTarget = 100
    val pageTotal = (totalTarget - first + 1).coerceIn(0, 30)
    val numbers = if (title == "Hatimlerim") {
        if (selectedJuz == 0) (1..MushafProgress.TOTAL_JUZ).toList()
        else MushafProgress.pagesForJuz(selectedJuz, hatimEdition).toList()
    } else (first until (first + pageTotal)).toList()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            Text(
                sectionCustomizationPrefs.getString("title_$title", if (title == "Namazlarım") "NAMAZLARIM" else title) ?: if (title == "Namazlarım") "NAMAZLARIM" else title,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { showTargetSettings = true }) { Text("⚙", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp) }
        }
        Spacer(Modifier.height(12.dp))
        val hasSectionTarget = sectionTarget > 0
        val completedForSection = completedCount
        val remainingForSection = if (hasSectionTarget) (sectionTarget - completedForSection).coerceAtLeast(0) else null
        if (showSummaryCard) Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxWidth().padding(if (title == "Hatimlerim" && selectedJuz == 0) 10.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(if (title == "Hatimlerim" && selectedJuz == 0) 5.dp else 8.dp)) {
                if (title == "Hatimlerim") {
                    val hatimTarget = trackingPrefs.getInt("target_Hatimlerim", 0)
                    val completedHatims = completedHatimCycles.size
                    val metrics = listOf(
                        "HEDEFLENEN HATİMLERİM" to if (hatimTarget > 0) hatimTarget.toString() else "BELİRLENMEDİ",
                        "TAMAMLANAN HATİMLERİM" to completedHatims.toString(),
                        "TAMAMLANMAYAN HATİMLERİM" to if (hatimTarget > 0) (hatimTarget - completedHatims).coerceAtLeast(0).toString() else "—",
                        "OKUDUĞUM CÜZÜN SAYISI" to completedJuzCount.toString(),
                        "BAŞLADIĞIM CÜZÜN SAYISI" to if (activeJuz > 0) activeJuz.toString() else "—",
                        "BAŞLADIĞIM CÜZÜN SAYFA SAYISI" to "$activeJuzReadPages / $activeJuzPageTotal"
                    )
                    metrics.chunked(3).forEach { rowMetrics ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowMetrics.forEach { (label, value) ->
                                Column(Modifier.weight(1f).background(MaterialTheme.colorScheme.background, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(label, color = Muted, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                                    Text(value, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1)
                                }
                            }
                            repeat(3 - rowMetrics.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    val totalLabel = if (title == "Namazlarım") "Toplam namaz sayısı" else "Hedef"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(totalLabel, color = Muted, fontSize = 13.sp)
                        Text(if (hasSectionTarget) sectionTarget.toString() else "Belirlenmedi", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (title == "Zikirlerim") "Tamamlanan zikir sayısı" else if (title == "Namazlarım") "Tamamlanan namaz sayısı" else "Tamamlanan", color = Muted, fontSize = 13.sp)
                        Text(completedForSection.toString(), color = Emerald, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (title == "Zikirlerim") "Tamamlanmayan zikir sayısı" else if (title == "Namazlarım") "Tamamlanmayan namaz sayısı" else "Tamamlanmayan", color = Muted, fontSize = 13.sp)
                        Text(remainingForSection?.toString() ?: "—", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (title == "Namazlarım") {
            Box {
                OutlinedButton(onClick = { namazMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("NAMAZ KATEGORİSİ: " + if (selectedNamazCategory == "Genel") "TÜM NAMAZLAR" else selectedNamazCategory.uppercase(Locale("tr", "TR")) )
                }
                DropdownMenu(
                    expanded = namazMenuExpanded,
                    onDismissRequest = { namazMenuExpanded = false },
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    namazCategories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(if (category == "Genel") "TÜM NAMAZLAR" else category.uppercase(Locale("tr", "TR"))) },
                            onClick = {
                                selectedNamazCategory = category
                                namazMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        if (title == "Oruçlarım") {
            val fastingTarget = trackingPrefs.getInt("target_Oruçlarım", trackingPrefs.getInt("fasting_target", 0))
            if (fastingTarget > 0) {
                Text("Hedeflenen sayı: $fastingTarget • Tamamlanan: ${completedCount.coerceAtMost(fastingTarget)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                LinearProgressIndicator(
                    progress = completedCount.coerceAtMost(fastingTarget) / fastingTarget.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        if (showNestedCards) LazyVerticalGrid(
            columns = GridCells.Fixed(if (title == "Hatimlerim") 5 else gridColumns),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(if (title == "Hatimlerim") 1.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (title == "Hatimlerim") 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (title == "Hatimlerim") 5.dp else 8.dp)
        ) {
            items(numbers) { number ->
                val done = if (title == "Hatimlerim") {
                    if (selectedJuz == 0) MushafProgress.isJuzComplete(number, hatimEdition, completedPagesByJuz[number].orEmpty())
                    else "$selectedJuz:$number" in hatimPageMarks
                } else isDone(trackingKey, number)
                Box(
                    Modifier.fillMaxWidth().height(if (title == "Hatimlerim") 52.dp else cellSize)
                        .background(if (done) Emerald else MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp))
                        .border(1.dp, if (done) Emerald else Color(0xFFE1E8E5), RoundedCornerShape(9.dp))
                        .clickable {
                            if (title == "Hatimlerim") {
                                if (selectedJuz == 0) {
                                    selectedJuz = number
                                    trackingPrefs.edit().putInt("hatim_active_juz_$hatimCycle", number).apply()
                                } else {
                                    val key = "$selectedJuz:$number"
                                    val updated = hatimPageMarks.toMutableSet()
                                    if (key in updated) updated.remove(key) else updated.add(key)
                                    activeJuzLastPage = number
                                    trackingPrefs.edit().putInt("hatim_last_page_cycle_${hatimCycle}_$selectedJuz", number).apply()
                                    hatimPageMarks = updated
                                    trackingPrefs.edit()
                                        .putString("hatim_edition_cycle_$hatimCycle", hatimEdition.storageKey)
                                        .putStringSet("hatim_pages_cycle_$hatimCycle", updated.toSet())
                                        .apply()
                                }
                            } else onToggle(trackingKey, number)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            number.toString(),
                            color = if (done) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (gridSize == "compact") 12.sp else 14.sp
                        )
                        if (done) Text("✓", color = Color.White, fontSize = 11.sp, lineHeight = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (title == "Hatimlerim") {
            if (selectedJuz > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { selectedJuz = 0 }, modifier = Modifier.weight(1f)) { Text("CÜZ LİSTESİNE DÖN") }
                    Text("$activeJuzReadPages / $activeJuzPageTotal", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                }
            }
            if (completedJuzCount == 30) {
                Button(
                    onClick = {
                        val archived = completedHatimCycles + hatimCycle.toString()
                        completedHatimCycles = archived
                        trackingPrefs.edit()
                            .putStringSet("hatim_completed_cycles", archived)
                            .putInt("hatim_current_cycle", hatimCycle + 1)
                            .putInt("hatim_active_juz_${hatimCycle + 1}", 0)
                            .putString("hatim_edition_cycle_${hatimCycle + 1}", preferredMushaf.storageKey)
                            .apply()
                        hatimCycle += 1
                        hatimPageMarks = emptySet()
                        selectedJuz = 0
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Hatmi tamamla ve yeni hatme başla") }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { if (page > 0) onPageChange(page - 1) }, enabled = page > 0, modifier = Modifier.weight(1f)) { Text("Önceki 30") }
                Text("${page + 1}. sayfa", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                Button(onClick = { onPageChange(page + 1) }, enabled = page < 3, modifier = Modifier.weight(1f)) { Text("Sonraki 30") }
            }
        }
    }
    if (showTargetSettings) {
        AlertDialog(
            onDismissRequest = { showTargetSettings = false },
            title = { Text(title + " hedef ayarı") },
            text = {
                OutlinedTextField(
                    value = targetValue,
                    onValueChange = { targetValue = it.filter(Char::isDigit).take(8) },
                    label = { Text("Hedeflenen sayı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = targetValue.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    trackingPrefs.edit().putInt("target_" + title, value).apply()
                    if (title == "Oruçlarım") trackingPrefs.edit().putInt("fasting_target", value).apply()
                    showTargetSettings = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showTargetSettings = false }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun SimpleSectionScreen(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("‹ Geri", color = MaterialTheme.colorScheme.primary, fontSize = 16.sp, modifier = Modifier.clickable(onClick = onBack))
        Spacer(Modifier.height(24.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Bu bölümün içerikleri ve araçları geliştirme sırasına alındı.", color = Muted, fontSize = 14.sp)
    }
}


@Composable
private fun WidgetHistoryEntry(
    action: PendingWidgetAction,
    onUndo: (PendingWidgetAction) -> Unit,
    onReopen: (PendingWidgetAction) -> Unit,
    showFullDetails: Boolean = false
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(action.section, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Sayaç / kayıt: ${action.item.ifBlank { "Belirtilmemiş" }}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
            val operationLabel = when {
                action.operation.endsWith("_PLUS") -> "+1 artırma"
                action.operation.endsWith("_MINUS") -> "−1 azaltma"
                else -> action.operation
            }
            val decisionLabel = when (action.decision) {
                "ONAYLANDI" -> "Kabul edildi"
                "REDDEDILDI" -> "Kabul edilmedi"
                "GERI_ALINDI" -> "Geri alındı"
                "BEKLIYOR" -> "Onay bekliyor"
                else -> action.decision
            }
            Text("İşlem: $operationLabel • $decisionLabel", color = Muted, fontSize = 10.sp)
            val dateFormat = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", java.util.Locale("tr", "TR"))
            if (showFullDetails) {
                Text("İstek zamanı: ${dateFormat.format(java.util.Date(action.createdAt))}", color = Muted, fontSize = 10.sp)
                if (action.decisionAt > 0L) {
                    Text("Karar zamanı: ${dateFormat.format(java.util.Date(action.decisionAt))}", color = Muted, fontSize = 10.sp)
                }
            } else {
                Text(if (action.decisionAt > 0L) dateFormat.format(java.util.Date(action.decisionAt)) else dateFormat.format(java.util.Date(action.createdAt)), color = Muted, fontSize = 10.sp)
            }
        }
        if (action.decision == "ONAYLANDI" && action.applied) {
            TextButton(onClick = { onUndo(action) }) { Text("Geri al") }
        } else if (action.decision == "REDDEDILDI" || action.decision == "GERI_ALINDI") {
            TextButton(onClick = { onReopen(action) }) { Text("Yeniden değerlendir") }
        }
    }
}

@Composable
private fun WidgetApprovalScreen(
    pending: List<PendingWidgetAction>,
    history: List<PendingWidgetAction>,
    onApprove: (PendingWidgetAction) -> Unit,
    onReject: (PendingWidgetAction) -> Unit,
    onUndo: (PendingWidgetAction) -> Unit,
    onReopen: (PendingWidgetAction) -> Unit,
    onBack: () -> Unit
) {
    var selectedHistoryTab by remember { mutableStateOf(if (pending.isNotEmpty()) 3 else 0) }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 30.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 10.dp))
            Text("WIDGET İŞLEM GEÇMİŞİ", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            when (selectedHistoryTab) {
                3 -> "Henüz karar vermediğin widget işlemleri burada bekler."
                0 -> "Onayladığın ve geri aldığın işlemler."
                1 -> "Reddettiğin işlemler."
                else -> "Tüm widget işlemlerinin ayrıntılı kaydı."
            },
            color = Muted, fontSize = 13.sp
        )
        TabRow(selectedTabIndex = selectedHistoryTab) {
            Tab(selected = selectedHistoryTab == 0, onClick = { selectedHistoryTab = 0 }, text = { Text("KABUL EDİLENLER", fontWeight = FontWeight.Bold, fontSize = 8.sp, maxLines = 1) })
            Tab(selected = selectedHistoryTab == 1, onClick = { selectedHistoryTab = 1 }, text = { Text("REDDEDİLENLER", fontWeight = FontWeight.Bold, fontSize = 8.sp, maxLines = 1) })
            Tab(selected = selectedHistoryTab == 2, onClick = { selectedHistoryTab = 2 }, text = { Text("İŞLEM DETAYLARI", fontWeight = FontWeight.Bold, fontSize = 8.sp, maxLines = 1) })
            Tab(selected = selectedHistoryTab == 3, onClick = { selectedHistoryTab = 3 }, text = { Text("BEKLEYENLER", fontWeight = FontWeight.Bold, fontSize = 8.sp, maxLines = 1) })
        }
        if (selectedHistoryTab == 3) {
            if (pending.isEmpty()) Text("Bekleyen işlem yok.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(pending, key = { it.id }) { action ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(action.section, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text((if (action.operation.endsWith("_PLUS")) "+1 artır" else if (action.operation.endsWith("_MINUS")) "−1 azalt" else action.operation) + (if (action.item.isNotBlank()) " • ${action.item}" else ""), color = Muted, fontSize = 12.sp)
                            Text(java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss", java.util.Locale("tr", "TR")).format(java.util.Date(action.createdAt)), color = Muted, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onApprove(action) }, modifier = Modifier.weight(1f)) { Text("Onayla") }
                                OutlinedButton(onClick = { onReject(action) }, modifier = Modifier.weight(1f)) { Text("Reddet") }
                            }
                        }
                    }
                }
            }
        } else {
            val visibleHistory = when (selectedHistoryTab) {
                0 -> history.filter { it.decision == "ONAYLANDI" || it.decision == "GERI_ALINDI" }.take(30)
                1 -> history.filter { it.decision == "REDDEDILDI" }.take(30)
                else -> history.take(100)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                if (visibleHistory.isEmpty()) item {
                    Text(when (selectedHistoryTab) {
                        0 -> "Henüz kabul edilen işlem yok."
                        1 -> "Henüz reddedilen işlem yok."
                        else -> "Henüz işlem kaydı yok."
                    }, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
                items(visibleHistory, key = { it.id }) { action ->
                    WidgetHistoryEntry(action, onUndo, onReopen, showFullDetails = selectedHistoryTab == 2)
                }
            }
        }
    }
}
