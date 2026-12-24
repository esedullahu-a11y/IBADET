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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.setContent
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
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
        if (!hasLocationPermission) {
            getSharedPreferences("ibadet_location", Context.MODE_PRIVATE)
                .edit().remove("lat").remove("lon").apply()
        }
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
        getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).edit()
            .putString("prayer_card_theme", PrayerCardThemes.SOFT).apply()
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
            val scaledDensity = Density(baseDensity.density * imageScale, baseDensity.fontScale * textScale)
            val palette = appThemes.firstOrNull { it.id == themeId } ?: appThemes.first()
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MaterialTheme(colorScheme = lightColorScheme(
                    primary = palette.primary,
                    secondary = palette.secondary,
                    background = palette.background,
                    surface = palette.surface,
                    onSurface = palette.onSurface
                )) {
                    Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), color = palette.background) {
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
    val parentSections = remember { mutableStateListOf<String>() }
    val homeListState = rememberLazyListState()
    var settingsCategory by remember { mutableStateOf<String?>(null) }
    fun openSection(section: String) {
        selectedSection?.let { if (it != section) parentSections.add(it) }
        selectedSection = section
        page = 0
    }
    val preferences = remember { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    var completed by remember { mutableStateOf(preferences.getStringSet("completed", emptySet())?.toSet() ?: emptySet()) }
    var pendingWidgetActions by remember { mutableStateOf(WidgetActionStore.pending(context)) }
    var widgetActionHistory by remember { mutableStateOf(WidgetActionStore.history(context)) }
    var pendingScreen by remember { mutableStateOf(pendingWidgetActions.isNotEmpty()) }

    fun goBack() {
        if (pendingScreen && pendingWidgetActions.isNotEmpty()) {
            pendingScreen = false
            selectedSection = null
        } else if (selectedSection == "Ayarlarım" && settingsCategory != null) {
            settingsCategory = null
        } else {
            selectedSection = if (parentSections.isNotEmpty()) parentSections.removeAt(parentSections.lastIndex) else null
            page = 0
        }
    }
    BackHandler { goBack() }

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

    if (pendingScreen && pendingWidgetActions.isNotEmpty()) {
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
            onBack = { goBack() }
        )
    } else when {
        selectedSection == "Widget İşlem Geçmişi" -> WidgetApprovalScreen(
            pending = pendingWidgetActions,
            history = widgetActionHistory,
            onApprove = { action -> applyWidgetAction(action); refreshWidgetActionLists() },
            onReject = { action ->
                WidgetActionStore.decide(context, action.id, "REDDEDILDI")
                AllahDhikrWidgetProvider.refreshAll(context)
                refreshWidgetActionLists()
            },
            onUndo = { action ->
                undoWidgetAction(action)
                refreshWidgetActionLists()
            },
            onReopen = { action ->
                WidgetActionStore.reopen(context, action.id)
                refreshWidgetActionLists()
            },
            onBack = { goBack() }
        )
        selectedSection == null -> HomeScreen(context, homeListState) { if (it == "Ayarlarım") settingsCategory = null; openSection(it) }
        selectedSection == "Kur’an-ı Kerim" -> QuranReaderScreen(context) { goBack() }
        selectedSection == "Peygamberlerimiz" -> ProphetsScreen { goBack() }
        selectedSection == "Allah" -> AllahNamesScreen(context, initialItem) { goBack() }
        selectedSection == "Canlı Yayın" -> LiveBroadcastScreen { goBack() }
        selectedSection == "Zikirlerim" -> FeatureSectionScreen(context, "Zikirlerim", initialItem = initialItem, onBack = { goBack() })
        selectedSection == "Geçmişlerim" -> FeatureSectionScreen(
            context = context,
            title = "Geçmişlerim",
            onBack = { goBack() },
            onDataChanged = {
                completed = preferences.getStringSet("completed", emptySet())?.toSet() ?: emptySet()
            }
        )
        selectedSection == "Başlık Görünümleri" -> HeadingAppearanceScreen(context) { goBack() }
        selectedSection == "Kart Tasarımı" -> PrayerCardSettingsScreen(context) { goBack() }
        selectedSection == "Vakit Adları" -> PrayerNameSettingsScreen(context) { goBack() }
        selectedSection == "Ayarlarım" -> SettingsScreen(
            context = context,
            themeId = themeId,
            onThemeChange = onThemeChange,
            textScale = textScale,
            imageScale = imageScale,
            onTextScaleChange = onTextScaleChange,
            onImageScaleChange = onImageScaleChange,
            category = settingsCategory,
            onCategoryChange = { settingsCategory = it },
            onOpenSection = { openSection(it) },
            onBack = { goBack() }
        )
        selectedSection in trackingSections.map { it.first } -> TrackingScreen(
            context = context,
            title = selectedSection!!,
            page = page,
            initialItem = initialItem,
            completedCount = completed.count { it.startsWith("${selectedSection!!}:") || (selectedSection == "Namazlarım" && it.startsWith("Namazlarım •")) },
            pageCompletedCount = (page * 100 + 1..(if (selectedSection == "Hatimlerim") minOf(page * 100 + 100, 604) else page * 100 + 100)).count { isDone(selectedSection!!, it) },
            isDone = { section, number -> isDone(section, number) },
            onToggle = { section, number -> toggle(section, number) },
            onPageChange = { page = it },
            onBack = { if (page > 0) page-- else goBack() }
        )
        else -> FeatureSectionScreen(context, selectedSection!!, onBack = { goBack() })
    }
}

