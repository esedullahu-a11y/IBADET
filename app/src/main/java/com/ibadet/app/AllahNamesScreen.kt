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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import java.text.NumberFormat

internal const val ALLAH_DHIKR_BASELINE = 4_335_660
private fun formatAllahCount(value: Int): String = NumberFormat.getIntegerInstance(Locale("tr", "TR")).format(value)
private data class AllahName(val name: String, val arabic: String, val meaning: String, val source: String, val aliases: List<String> = listOf(name.substringAfterLast("-").trim()))

private val traditionalAllahNames = listOf(
    AllahName("Allah","اللّٰه","Bütün övgü ve ibadetlere lâyık yüce varlığın özel adı.","Tâhâ 20/8; İsrâ 17/110", listOf("Allah","Allahu")),
    AllahName("Er-Rahmân","الرَّحْمَٰن","Rahmeti bütün varlıkları kuşatan.","İsrâ 17/110; Fâtiha 1/1"),
    AllahName("Er-Rahîm","الرَّحِيم","Merhameti ve lütfu sürekli olan.","Fâtiha 1/1–3"),
    AllahName("El-Melik","الْمَلِك","Mülkün ve hükümranlığın sahibi.","Tâhâ 20/114; Haşr 59/23"),
    AllahName("El-Kuddûs","الْقُدُّوس","Her türlü eksiklikten münezzeh.","Haşr 59/23; Cuma 62/1"),
    AllahName("Es-Selâm","السَّلَام","Esenliğin kaynağı, kusurdan uzak olan.","Haşr 59/23"),
    AllahName("El-Mü’min","الْمُؤْمِن","Güven veren ve emniyete kavuşturan.","Haşr 59/23", listOf("Mumin","Mümin")),
    AllahName("El-Müheymin","الْمُهَيْمِن","Her şeyi gözetip koruyan.","Haşr 59/23", listOf("Muheymin")),
    AllahName("El-Azîz","الْعَزِيز","Mutlak güç ve izzet sahibi.","Haşr 59/23", listOf("Aziz")),
    AllahName("El-Cebbâr","الْجَبَّار","İradesi karşı konulmaz; eksikleri ıslah eden.","Haşr 59/23", listOf("Cebbar")),
    AllahName("El-Mütekebbir","الْمُتَكَبِّر","Yücelik ve büyüklükte eşsiz.","Haşr 59/23", listOf("Mutekebbir")),
    AllahName("El-Hâlık","الْخَالِق","Her şeyi takdirine uygun yaratan.","Haşr 59/24", listOf("Halik")),
    AllahName("El-Bâri’","الْبَارِئ","Varlıkları örneksiz ve uyumlu yaratan.","Haşr 59/24", listOf("Bari")),
    AllahName("El-Musavvir","الْمُصَوِّر","Varlıklara şekil ve özellik veren.","Haşr 59/24"),
    AllahName("El-Gaffâr","الْغَفَّار","Günahları tekrar tekrar bağışlayan.","Nûh 71/10", listOf("Gaffar")),
    AllahName("El-Kahhâr","الْقَهَّار","Her şeye üstün gelen mutlak kudret sahibi.","Yûsuf 12/39", listOf("Kahhar")),
    AllahName("El-Vehhâb","الْوَهَّاب","Karşılıksız ve bol bol bağışlayan.","Sâd 38/9", listOf("Vehhab")),
    AllahName("Er-Rezzâk","الرَّزَّاق","Bütün canlıların rızkını veren.","Zâriyât 51/58", listOf("Rezzak")),
    AllahName("El-Fettâh","الْفَتَّاح","Hükmeden ve hayır kapılarını açan.","Sebe’ 34/26", listOf("Fettah")),
    AllahName("El-Alîm","الْعَلِيم","Her şeyi hakkıyla bilen.","Bakara 2/29; Haşr 59/22", listOf("Alim")),
    AllahName("El-Kâbıd","الْقَابِض","Dilediğinde daraltan.","Bakara 2/245; geleneksel listede", listOf("Kabid")),
    AllahName("El-Bâsıt","الْبَاسِط","Dilediğinde genişlik ve bolluk veren.","Bakara 2/245; geleneksel listede", listOf("Basit")),
    AllahName("El-Hâfıd","الْخَافِض","Dereceleri hikmetiyle alçaltan.","Geleneksel 99'luk tertip", listOf("Hafid")),
    AllahName("Er-Râfi’","الرَّافِع","Dereceleri yükselten.","Âl-i İmrân 3/55; geleneksel tertip", listOf("Rafi")),
    AllahName("El-Muizz","الْمُعِزّ","İzzet ve şeref veren.","Âl-i İmrân 3/26"),
    AllahName("El-Müzill","الْمُذِلّ","Dilediğini zillete düşüren.","Âl-i İmrân 3/26", listOf("Muzill")),
    AllahName("Es-Semî’","السَّمِيع","Her şeyi işiten.","Bakara 2/127", listOf("Semi")),
    AllahName("El-Basîr","الْبَصِير","Her şeyi gören.","Şûrâ 42/11", listOf("Basir")),
    AllahName("El-Hakem","الْحَكَم","Mutlak hüküm sahibi.","En’âm 6/114; geleneksel tertip"),
    AllahName("El-Adl","الْعَدْل","Mutlak adalet sahibi.","En’âm 6/115; anlam bakımından"),
    AllahName("El-Latîf","اللَّطِيف","Kullarına lütufla muamele eden, incelikleri bilen.","En’âm 6/103; Mülk 67/14", listOf("Latif")),
    AllahName("El-Habîr","الْخَبِير","Her şeyin iç yüzünden haberdar.","En’âm 6/18", listOf("Habir")),
    AllahName("El-Halîm","الْحَلِيم","Cezalandırmakta acele etmeyen.","Bakara 2/225", listOf("Halim")),
    AllahName("El-Azîm","الْعَظِيم","Azameti sonsuz olan.","Bakara 2/255", listOf("Azim")),
    AllahName("El-Gafûr","الْغَفُور","Bağışlaması bol olan.","Zümer 39/53", listOf("Gafur")),
    AllahName("Eş-Şekûr","الشَّكُور","Az amele çok karşılık veren.","Fâtır 35/30", listOf("Sekur","Şekur")),
    AllahName("El-Aliyy","الْعَلِيّ","Yücelerin yücesi.","Bakara 2/255", listOf("Ali","Aliyy")),
    AllahName("El-Kebîr","الْكَبِير","Büyüklüğü sınırsız olan.","Ra’d 13/9", listOf("Kebir")),
    AllahName("El-Hafîz","الْحَفِيظ","Her şeyi koruyup gözeten.","Hûd 11/57", listOf("Hafiz")),
    AllahName("El-Mukît","الْمُقِيت","Her varlığın ihtiyacını gözetip karşılayan.","Nisâ 4/85", listOf("Mukit")),
    AllahName("El-Hasîb","الْحَسِيب","Hesaba çeken ve kullarına yeten.","Nisâ 4/6; Ahzâb 33/39", listOf("Hasib")),
    AllahName("El-Celîl","الْجَلِيل","Ululuk ve yücelik sahibi.","Rahmân 55/27 ile anlam bağı", listOf("Celil")),
    AllahName("El-Kerîm","الْكَرِيم","İkramı ve cömertliği bol olan.","İnfitâr 82/6", listOf("Kerim")),
    AllahName("Er-Rakîb","الرَّقِيب","Her an gözeten.","Nisâ 4/1", listOf("Rakib")),
    AllahName("El-Mücîb","الْمُجِيب","Dualara karşılık veren.","Hûd 11/61", listOf("Mucib")),
    AllahName("El-Vâsi’","الْوَاسِع","Rahmeti ve ilmi her şeyi kuşatan.","Bakara 2/115", listOf("Vasi")),
    AllahName("El-Hakîm","الْحَكِيم","Her işi hikmetli olan.","Bakara 2/32", listOf("Hakim")),
    AllahName("El-Vedûd","الْوَدُود","Kullarını seven ve sevilmeye lâyık olan.","Hûd 11/90; Bürûc 85/14", listOf("Vedud")),
    AllahName("El-Mecîd","الْمَجِيد","Şanı ve şerefi yüce olan.","Hûd 11/73; Bürûc 85/15", listOf("Mecid")),
    AllahName("El-Bâis","الْبَاعِث","Ölüleri diriltip kaldıran.","Hac 22/7; geleneksel tertip", listOf("Bais")),
    AllahName("Eş-Şehîd","الشَّهِيد","Her şeye şahit olan.","Fussilet 41/53", listOf("Sehid","Şehid")),
    AllahName("El-Hakk","الْحَقّ","Varlığı ve ilâhlığı gerçek olan.","Hac 22/6", listOf("Hak")),
    AllahName("El-Vekîl","الْوَكِيل","Kendisine güvenilip dayanılan.","Âl-i İmrân 3/173", listOf("Vekil")),
    AllahName("El-Kaviyy","الْقَوِيّ","Kudreti tam ve sonsuz olan.","Hûd 11/66", listOf("Kaviyy")),
    AllahName("El-Metîn","الْمَتِين","Kudreti sarsılmaz olan.","Zâriyât 51/58", listOf("Metin")),
    AllahName("El-Veliyy","الْوَلِيّ","Müminlerin dostu ve yardımcısı.","Şûrâ 42/28", listOf("Veliyy")),
    AllahName("El-Hamîd","الْحَمِيد","Her türlü hamde lâyık olan.","İbrâhîm 14/8", listOf("Hamid")),
    AllahName("El-Muhsî","الْمُحْصِي","Her şeyi tek tek bilen ve sayan.","Cin 72/28; Talâk 65/12", listOf("Muhsi")),
    AllahName("El-Mübdi’","الْمُبْدِئ","Yaratmayı ilk kez başlatan.","Yûnus 10/4; Bürûc 85/13", listOf("Mubdi")),
    AllahName("El-Muîd","الْمُعِيد","Yaratmayı tekrar eden.","Bürûc 85/13", listOf("Muid")),
    AllahName("El-Muhyî","الْمُحْيِي","Hayat veren.","Rûm 30/50", listOf("Muhyi")),
    AllahName("El-Mümît","الْمُمِيت","Ölümü yaratan.","Hadîd 57/2; A’râf 7/158", listOf("Mumit")),
    AllahName("El-Hayy","الْحَيّ","Daima diri olan.","Bakara 2/255; Âl-i İmrân 3/2", listOf("Hayy")),
    AllahName("El-Kayyûm","الْقَيُّوم","Varlığı kendinden, her şeyi ayakta tutan.","Bakara 2/255", listOf("Kayyum")),
    AllahName("El-Vâcid","الْوَاجِد","Hiçbir şeye muhtaç olmayan.","Geleneksel 99'luk tertip", listOf("Vacid")),
    AllahName("El-Mâcid","الْمَاجِد","Şanı, keremi ve yüceliği büyük olan.","Geleneksel 99'luk tertip", listOf("Macid")),
    AllahName("El-Vâhid","الْوَاحِد","Bir ve tek olan.","Ra’d 13/16", listOf("Vahid")),
    AllahName("Es-Samed","الصَّمَد","Her şey kendisine muhtaç, kendisi hiçbir şeye muhtaç olmayan.","İhlâs 112/2", listOf("Samed")),
    AllahName("El-Kâdir","الْقَادِر","Her şeye gücü yeten.","En’âm 6/65", listOf("Kadir")),
    AllahName("El-Muktedir","الْمُقْتَدِر","Kudreti her şeye yeten.","Kehf 18/45", listOf("Muktedir")),
    AllahName("El-Mukaddim","الْمُقَدِّم","Dilediğini öne alan.","Hadislerde dua lafzı", listOf("Mukaddim")),
    AllahName("El-Muahhir","الْمُؤَخِّر","Dilediğini geriye bırakan.","Hadislerde dua lafzı", listOf("Muahhir")),
    AllahName("El-Evvel","الْأَوَّل","Başlangıcı olmayan.","Hadîd 57/3", listOf("Evvel")),
    AllahName("El-Âhir","الْآخِر","Sonu olmayan.","Hadîd 57/3", listOf("Ahir")),
    AllahName("Ez-Zâhir","الظَّاهِر","Varlığı delilleriyle apaçık olan.","Hadîd 57/3", listOf("Zahir")),
    AllahName("El-Bâtın","الْبَاطِن","Her şeyin iç yüzünü bilen.","Hadîd 57/3", listOf("Batin")),
    AllahName("El-Vâlî","الْوَالِي","Kâinatı yöneten ve idare eden.","Ra’d 13/11; geleneksel tertip", listOf("Vali")),
    AllahName("El-Müteâlî","الْمُتَعَالِي","Her türlü noksanlıktan çok yüce olan.","Ra’d 13/9", listOf("Muteali")),
    AllahName("El-Berr","الْبَرّ","İyiliği ve ihsanı bol olan.","Tûr 52/28", listOf("Berr")),
    AllahName("Et-Tevvâb","التَّوَّاب","Tövbeleri çokça kabul eden.","Bakara 2/37", listOf("Tevvab")),
    AllahName("El-Müntekim","الْمُنْتَقِم","Adaletiyle karşılık veren.","Secde 32/22", listOf("Muntekim")),
    AllahName("El-Afüvv","الْعَفُوّ","Günahları silip affeden.","Nisâ 4/99", listOf("Afuww","Afu")),
    AllahName("Er-Raûf","الرَّؤُوف","Şefkati ve merhameti çok olan.","Bakara 2/143", listOf("Rauf")),
    AllahName("Mâlikü’l-Mülk","مَالِكُ الْمُلْك","Mülkün gerçek sahibi.","Âl-i İmrân 3/26", listOf("Malikul Mulk","Malikulmulk")),
    AllahName("Zü’l-Celâli ve’l-İkrâm","ذُو الْجَلَالِ وَالْإِكْرَام","Azamet ve ikram sahibi.","Rahmân 55/27", listOf("Zul Celali Vel Ikram")),
    AllahName("El-Muksit","الْمُقْسِط","Adaletle hükmeden.","Geleneksel 99'luk tertip", listOf("Muksit")),
    AllahName("El-Câmi’","الْجَامِع","İnsanları kıyamet günü bir araya toplayan.","Âl-i İmrân 3/9", listOf("Cami")),
    AllahName("El-Ganî","الْغَنِيّ","Hiçbir şeye muhtaç olmayan.","Bakara 2/263", listOf("Gani")),
    AllahName("El-Muğnî","الْمُغْنِي","Dilediğini zengin eden.","Tevbe 9/28; anlam olarak", listOf("Mugni")),
    AllahName("El-Mâni’","الْمَانِع","Hikmetiyle engelleyen ve koruyan.","Hadislerde dua lafzı", listOf("Mani")),
    AllahName("Ed-Dârr","الضَّار","Hikmeti gereği sıkıntıyı da yaratan.","Geleneksel 99'luk tertip", listOf("Darr")),
    AllahName("En-Nâfi’","النَّافِع","Fayda ve hayır veren.","Geleneksel 99'luk tertip", listOf("Nafi")),
    AllahName("En-Nûr","النُّور","Gökleri ve yeri aydınlatan, hidayet nuru veren.","Nûr 24/35", listOf("Nur")),
    AllahName("El-Hâdî","الْهَادِي","Doğru yola ileten.","Hac 22/54", listOf("Hadi")),
    AllahName("El-Bedî’","الْبَدِيع","Örneksiz ve eşsiz yaratan.","Bakara 2/117", listOf("Bedi")),
    AllahName("El-Bâkî","الْبَاقِي","Varlığının sonu olmayan.","Rahmân 55/27 ile anlam", listOf("Baki")),
    AllahName("El-Vâris","الْوَارِث","Her şey yok olduktan sonra bâki kalan.","Hicr 15/23", listOf("Varis")),
    AllahName("Er-Reşîd","الرَّشِيد","Doğru yolu gösteren.","Geleneksel 99'luk tertip", listOf("Resid")),
    AllahName("Es-Sabûr","الصَّبُور","Cezalandırmakta acele etmeyen.","Geleneksel 99'luk tertip", listOf("Sabur"))
)