// A five-column tile must use the whole available width for each metric.
// Measure the actual glyphs, rather than guessing from the title's character count.
@Composable
private fun PrayerFitText(
    text: String,
    color: Color,
    fontSize: Float,
    weight: FontWeight,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val widthPx = with(density) { maxWidth.roundToPx() }
        val heightPx = with(density) { maxHeight.roundToPx() }
        val style = remember(text, widthPx, heightPx, fontSize, weight, density, measurer) {
            fun styleAt(size: Float) = androidx.compose.ui.text.TextStyle(
                fontSize = size.sp,
                lineHeight = (size * 1.12f).sp,
                fontWeight = weight,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            )
            var size = fontSize
            var candidate = styleAt(size)
            while (size > 2f) {
                val result = measurer.measure(
                    text = androidx.compose.ui.text.AnnotatedString(text),
                    style = candidate,
                    softWrap = false,
                    maxLines = text.count { it == '\n' } + 1,
                    constraints = androidx.compose.ui.unit.Constraints()
                )
                if (!result.hasVisualOverflow && result.size.width <= widthPx && result.size.height <= heightPx) break
                size -= 0.25f
                candidate = styleAt(size)
            }
            candidate
        }
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth().testTag("prayer-fit-text"),
            color = color,
            style = style,
            softWrap = false,
            maxLines = text.count { it == '\n' } + 1
        )
    }
}

internal fun prayerDashboardTitle(name: String): String = when (name) {
    "SEHER" -> "SEHER\nVAKTİ"
    "İMSAK" -> "İMSAK\nVAKTİ"
    "GÜNEŞ KERAHATİ" -> "KERAHAT\nGÜNEŞ VAKTİ"
    "ÖĞLEN ÖNCESİ KERAHATİ" -> "KERAHAT\nÖĞLEN VAKTİ"
    "AKŞAM ÖNCESİ KERAHATİ" -> "KERAHAT\nAKŞAM VAKTİ"
    "KABİR NUR" -> "KABİR NUR\nNAMAZI"
    "VİTİR" -> "VİTİR\nNAMAZ VAKTİ"
    "TEHECCÜD" -> "TEHECCÜD\nVAKTİ"
    else -> name + "\nNAMAZI VAKTİ"
}