private val additionalQuranNames = listOf(
    AllahName("El-Ehad","الْأَحَد","Eşi ve benzeri olmayan, mutlak bir olan.","İhlâs 112/1", listOf("Ehad")),
    AllahName("El-A’lâ","الْأَعْلَى","En yüce olan.","A’lâ 87/1", listOf("Ala")),
    AllahName("El-Ekrem","الْأَكْرَم","En cömert ve kerem sahibi olan.","Alak 96/3", listOf("Ekrem")),
    AllahName("El-Kâhir","الْقَاهِر","Her şey üzerinde mutlak hâkim olan.","En’âm 6/18", listOf("Kahir")),
    AllahName("El-Karîb","الْقَرِيب","Kullarına yakın olan.","Hûd 11/61", listOf("Karib")),
    AllahName("El-Hafiyy","الْحَفِيّ","Lütuf ve iyiliği bol olan.","Meryem 19/47", listOf("Hafiyy")),
    AllahName("El-Fâtır","فَاطِر","Gökleri ve yeri yoktan var eden.","Fâtır 35/1", listOf("Fatir")),
    AllahName("El-Gâfir","الْغَافِر","Günahları bağışlayan.","Gâfir 40/3", listOf("Gafir")),
    AllahName("Kâbilü’t-Tevbe","قَابِلِ التَّوْب","Tövbeyi kabul eden.","Gâfir 40/3", listOf("Kabilut Tevbe","Kabiluttevbe")),
    AllahName("Şedîdü’l-İkâb","شَدِيدُ الْعِقَاب","Adaletle karşılık vermesi çetin olan.","Gâfir 40/3", listOf("Şedidul Ikab","Şedidül Ikab")),
    AllahName("Zü’t-Tavl","ذِي الطَّوْل","Lütuf, ihsan ve geniş nimet sahibi.","Gâfir 40/3", listOf("Zut Tavl","Züt Tavl")),
    AllahName("El-Kâfî","الْكَافِي","Kuluna yeten.","Zümer 39/36", listOf("Kafi")),
    AllahName("El-Mevlâ","الْمَوْلَى","Müminlerin velisi ve yardımcısı.","Hac 22/78", listOf("Mevla")),
    AllahName("En-Nasîr","النَّصِير","Yardım eden ve destek olan.","Hac 22/78", listOf("Nasir")),
    AllahName("El-Muhît","الْمُحِيط","İlmi ve kudretiyle her şeyi kuşatan.","Nisâ 4/126", listOf("Muhit")),
    AllahName("El-Müsteân","الْمُسْتَعَان","Kendisinden yardım istenen.","Enbiyâ 21/112", listOf("Mustean"))
)