@Composable
private fun PrayerMetric(
    label: String,
    value: String,
    ink: Color,
    modifier: Modifier = Modifier,
    fill: Color? = null,
    twoLineLabel: Boolean = false
) {
    val shape = RoundedCornerShape(7.dp)
    Column(
        modifier.fillMaxWidth()
            .then(if (fill != null) Modifier.background(fill, shape) else Modifier)
            .padding(horizontal = 2.dp, vertical = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PrayerFitText(label, ink, 9f, FontWeight.SemiBold,
            Modifier.fillMaxWidth().weight(if (twoLineLabel) 1.25f else 0.8f))
        PrayerFitText(value, ink, 11f, FontWeight.Bold,
            Modifier.fillMaxWidth().weight(1f))
    }
}

@Composable
internal fun PrayerScheduleCard(
    item: PrayerDisplayItem,
    themeId: String,
    nowMillis: Long,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    colorId: String = PrayerCardColors.DEFAULT,
    customTitle: String? = null
) {
    val kerahat = item.isKerahat
    val palette = PrayerCardColors.forCard(colorId, kerahat)
    val background = Color(palette.background)
    val accent = Color(palette.header)
    val metricFill = Color(palette.metric)
    val outline = Color(palette.outline)
    val ink = Color(palette.ink)
    val timeParts = item.timeText.split(" – ")
    val start = item.startMillis
    val end = item.endMillis
    val startText = if (preview) timeParts.firstOrNull()?.let { if (it.length == 5) "$it:00" else it } ?: "—"
        else start?.let { SimpleDateFormat("HH:mm:ss", Locale("tr", "TR")).format(Date(it)) } ?: "—"
    val endText = if (preview) timeParts.getOrNull(1)?.let { if (it.length == 5) "$it:00" else it } ?: "—"
        else end?.let { SimpleDateFormat("HH:mm:ss", Locale("tr", "TR")).format(Date(it)) } ?: "—"
    val duration = if (start != null && end != null) (end - start).coerceAtLeast(0L) else 0L
    val elapsed = if (start != null) (nowMillis - start).coerceIn(0L, duration) else 0L
    val remaining = duration - elapsed
    val radius = 10.dp
    Card(
        modifier = modifier.height(176.dp).testTag("prayer-card-${item.name}"),
        shape = RoundedCornerShape(radius),
        colors = CardDefaults.cardColors(containerColor = background),
        border = androidx.compose.foundation.BorderStroke(1.dp, outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxWidth().height(35.dp)
                    .background(accent, RoundedCornerShape(radius))
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                PrayerFitText(customTitle?.let(PrayerCardNames::lines) ?: prayerDashboardTitle(item.name), Color(palette.headerInk), 11f, FontWeight.Bold, Modifier.fillMaxSize())
            }
            if (item.name == "KABİR NUR") {
                PrayerFitText("UYUMADAN\nÖNCE", accent, 12f, FontWeight.Bold,
                    Modifier.fillMaxWidth().weight(1f).padding(3.dp))
            } else {
                Column(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 3.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PrayerMetric("BAŞLANGIÇ\nSAATİ", startText, ink, Modifier.weight(1.1f), twoLineLabel = true)
                    HorizontalDivider(color = outline, thickness = 0.5.dp)
                    PrayerMetric("BİTİŞ\nSAATİ", endText, ink, Modifier.weight(1.1f), twoLineLabel = true)
                    PrayerMetric(
                        if (kerahat) "SÜRE" else "GEÇEN ZAMAN",
                        PrayerTimeEngine.formatDuration(if (kerahat) duration else elapsed),
                        ink, Modifier.weight(1f), metricFill
                    )
                    PrayerMetric("KALAN ZAMAN", PrayerTimeEngine.formatDuration(remaining),
                        ink, Modifier.weight(1f), metricFill)
                }
            }
        }
    }
}