private val additionalHadithNames = listOf(
    AllahName("El-Vitr","الْوِتْر","Tek olan; teki seven.","Buhârî, Daavât, 68", listOf("Vitr")),
    AllahName("El-Cemîl","الْجَمِيل","Güzelliğin sahibi.","Müslim, Îmân, 147", listOf("Cemil")),
    AllahName("Es-Sübbûh","السُّبُّوح","Her türlü noksanlıktan münezzeh ve yüceltilen.","Müslim, Salât, 223", listOf("Subbuh","Subbuh")),
    AllahName("Mukallibü’l-Kulûb","مُقَلِّبُ الْقُلُوب","Kalpleri hâlden hâle çeviren.","Buhârî, Kader, 14; Tevhîd, 11", listOf("Mukallibul Kulub")),
    AllahName("Musarrifü’l-Kulûb","مُصَرِّفُ الْقُلُوب","Kalpleri dilediği yöne yönelten.","Buhârî, Kader, 14; Tevhîd, 11", listOf("Musarriful Kulub")),
    AllahName("Rab","الرَّبّ","Yaratan, sahip olan ve terbiye edip yöneten.","Kur’an'da çok sayıda ayet ve hadis", listOf("Rab","Rabbim"))
)

internal fun widgetAllahNameOptions(): List<String> =
    (traditionalAllahNames + additionalQuranNames + additionalHadithNames).map { it.name }.distinct()

@Composable
fun AllahNamesScreen(context: Context, initialItem: String? = null, onBack: () -> Unit) {
    val prefs = remember { context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE) }
    val allNames = remember { traditionalAllahNames + additionalQuranNames + additionalHadithNames }
    var selected by remember(initialItem) {
        mutableStateOf(allNames.firstOrNull { it.name == initialItem } ?: traditionalAllahNames.first())
    }
    var counts by remember { mutableStateOf(allNames.associate { it.name to prefs.getInt("dhikr_" + it.name, ALLAH_DHIKR_BASELINE) }) }
    var targets by remember { mutableStateOf(allNames.associate { it.name to prefs.getInt("target_dhikr_" + it.name, 0) }) }
    LaunchedEffect(allNames) {
        allNames.forEach { CounterHistoryStore.beginVisit(context, "Zikirlerim", it.name) }
    }
    var sessionRevision by remember { mutableIntStateOf(0) }
    val selectedCount = counts[selected.name] ?: ALLAH_DHIKR_BASELINE
    val activeSession = remember(selected.name, sessionRevision) { CounterHistoryStore.session(context, "Zikirlerim", selected.name) }
    var voiceStatus by remember { mutableStateOf("Bir isim seç, ardından sesli sayımı başlat.") }
    var voiceListening by remember { mutableStateOf(false) }
    var hasMicPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var lastVoicePhrase by remember { mutableStateOf("") }
    var lastVoicePhraseAt by remember { mutableLongStateOf(0L) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        voiceStatus = if (granted) "Mikrofon izni verildi. Sesli sayabilirsin." else "Mikrofon izni verilmedi; elle sayım açık."
    }
    DisposableEffect(Unit) {
        onDispose { recognizer?.cancel(); recognizer?.destroy(); recognizer = null }
    }
    fun saveCount(entry: AllahName, value: Int) {
        val next = value.coerceAtLeast(0)
        val before = counts[entry.name] ?: ALLAH_DHIKR_BASELINE
        counts = counts + (entry.name to next)
        prefs.edit().putInt("dhikr_" + entry.name, next).apply()
        CounterHistoryStore.recordChange(context, "Zikirlerim", entry.name, before, next, source = "APP")
        sessionRevision++
        AllahDhikrWidgetProvider.refreshAll(context)
    }
    fun normalize(value: String): String = value.lowercase(Locale("tr","TR"))
        .replace("ı","i").replace("â","a").replace("î","i").replace("û","u").replace("ü","u").replace("ö","o").replace("ş","s").replace("ç","c").replace("ğ","g")
        .replace("’","").replace("'","").replace("-","").replace(" ","")
    fun startVoice(entry: AllahName) {
        if (!hasMicPermission) { micPermission.launch(Manifest.permission.RECORD_AUDIO); return }
        if (Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            voiceStatus = "Bu cihazda çevrimdışı konuşma hizmeti bulunamadı. Türkçe çevrimdışı dil paketini yükle veya elle say."
            return
        }
        runCatching {
            recognizer?.destroy()
            val active = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = active
            active.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Dinliyorum… ${entry.aliases.first()} de." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { /* Restart after each recognition result. */ }
                override fun onError(error: Int) {
                    if (voiceListening && recognizer === active && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        active.cancel()
                        active.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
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
                    val heard = normalize(phrase)
                    val now = System.currentTimeMillis()
                    val duplicateResult = heard.isNotBlank() && heard == lastVoicePhrase && now - lastVoicePhraseAt < 1400L
                    if (heard.isNotBlank() && !duplicateResult) {
                        lastVoicePhrase = heard
                        lastVoicePhraseAt = now
                    }
                    val alias = if (duplicateResult) null else entry.aliases.firstOrNull { heard.contains(normalize(it)) }
                        ?: entry.name.removePrefix("El-").removePrefix("Er-").removePrefix("Es-").removePrefix("Et-")
                            .let { candidate -> candidate.takeIf { heard.contains(normalize(it)) } }
                    if (alias != null) {
                        val normalizedAlias = normalize(alias)
                        val occurrences = Regex("(?<![a-z0-9])" + Regex.escape(normalizedAlias) + "(?![a-z0-9])")
                            .findAll(heard).count().coerceAtLeast(1)
                        saveCount(entry, (counts[entry.name] ?: 0) + occurrences)
                        voiceStatus = "Tanınan: ${entry.name} • $occurrences tekrar sayıldı. Dinliyorum…"
                    } else if (phrase.isNotBlank()) {
                        voiceStatus = "Tanınan söz: $phrase • Dinlemeye devam ediyorum…"
                    }
                    if (voiceListening && recognizer === active) active.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    })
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
            active.startListening(intent)
        }.onFailure {
            voiceListening = false
            voiceStatus = "Sesli sayım başlatılamadı: ${it.message}"
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text("Allah", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Text("Allah'ın güzel isimleri ve hadislerde bildirilen diğer isim/nitelemeler.", color = Color(0xFF71847E), fontSize = 12.sp)
            Text("Meşhur 99'luk tertip bütün ilâhî isimlerin sayısını sınırlamaz; kaynaklarda farklı tertipler bulunur.", color = Color(0xFF71847E), fontSize = 11.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SEÇİLİ İSİM", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(selected.arabic, color = MaterialTheme.colorScheme.primary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text(selected.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(selected.meaning, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    Text("Kaynak: ${selected.source}", color = Color(0xFF71847E), fontSize = 10.sp)
                    val visit = CounterHistoryStore.visit(context, "Zikirlerim", selected.name)
                    val target = targets[selected.name] ?: 0
                    Text("Tamamlanan sayı: ${formatAllahCount(selectedCount)}", color = MaterialTheme.colorScheme.primary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Hedeflenen sayı: ${formatAllahCount(target)} • Tamamlanmayan sayı: ${formatAllahCount((target - selectedCount).coerceAtLeast(0))}", color = Color(0xFF71847E), fontSize = 11.sp)
                    Text("Şu an okunan sayı: ${formatAllahCount(visit.currentVisitCount)}", color = Color(0xFF71847E), fontSize = 11.sp)
                    OutlinedTextField(
                        value = target.toString(),
                        onValueChange = { raw ->
                            val next = raw.filter { it.isDigit() }.toIntOrNull() ?: 0
                            targets = targets + (selected.name to next)
                            prefs.edit().putInt("target_dhikr_" + selected.name, next).apply()
                        },
                        label = { Text("Hedeflenen toplam") },
                        singleLine = true,
                        modifier = Modifier.width(170.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { saveCount(selected, (counts[selected.name] ?: ALLAH_DHIKR_BASELINE) - 1) }) { Text("− 1") }
                        Button(onClick = { saveCount(selected, (counts[selected.name] ?: ALLAH_DHIKR_BASELINE) + 1) }) { Text("+ 1") }
                        OutlinedButton(onClick = { startVoice(selected) }, enabled = !voiceListening) { Text(if (hasMicPermission) "Sesli say" else "Mikrofon izni") }
                        OutlinedButton(onClick = { recognizer?.cancel(); recognizer?.destroy(); recognizer = null; voiceListening = false; voiceStatus = "Sesli sayım durduruldu." }, enabled = voiceListening) { Text("Durdur") }
                    }
                    Text(voiceStatus, color = Color(0xFF71847E), fontSize = 11.sp)
                }
            }
        }
        item { Text("ESMÂ-İ HÜSNÂ • ${traditionalAllahNames.size} İSİM", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        items(traditionalAllahNames, key = { it.name }) { entry ->
            val count = counts[entry.name] ?: ALLAH_DHIKR_BASELINE
            Card(modifier = Modifier.fillMaxWidth().clickable { selected = entry }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (selected.name == entry.name) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(entry.arabic, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                        Text(entry.meaning, color = Color(0xFF71847E), fontSize = 11.sp)
                    }
                    Text(formatAllahCount(count), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text("KUR’AN’DA AYRICA GEÇEN İSİM VE NİTELEMELER", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("Bu bölümde Kur’an’da geçen, meşhur 99'luk tertipte ayrı başlık olarak sayılmayan bazı isim ve nitelemeler yer alır.", color = Color(0xFF71847E), fontSize = 11.sp)
        }
        items(additionalQuranNames, key = { it.name }) { entry ->
            val count = counts[entry.name] ?: ALLAH_DHIKR_BASELINE
            Card(modifier = Modifier.fillMaxWidth().clickable { selected = entry }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (selected.name == entry.name) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(entry.arabic, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                        Text(entry.meaning, color = Color(0xFF71847E), fontSize = 11.sp)
                        Text("Kaynak: ${entry.source}", color = Color(0xFF71847E), fontSize = 9.sp)
                    }
                    Text(formatAllahCount(count), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text("HADİSLERDE AYRICA BİLDİRİLENLER", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("Diyanet'in Allah'a İman kitabında ayrıca anılan hadis örnekleri.", color = Color(0xFF71847E), fontSize = 11.sp)
        }
        items(additionalHadithNames, key = { it.name }) { entry ->
            val count = counts[entry.name] ?: ALLAH_DHIKR_BASELINE
            Card(modifier = Modifier.fillMaxWidth().clickable { selected = entry }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (selected.name == entry.name) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text(entry.arabic, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                        Text(entry.meaning, color = Color(0xFF71847E), fontSize = 11.sp)
                        Text("Kaynak: ${entry.source}", color = Color(0xFF71847E), fontSize = 9.sp)
                    }
                    Text(count.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text("Kaynak çerçevesi: Diyanet İşleri Başkanlığı, Allah’a İman, “Allah’ın İsimleri (Esmâ-i Hüsnâ)”; meşhur 99’luk tertip için Tirmizî, Daavât 82 ve İbn Mâce, Duâ 10; Kur’an ayetleri ve belirtilen sahih hadis örnekleri. 99 isim rivayetinin listelerinde farklılık vardır; Allah’ın isimleri 99 ile sınırlı değildir.", color = Color(0xFF71847E), fontSize = 10.sp)
        }
    }
}