@Composable
internal fun PrayerScheduleCards(schedule: List<PrayerDisplayItem>, themeId: String, nowMillis: Long, colorId: String = PrayerCardColors.DEFAULT, names: Map<String, String> = emptyMap()) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        schedule.chunked(5).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                rowItems.forEach { item ->
                    PrayerScheduleCard(item = item, themeId = themeId, nowMillis = nowMillis, modifier = Modifier.weight(1f), colorId = colorId, customTitle = names[item.name])
                }
                repeat(5 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PrayerScheduleGrid(state: PrayerDashboardState, themeId: String, colorId: String, names: Map<String, String>) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }
    val scheduleByName = remember(state, nowMillis / 60_000L) {
        PrayerTimeEngine.dailyDisplayItems(state, nowMillis).associateBy { it.name }
    }
    val schedule = PrayerCardThemes.displayOrder.mapNotNull { scheduleByName[it] }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PrayerScheduleCards(schedule, themeId, nowMillis, colorId, names)
        val palette = PrayerCardColors.find(colorId)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = Color(palette.metric),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(palette.outline))
        ) {
            PrayerFitText(
                "ŞU ANKİ ZAMAN " + SimpleDateFormat("HH:mm:ss", Locale("tr", "TR")).format(Date(nowMillis)),
                Color(palette.ink), 12f, FontWeight.Bold,
                Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 4.dp)
            )
        }
    }
}
@Composable
private fun PrayerCardSettingsScreen(context: Context, onBack: () -> Unit) {
    var selectedColor by remember { mutableStateOf(PrayerCardColors.load(context)) }
    val samples = remember {
        listOf(
            PrayerDisplayItem("SEHER", "02:29 – 06:50", startMillis = 0L, endMillis = 15_861_000L),
            PrayerDisplayItem("SABAH", "06:49 – 08:22", startMillis = 0L, endMillis = 5_580_000L),
            PrayerDisplayItem("GÜNEŞ KERAHATİ", "08:22 – 09:22", isKerahat = true, startMillis = 0L, endMillis = 3_600_000L)
        )
    }
    LazyColumn(Modifier.fillMaxSize().testTag("prayer-color-settings"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text("Kart Tasarımı", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Text("VAKİT KARTLARIN TASARIMI", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("5 + 5 + 5 • Eşit kartlar", color = Muted, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                samples.forEach { sample ->
                    PrayerScheduleCard(sample, PrayerCardThemes.SOFT, 0L, Modifier.weight(1f), preview = true, colorId = selectedColor)
                }
            }
        }
        item { Text("VAKİT KARTLARIN RENKLERİ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
        items(PrayerCardColors.options.size) { index ->
            val option = PrayerCardColors.options[index]
            val selected = selectedColor == option.id
            fun choose() {
                selectedColor = option.id
                PrayerCardColors.save(context, option.id)
            }
            Card(
                modifier = Modifier.fillMaxWidth().testTag("prayer-color-${option.id}").clickable { choose() },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color(0xFFD8E1DF))
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RadioButton(selected = selected, onClick = { choose() })
                    Column(Modifier.weight(1f)) {
                        Text(option.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(option.header, option.background, option.metric).forEach { shade ->
                                Box(Modifier.size(22.dp).background(Color(shade), RoundedCornerShape(5.dp)).border(1.dp, Color(option.outline), RoundedCornerShape(5.dp)))
                            }
                        }
                    }
                    if (selected) Text("SEÇİLİ", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Tamam") } }
    }
}

@Composable
private fun PrayerNameSettingsScreen(context: Context, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("prayer-name-settings"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text("VAKİT ADLARI", fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }
        }
        items(PrayerCardThemes.displayOrder, key = { it }) { name ->
            val defaultTitle = prayerDashboardTitle(name).replace('\n', ' ')
            var value by remember(name) { mutableStateOf(PrayerCardNames.load(context, name) ?: defaultTitle) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(value = value, onValueChange = { value = it.take(48) }, label = { Text(defaultTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            PrayerCardNames.save(context, name, "")
                            value = defaultTitle
                        }, modifier = Modifier.weight(1f)) { Text("Varsayılan") }
                        Button(onClick = {
                            PrayerCardNames.save(context, name, value)
                            value = PrayerCardNames.load(context, name) ?: defaultTitle
                        }, modifier = Modifier.weight(1f)) { Text("Kaydet") }
                    }
                }
            }
        }
        item { Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Tamam") } }
    }
}
@Composable
private fun HomeScreen(context: Context, homeListState: LazyListState, onOpen: (String) -> Unit) {
    val prayerCardTheme = PrayerCardThemes.SOFT
    val prayerColor = remember { PrayerCardColors.load(context) }
    val prayerNames = remember { PrayerCardNames.all(context) }
    var location by remember { mutableStateOf<Location?>(null) }
    var locationStatus by remember { mutableStateOf("Namaz vakitleri için konum izni gerekli.") }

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
            clearStoredLocation()
            locationStatus = "Konum izni verilmedi."
            return
        }
        try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            ).filter { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            }
            if (providers.isEmpty()) {
                locationStatus = "Telefonun konum hizmetini aç."
                return
            }

            fun saveLocation(result: Location) {
                location = result
                context.getSharedPreferences("ibadet_location", Context.MODE_PRIVATE).edit()
                    .putFloat("lat", result.latitude.toFloat())
                    .putFloat("lon", result.longitude.toFloat())
                    .apply()
                PrayerWidgetProvider.refreshAll(context)
                PrayerAlarmScheduler.schedule(context)
                locationStatus = "Konum hazır"
            }

            // Use a recent cached fix immediately while requesting a fresh one.
            val cached = providers.mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }.filter { System.currentTimeMillis() - it.time <= 2L * 60L * 60L * 1000L }
                .maxByOrNull { it.time }
            if (cached != null) {
                saveLocation(cached)
                locationStatus = "Kayıtlı konum kullanılıyor; güncelleniyor…"
            } else {
                locationStatus = "Konum alınıyor…"
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                var pending = providers.size
                providers.forEach { provider ->
                    manager.getCurrentLocation(provider, null, context.mainExecutor) { result ->
                        if (result != null) {
                            saveLocation(result)
                        } else {
                            pending -= 1
                            if (pending == 0) {
                                locationStatus = if (location == null) {
                                    "Konum alınamadı. GPS ve ağ konumu kontrol ediliyor; tekrar dene."
                                } else {
                                    "Kayıtlı konum hazır"
                                }
                            }
                        }
                    }
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(result: Location) {
                        saveLocation(result)
                        runCatching { manager.removeUpdates(this) }
                    }
                    @Deprecated("Deprecated by Android")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                providers.forEach { provider ->
                    runCatching {
                        manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                    }
                }
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching { manager.removeUpdates(listener) }
                    locationStatus = if (location == null) {
                        "Konum alınamadı. GPS ve ağ konumunu kontrol edip tekrar dene."
                    } else {
                        "Kayıtlı konum hazır"
                    }
                }, 20_000L)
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
            clearStoredLocation()
            locationStatus = "Konum izni verilmedi."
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
    val prayerState = prayerBase

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home-sections-list"),
        state = homeListState,
        contentPadding = PaddingValues(start = 5.dp, top = 10.dp, end = 5.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("VAKİTLER", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Günlük vakit durumun", color = Muted, fontSize = 11.sp)
                    }
                    Text(
                        "KART TASARIMI",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clickable { onOpen("Kart Tasarımı") }.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }

                prayerState?.let { state ->
                    PrayerScheduleGrid(state = state, themeId = prayerCardTheme, colorId = prayerColor, names = prayerNames)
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
            SectionCard(section.first, section.second) { onOpen(section.first) }
        }
        item { SectionCard("KUR'AN'I KERİM", "Sureler, ayetler ve kaldığın yer") { onOpen("Kur’an-ı Kerim") } }
        item { SectionCard("Peygamberlerimiz", "Kur’an’da adı geçen peygamberler") { onOpen("Peygamberlerimiz") } }
        item { SectionCard("Allah", "Allah’ın güzel isimleri ve zikir sayaçları") { onOpen("Allah") } }
        item { SectionCard("Canlı Yayın", "Mekke ve Medine canlı yayınları") { onOpen("Canlı Yayın") } }
        item { SectionCard("Notlarım", "Kişisel notlarını düzenle") { onOpen("Notlarım") } }
        item { SectionCard("Geçmişlerim", "İşlem ve takip geçmişin") { onOpen("Geçmişlerim") } }
        item { SectionCard("Ramazanlarım", "Ramazan günlerini ve kayıtlarını takip et") { onOpen("Ramazanlarım") } }
        item { SectionCard("Farz Namazlarımın Tesbihatları", "Beş vakit namazın tesbihat sayaçları") { onOpen("Farz Namazlarımın Tesbihatları") } }
        item { SectionCard("Takvimim", "Hicrî ve miladî günler, özel günler") { onOpen("Takvimim") } }
        item { SectionCard("Ayarlarım", "Tema ve uygulama tercihleri") { onOpen("Ayarlarım") } }
        item { SectionCard("Başlık Görünümleri", "Bölüm simgelerini görsel veya yazı olarak kişiselleştir") { onOpen("Başlık Görünümleri") } }
        item { SectionCard("Widget İşlem Geçmişi", "Widget onaylarını, retleri ve geri alınabilir işlemleri görüntüle") { onOpen("Widget İşlem Geçmişi") } }
        item {
            Text(
                "Vakitler konumuna göre hesaplanır. Konum izni verilmeden gerçek vakit gösterilmez.",
                color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, onClick: () -> Unit) {
    val symbol = when (title) {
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("section-$title"),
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

internal val settingsGroups = listOf(
    "VAKİT KARTLARI ARAYÜZ AYARI" to "Kart tasarımı, renkleri ve vakit tercihleri",
    "AD DÜZENLEME" to "Vakit adları ve başlık görünümleri",
    "SAYAÇ DÜZENLEME" to "Namaz, oruç, zikir ve hatim takipleri",
    "GENEL GÖRÜNÜM" to "Yazı, görsel yakınlaştırma ve uygulama teması",
    "BİLDİRİMLER" to "Vakit hatırlatmaları, ses ve titreşim",
    "YEDEKLEME" to "Verileri yedekle ve geri yükle"
)

@Composable
private fun SettingsGroupRow(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.76f), fontSize = 12.sp)
            }
            Text("›", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SettingsScreen(context: Context, themeId: String, onThemeChange: (String) -> Unit, textScale: Float, imageScale: Float, onTextScaleChange: (Float) -> Unit, onImageScaleChange: (Float) -> Unit, category: String?, onCategoryChange: (String?) -> Unit, onOpenSection: (String) -> Unit, onBack: () -> Unit) {
    val appPreferences = remember {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE)
    }
    var gridSize by remember {
        mutableStateOf(appPreferences.getString("grid_size", "large") ?: "large")
    }
    var madhab by remember { mutableStateOf(appPreferences.getString("madhab", "HANAFI") ?: "HANAFI") }
    var gridColumns by remember { mutableIntStateOf(appPreferences.getInt("grid_columns", 5).coerceIn(3, 5)) }
    val notificationPrefs = remember {
        context.getSharedPreferences("ibadet_notification_preferences", Context.MODE_PRIVATE)
    }
    val prayerNames = PrayerScheduleOrder.load(context)
    var displayOrder by remember { mutableStateOf(PrayerScheduleOrder.load(context)) }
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
    val listState = rememberLazyListState()
    LaunchedEffect(category) { listState.scrollToItem(0) }
    LazyColumn(
        Modifier.fillMaxSize().testTag("settings-list"),
        state = listState,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text(category ?: "Ayarlarım", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }
        when (category) {
            null -> items(settingsGroups, key = { it.first }) { (title, subtitle) ->
                SettingsGroupRow(title, subtitle) { onCategoryChange(title) }
            }
            "VAKİT KARTLARI ARAYÜZ AYARI" -> {
                item { SettingsGroupRow("Kart Tasarımı", "5+5+5 düzeni ve 15 renk kombinasyonu") { onOpenSection("Kart Tasarımı") } }
        item {
            Spacer(Modifier.height(10.dp))
            Text("İKİNDİ HESAPLAMA YÖNTEMİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = madhab == "HANAFI", onClick = {
                    madhab = "HANAFI"
                    appPreferences.edit().putString("madhab", madhab).apply()
                    PrayerAlarmScheduler.schedule(context)
                    PrayerWidgetProvider.refreshAll(context)
                })
                Text("Hanefî", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                Spacer(Modifier.width(10.dp))
                RadioButton(selected = madhab == "SHAFI", onClick = {
                    madhab = "SHAFI"
                    appPreferences.edit().putString("madhab", madhab).apply()
                    PrayerAlarmScheduler.schedule(context)
                    PrayerWidgetProvider.refreshAll(context)
                })
                Text("Şâfiî", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
            }
            Text("Türkiye hesaplama yöntemi korunur; yalnızca ikindi vakti mezhep tercihine göre değişir.", color = Muted, fontSize = 11.sp)
        }
        item {
            Text("VAKİT SIRALAMASI", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("Okları kullanarak vakitleri istediğin sıraya taşı. Bu sıra widget ve bildirim listesine uygulanır. Ana ekrandaki 5+5+5 düzeni korunur.", color = Muted, fontSize = 12.sp)
            displayOrder.forEachIndexed { index, prayer ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${index + 1}.  $prayer", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    OutlinedButton(
                        onClick = {
                            displayOrder = PrayerScheduleOrder.move(displayOrder, index, -1)
                            PrayerScheduleOrder.save(context, displayOrder)
                        },
                        enabled = index > 0,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text("↑") }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = {
                            displayOrder = PrayerScheduleOrder.move(displayOrder, index, 1)
                            PrayerScheduleOrder.save(context, displayOrder)
                        },
                        enabled = index < displayOrder.lastIndex,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) { Text("↓") }
                }
            }
        }
            }
            "AD DÜZENLEME" -> {
                item { SettingsGroupRow("Vakit Adları", "15 vakit kartının başlığını düzenle") { onOpenSection("Vakit Adları") } }
                item { SettingsGroupRow("Başlık Görünümleri", "Bölümlerin simge ve yazı görünümü") { onOpenSection("Başlık Görünümleri") } }
            }
            "SAYAÇ DÜZENLEME" -> {
                items(listOf("Namazlarım", "Oruçlarım", "Zikirlerim", "Hatimlerim", "Allah", "Farz Namazlarımın Tesbihatları")) { section ->
                    SettingsGroupRow(section, "Sayaç ve takip kayıtlarını düzenle") { onOpenSection(section) }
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
            }
            "GENEL GÖRÜNÜM" -> {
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
            }
            "BİLDİRİMLER" -> {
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
            "YEDEKLEME" -> {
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
            }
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
    BackHandler(enabled = page > 0) { onPageChange(page - 1) }
    val namazCategories = widgetPrayerCategories
    var selectedNamazCategory by remember(title, initialItem) {
        mutableStateOf(if (title == "Namazlarım") widgetPrayerCategoryForItem(initialItem.orEmpty()) else "Genel")
    }
    var namazMenuExpanded by remember { mutableStateOf(false) }
    val trackingKey = if (title == "Namazlarım" && selectedNamazCategory != "Genel") "$title • $selectedNamazCategory" else title
    LaunchedEffect(selectedNamazCategory) { if (title == "Namazlarım") onPageChange(0) }
    val gridSize = remember(title) {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getString("grid_size", "large") ?: "large"
    }
    val cellSize = if (gridSize == "compact") 52.dp else 58.dp
    val gridColumns = remember(title) {
        context.getSharedPreferences("ibadet_preferences", Context.MODE_PRIVATE).getInt("grid_columns", 5).coerceIn(3, 5)
    }
    val trackingPrefs = remember(context) { context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE) }
    var sessionRevision by remember { mutableIntStateOf(0) }
    val sectionDoneCount = trackingPrefs.getStringSet("completed", emptySet()).orEmpty().count { it.startsWith("$trackingKey:") }
    val activeTrackingSession = CounterHistoryStore.session(context, trackingKey, "Genel")
    var fastingTarget by remember { mutableIntStateOf(trackingPrefs.getInt("fasting_target", 0)) }
    var fastingTargetInput by remember { mutableStateOf(if (fastingTarget > 0) fastingTarget.toString() else "") }
    val first = page * 100 + 1
    val totalTarget = if (title == "Hatimlerim") 604 else Int.MAX_VALUE
    val pageTotal = if (title == "Hatimlerim") (totalTarget - first + 1).coerceIn(0, 100) else 100
    val numbers = (first until (first + pageTotal)).toList()
    val safeCompleted = if (title == "Hatimlerim") completedCount.coerceAtMost(totalTarget) else completedCount
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text(if (title == "Hatimlerim") "Tamamlanan sayfa: $safeCompleted / 604" else "Tamamlanan toplam: $completedCount", color = Emerald, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Bu sayfa", color = Muted, fontSize = 12.sp)
            Text("${if (title == "Namazlarım") numbers.count { isDone(trackingKey, it) } else pageCompletedCount} / $pageTotal", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = if (pageTotal == 0) 0f else (if (title == "Namazlarım") numbers.count { isDone(trackingKey, it) } else pageCompletedCount).coerceAtMost(pageTotal) / pageTotal.toFloat(),
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        )
        Spacer(Modifier.height(7.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                Text("OTURUM TAKİBİ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                if (activeTrackingSession != null) {
                    Text("Başlangıç: " + activeTrackingSession.startValue + " • Şu an: " + activeTrackingSession.currentValue, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    Text("Toplam + " + activeTrackingSession.plusTotal + " • Toplam − " + activeTrackingSession.minusTotal, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    TextButton(onClick = { CounterHistoryStore.finishSession(context, trackingKey, "Genel"); sessionRevision++; AllahDhikrWidgetProvider.refreshAll(context) }) { Text("Oturumu bitir") }
                } else {
                    Text("Oturum henüz başlatılmadı. Ara versen de oturum açık kaldığı sürece devam eder.", color = Muted, fontSize = 11.sp)
                    TextButton(onClick = { CounterHistoryStore.startSession(context, trackingKey, "Genel", sectionDoneCount); sessionRevision++; AllahDhikrWidgetProvider.refreshAll(context) }) { Text("Oturumu başlat / sürdür") }
                }
            }
        }
        if (sessionRevision >= 0) Text("Seçtiğin kutular bu telefona kaydedilir.", color = Muted, fontSize = 12.sp)
        if (title == "Namazlarım") {
            Box {
                OutlinedButton(onClick = { namazMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Namaz kategorisi: $selectedNamazCategory")
                }
                DropdownMenu(
                    expanded = namazMenuExpanded,
                    onDismissRequest = { namazMenuExpanded = false },
                    modifier = Modifier.heightIn(max = 420.dp)
                ) {
                    namazCategories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category) },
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
            Spacer(Modifier.height(8.dp))
            Text("ORUÇ HEDEFİ", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = fastingTargetInput,
                    onValueChange = { fastingTargetInput = it.filter { char -> char.isDigit() }.take(6) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Toplam gün hedefi") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Button(onClick = {
                    val target = fastingTargetInput.toIntOrNull() ?: 0
                    fastingTarget = target.coerceAtLeast(0)
                    trackingPrefs.edit().putInt("fasting_target", fastingTarget).apply()
                }, enabled = fastingTargetInput.isNotBlank()) { Text("Kaydet") }
            }
            if (fastingTarget > 0) {
                Text("İşaretlenen: ${completedCount.coerceAtMost(fastingTarget)} / $fastingTarget gün", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                LinearProgressIndicator(
                    progress = completedCount.coerceAtMost(fastingTarget) / fastingTarget.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(numbers) { number ->
                val done = isDone(trackingKey, number)
                Box(
                    Modifier.size(cellSize)
                        .background(if (done) Emerald else MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp))
                        .border(1.dp, if (done) Emerald else Color(0xFFE1E8E5), RoundedCornerShape(9.dp))
                        .clickable { onToggle(trackingKey, number) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(number.toString(), color = if (done) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = if (gridSize == "compact") 12.sp else 14.sp)
                        if (done) Text("✓", color = Color.White, fontSize = 11.sp, lineHeight = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { if (page > 0) onPageChange(page - 1) }, enabled = page > 0, modifier = Modifier.weight(1f)) { Text("Önceki 100") }
            Text("${page + 1}. sayfa", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Button(onClick = { onPageChange(page + 1) }, enabled = title != "Hatimlerim" || page < 6, modifier = Modifier.weight(1f)) { Text("Sonraki 100") }
        }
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
