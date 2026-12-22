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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Date
import java.util.Locale

private val featureMuted = Color(0xFF71847E)

private data class ProphetProfile(
    val name: String,
    val summary: String,
    val story: String,
    val virtue: String,
    val references: String,
    val lesson: String
)

@Composable
private fun ProphetProfileCard(
    prophet: ProphetProfile,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(prophet.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Text(prophet.summary, color = featureMuted, fontSize = 11.sp)
                }
                Text(if (expanded) "−" else "+", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Text("HAYATI VE ANLATILANLAR", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(prophet.story, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("ÖNE ÇIKAN ÖZELLİĞİ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(prophet.virtue, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("KUR’AN’DAKİ YERİ VE KAYNAK NOTU", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(prophet.references, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("ÇIKARILACAK DERS", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(prophet.lesson, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
            }
        }
    }
}

private val disputedProphetProfiles = listOf(
    ProphetProfile("Lokman", "Kur’an’da hikmet sahibi olarak anılır; peygamberliği ihtilaflıdır", "Kur’an’da Lokman’a hikmet verildiği bildirilir. Oğluna Allah’a ortak koşmamasını, anne babasına iyi davranmasını, namazı kılmasını, iyiliği emredip kötülükten sakındırmasını ve kibirden uzak durmasını öğütler. Kur’an onun peygamber olduğunu açıkça söylemez.", "Hikmet, şükür, tevhit ve evlada güzel öğüt.", "Lokman 31:12–19. Diyanet ve TDV kaynaklarında peygamberliği hakkında farklı görüşler bulunduğu belirtilir.", "Çocuklara iman, güzel ahlak, tevazu ve sorumluluk küçük yaşta hikmetle öğretilmelidir."),
    ProphetProfile("Üzeyir", "Kur’an’da adı geçer; peygamberliği konusunda ihtilaf vardır", "Üzeyir’in adı Tevbe sûresinde geçer. Bakara sûresindeki yıkılmış bir beldeye uğrayan ve Allah’ın kudretini gösteren kıssadaki kişinin Üzeyir olduğu bazı tefsirlerde aktarılır; ancak ayette bu kişinin adı verilmez. Bu özdeşleştirme kesin bilgi değildir.", "Kur’an’da adı anılması ve Allah’ın kudretiyle ilişkilendirilen rivayetler.", "Tevbe 9:30. Bakara 2:259’daki kişinin Üzeyir olduğu kesin değildir. TDV İslâm Ansiklopedisi, “Üzeyir” maddesi peygamberliği konusundaki ihtilafı açıklar.", "Bir şahıs hakkında Kur’an’ın açıkça bildirmediği ayrıntıları kesin hüküm gibi aktarmamak gerekir."),
    ProphetProfile("Zülkarneyn", "Kehf sûresinde adaletli ve güçlü bir yönetici olarak anlatılır", "Allah ona yeryüzünde imkân ve güç verdi. Doğuya ve batıya yolculukları, farklı topluluklarla karşılaşması ve Ye’cûc-Me’cûc’e karşı bir set inşa etmesi anlatılır. Kur’an onun peygamber olduğunu açıkça belirtmez; kimliği hakkında da kesin bir tarihî özdeşleştirme yapılmamalıdır.", "Adalet, gücü iyilik için kullanma ve Allah’a karşı sorumluluk.", "Kehf 18:83–98. TDV İslâm Ansiklopedisi, “Zülkarneyn” maddesi kimliği ve peygamberliği hakkındaki görüş ayrılıklarını ele alır.", "Güç ve imkân, zulüm için değil adalet ve insanların korunması için kullanılmalıdır."),
    ProphetProfile("Hızır", "Musa ile yolculuk eden salih kul; peygamberliği ihtilaflıdır", "Kehf sûresinde Musa’nın karşılaştığı, Allah tarafından rahmet ve özel bilgi verilmiş bir kul anlatılır. Kur’an bu kulun adını Hızır olarak vermez; Hızır adı tefsir ve hadis rivayetlerinde yer alır. Âlimler onun peygamber mi yoksa salih bir kul mu olduğu konusunda farklı görüşler bildirmiştir.", "Allah’ın bilgisi karşısında tevazu ve bilginin hikmetini hemen kavrayamayan insanın sabrı.", "Kehf 18:60–82. Ayetlerde isim “Hızır” olarak geçmez; peygamberliği konusunda ihtilaf vardır.", "İnsan bilgisinin sınırlı olduğunu bilmeli; anlamadığı olaylarda acele hüküm vermemelidir.")
)

private val prophetProfiles = listOf(
    ProphetProfile("Âdem", "İlk insan; yaratılış, imtihan ve tövbe", "Allah Âdem’i yarattı, ona isimleri öğretti ve meleklerin ona saygı göstermesini bildirdi. Âdem ile eşi yasaklanan ağaca yaklaşınca hatalarını kabul edip Allah’tan bağışlanma dilediler. Kur’an, tövbelerinin kabul edildiğini bildirir.", "Allah’ın öğrettiği bilgi, sorumluluk bilinci ve hatadan sonra samimi tövbe.", "Bakara 2:30–39; Âl-i İmrân 3:33; A’râf 7:19–27; Tâhâ 20:115–123.", "İnsan hata edebilir; önemli olan hatayı savunmak yerine Allah’a yönelip tövbe etmektir."),
    ProphetProfile("İdris", "Doğruluk ve yüksek makamla anılan peygamber", "Kur’an, İdris’i doğruluğuyla anılan bir peygamber olarak tanıtır ve onun yüksek bir makama yükseltildiğini bildirir. Hayatının ayrıntıları Kur’an’da açıklanmaz; bu nedenle yaygın kıssalardaki tarih ve ayrıntılar kesin bilgi olarak sunulmaz.", "Sıddîk oluşu ve sabır.", "Meryem 19:56–57; Enbiyâ 21:85–86.", "Doğruluk ve sabır, insanın değerini yükselten temel erdemlerdir."),
    ProphetProfile("Nuh", "Uzun süre kavmini tevhide çağıran peygamber", "Nuh kavmini Allah’a kulluğa çağırdı; kavminin büyük bölümü onu yalanladı. Allah’ın emriyle gemiyi yaptı. İman edenler gemiyle kurtarıldı; tufan hadisesi Kur’an’da anlatılır. Nuh’un duası ve oğluyla ilgili imtihanı da aktarılır.", "Israrlı tebliğ, sabır ve şükür.", "Hûd 11:25–49; Nûh 71:1–28; Mü’minûn 23:23–30; Şuarâ 26:105–122.", "Sonuç hemen görünmese de hakikati güzel bir dille anlatmaktan vazgeçilmemelidir."),
    ProphetProfile("Hûd", "Âd kavmine gönderilen peygamber", "Hûd, güçlü yapıları ve imkânlarıyla övünen Âd kavmini yalnız Allah’a kulluğa ve azgınlıktan vazgeçmeye çağırdı. Kavmi onu yalanlayınca Allah’ın azabıyla karşılaştı; Hûd ve iman edenler kurtarıldı.", "Tevekkül ve açık tebliğ.", "A’râf 7:65–72; Hûd 11:50–60; Şuarâ 26:123–140; Ahkāf 46:21–26.", "Güç ve zenginlik insanı kibirden korumaz; nimet şükür ve sorumluluk gerektirir."),
    ProphetProfile("Sâlih", "Semûd kavmine gönderilen peygamber", "Sâlih, Semûd kavmini Allah’a kulluğa çağırdı. Kur’an’da dişi deve, kavmi için bir işaret ve su paylaşımına ilişkin bir imtihan olarak anlatılır. Kavminin ileri gelenleri bu işarete karşı geldiler; iman edenler kurtarıldı.", "Uyarıya kulak verme ve Allah’ın işaretlerine saygı.", "A’râf 7:73–79; Hûd 11:61–68; Şuarâ 26:141–159; Şems 91:11–15.", "Allah’ın uyarılarını küçümsememek ve başkalarının haklarına riayet etmek gerekir."),
    ProphetProfile("İbrahim", "Tevhid mücadelesiyle öne çıkan ulu’l-azm peygamber", "İbrahim putperestliğe karşı çıktı ve kavmini tek Allah’a kulluğa çağırdı. Nemrud’la tartışması, ateşe atılması ve Allah’ın onu koruması Kur’an’da anlatılır. Kâbe’nin temellerini İsmail ile yükseltti; misafirleri ve oğlu ile imtihanı da kıssasında yer alır.", "Tevhid, teslimiyet, cömertlik ve Allah’a güven.", "Bakara 2:124–129; En’âm 6:74–83; Enbiyâ 21:51–73; Sâffât 37:83–113; İbrahim 14:35–41.", "Allah’a bağlılık, gerektiğinde en sevilen şeylerden vazgeçebilecek bir teslimiyet ister."),
    ProphetProfile("Lût", "Ahlaki bozulmaya karşı kavmini uyaran peygamber", "Lût kavmini kötülüklerden sakındırdı ve temiz bir hayat yaşamaya çağırdı. Kavmi uyarılarını reddetti. Allah’ın gönderdiği elçiler Lût’a geldiler; Lût ve ailesinden kurtarılması takdir edilenler kurtarıldı, eşi ise geride kalanlardan oldu.", "Ahlaki kararlılık ve Allah’a sığınma.", "A’râf 7:80–84; Hûd 11:77–83; Hicr 15:57–77; Şuarâ 26:160–175; Ankebût 29:28–35.", "Toplumun yanlışları yaygınlaşsa da insan doğru bildiği ahlaki ilkeleri korumalıdır."),
    ProphetProfile("İsmail", "Sözünde duran, sabırlı ve salih peygamber", "İsmail, Kur’an’da babası İbrahim’le birlikte Kâbe’nin temellerini yükseltirken anılır. Kurban edilme imtihanında babasının rüyasına teslimiyetle karşılık verdiği bildirilir. Ayrıca ailesine namazı ve zekâtı emrettiği, Rabb’inin rızasına layık olduğu belirtilir.", "Sözünde durmak, sabır ve teslimiyet.", "Bakara 2:125–129; Meryem 19:54–55; Sâffât 37:100–107.", "Verilen sözü tutmak ve Allah’a güvenerek zorluklara sabretmek önemlidir."),
    ProphetProfile("İshak", "İbrahim’e müjdelenen salih peygamber", "Kur’an, İbrahim’e İshak’ın ve ardından Yakub’un müjdelendiğini bildirir. İshak’ın peygamber ve salih kullardan olduğu, Allah’ın rahmetine eriştirildiği ifade edilir. Hayatının ayrıntıları Kur’an’da sınırlı biçimde yer alır.", "Salihlik, bereket ve peygamberlik emaneti.", "Hûd 11:69–73; İbrahim 14:39; Meryem 19:49; Sâffât 37:112–113; Sâd 38:45–47.", "Allah’ın lütfu bazen beklenmedik zamanda gelir; nimet şükürle karşılanmalıdır."),
    ProphetProfile("Yakub", "Yusuf’un babası; sabır ve ümit örneği", "Yakub, oğullarının Yusuf’la ilgili haberinden sonra derin üzüntü yaşadı; buna rağmen sabrını korudu ve Allah’tan ümidini kesmedi. Oğullarına Mısır’a gidip Yusuf ile kardeşini araştırmalarını söyledi. Ailesine tevhidi öğütledi.", "Sabır, tevekkül ve Allah’ın rahmetinden ümit kesmemek.", "Bakara 2:132–133; Yûsuf 12:4–101; Enbiyâ 21:72–73.", "Acı ve bekleyiş içinde bile Allah’ın rahmetinden ümit kesilmemelidir."),
    ProphetProfile("Yusuf", "İffet, sabır ve bağışlamanın örneği", "Yusuf kardeşlerinin kıskançlığıyla kuyuya bırakıldı ve Mısır’da köle olarak satıldı. İffetini korudu, haksız yere hapse girdi. Rüyaları yorumlama bilgisiyle Mısır’da önemli bir göreve geldi. Sonunda ailesiyle kavuştu ve kendisine kötülük eden kardeşlerini bağışladı.", "İffet, sabır, emanete sadakat ve affedicilik.", "Yûsuf 12:4–101; En’âm 6:84.", "Zorluklar karşısında ahlakı korumak ve güç elde edince affedebilmek büyük erdemdir."),
    ProphetProfile("Eyyûb", "Ağır sıkıntılar karşısında sabreden peygamber", "Eyyûb Rabb’ine uğradığı sıkıntıyı arz ederek dua etti. Allah duasını kabul etti, ona şifa ve ailesini yeniden lütfetti. Kur’an, onun sabrını ve Allah’a yönelişini över.", "Sabır, dua ve Allah’a bağlılık.", "Enbiyâ 21:83–84; Sâd 38:41–44; En’âm 6:84.", "Sıkıntı yaşamak Allah’ın kulunu terk ettiği anlamına gelmez; dua ve sabırla O’na yönelinir."),
    ProphetProfile("Şuayb", "Medyen halkını adalet ve dürüstlüğe çağıran peygamber", "Şuayb kavmini Allah’a kulluğa, ölçü ve tartıyı eksiksiz yapmaya, insanların mallarını eksiltmemeye çağırdı. Kavmi onu yalanladı; Allah’ın hükmüyle iman edenler kurtuldu.", "Dürüst ticaret, adalet ve güzel öğüt.", "A’râf 7:85–93; Hûd 11:84–95; Şuarâ 26:176–191; Ankebût 29:36–37.", "İbadet ile kul hakkı birbirinden ayrı değildir; alışverişte dürüstlük de dinî sorumluluktur."),
    ProphetProfile("Musa", "Firavun’a karşı gönderilen ulu’l-azm peygamber", "Musa çocukken Firavun’un zulmünden Allah’ın korumasıyla kurtuldu. Allah ona peygamberlik verdi ve kardeşi Harun’u yardımcı kıldı. Firavun’u tevhide çağırdı; İsrailoğulları’nı zulümden çıkardı. Tur’da vahiy aldı ve kendisine Tevrat verildi.", "Cesaret, Allah’a güven, adalet ve sabır.", "Bakara 2:49–61; A’râf 7:103–160; Tâhâ 20:9–98; Kasas 28:3–46; Mü’min 40:23–46.", "Zulme karşı hak sözü söylemek ve güçsüzlerin yanında durmak gerekir."),
    ProphetProfile("Harun", "Musa’nın kardeşi ve tebliğde yardımcısı", "Musa, konuşmasındaki güçlük sebebiyle Harun’un kendisine yardımcı ve destekçi olmasını Allah’tan istedi. Allah bu duasını kabul etti. Harun Musa ile birlikte Firavun’a tebliğde bulundu; Musa’nın yokluğunda kavmini buzağıya tapmaktan sakındırmaya çalıştı.", "Yumuşak anlatım, kardeşlik ve tebliğde dayanışma.", "Tâhâ 20:29–36, 90–94; A’râf 7:142–151; Meryem 19:53; Furkān 25:35.", "İyiliğe çağırırken dayanışma ve hikmetli iletişim önemlidir."),
    ProphetProfile("Zülkifl", "Sabır ve salihlikle anılan peygamber", "Kur’an Zülkifl’i sabreden ve Allah’ın rahmetine eriştirilen salih kullar arasında anar. Onun hayatına dair ayrıntılı bir kıssa verilmez. Bu nedenle mesleği, yaşadığı yer veya belirli olaylar hakkında kesin bilgi iddia edilmez.", "Sabır ve salih kulluk.", "Enbiyâ 21:85–86; Sâd 38:48.", "Kur’an’ın özellikle vurguladığı sabır ve salih amel, mümin için yol göstericidir."),
    ProphetProfile("Davud", "Hükümranlık ve hikmet verilen peygamber", "Davud, Calut’a karşı mücadelede öne çıktı. Allah ona hükümranlık ve hikmet verdi; Zebur’u ihsan etti. Dağların ve kuşların onunla birlikte Allah’ı tesbih ettiği, demirin kendisine yumuşatıldığı ve adaletle hükmetmesinin istendiği bildirilir.", "Adalet, ibadet, hikmet ve şükür.", "Bakara 2:251; Nisâ 4:163; Enbiyâ 21:78–80; Sebe’ 34:10–11; Sâd 38:17–26.", "Yetki bir üstünlük aracı değil, adalet ve sorumluluk emanetidir."),
    ProphetProfile("Süleyman", "Güç ve nimet karşısında şükreden peygamber", "Davud’un oğlu Süleyman’a ilim ve hükümranlık verildi. Kuşların dilini anlama, cinlerden ve insanlardan oluşan ordular, karınca vadisi ve Sebe melikesiyle ilgili kıssa Kur’an’da anlatılır. Süleyman nimetleri Rabb’inin lütfu olarak görüp şükreder.", "Şükür, hikmet ve nimeti Allah’a nispet etmek.", "Neml 27:15–44; Enbiyâ 21:78–82; Sebe’ 34:12–14; Sâd 38:30–40.", "İmkân ve güç arttıkça şükür ve adalet sorumluluğu da artar."),
    ProphetProfile("İlyas", "İsrailoğullarını tevhid inancına çağıran peygamber", "İlyas kavmine Allah’a karşı gelmekten sakınmalarını ve Ba‘l adlı putu bırakıp en güzel yaratıcı olan Allah’a kulluk etmelerini söyledi. Kavminin çoğu onu yalanladı; Allah’a içtenlikle bağlı kullar istisna edildi.", "Tevhid ve putperestliğe karşı kararlı duruş.", "Sâffât 37:123–132; En’âm 6:85.", "İnançta samimiyet, yanlış inanç ve uygulamalara karşı durmayı gerektirir."),
    ProphetProfile("Elyesa", "Allah’ın seçkin ve salih kulları arasında anılan peygamber", "Kur’an Elyesa’yı İsmail ve Zülkifl ile birlikte sabreden, seçkin ve hayırlı kullar arasında anar. Hakkında ayrıntılı bir hayat hikâyesi verilmediğinden sonraki kaynaklardaki ayrıntılar kesin Kur’an bilgisi olarak aktarılmaz.", "Seçilmişlik, hayır ve sabır.", "En’âm 6:86; Sâd 38:48.", "İnsan, hakkında az bilgi bulunan salih kulların da Allah katındaki değerini küçümsememelidir."),
    ProphetProfile("Yunus", "Balığın karnındaki duası ve tövbesiyle anılan peygamber", "Yunus kavminden ayrıldıktan sonra gemide kura çekildi ve denize atıldı; balık onu yuttu. Karanlıklar içinde Allah’a dua etti. Allah onu kurtardı ve kavmi iman edince onlara bir süre daha nimet verdi.", "Dua, Allah’ı tesbih ve hatadan sonra O’na dönmek.", "Enbiyâ 21:87–88; Sâffât 37:139–148; Yûnus 10:98; Kalem 68:48–50.", "En zor anda bile Allah’a dua kapısı açıktır; tövbe ve dönüş kurtuluşa vesile olur."),
    ProphetProfile("Zekeriyya", "İleri yaşında Yahya ile müjdelenen peygamber", "Zekeriyya Rabb’ine gizlice dua ederek kendisine hayırlı bir evlat vermesini istedi. Allah ona Yahya’yı müjdeledi. Meryem’in bakımını üstlendiği ve onun yanında Allah’ın lütuflarını gördüğü de Kur’an’da anlatılır.", "İçten dua, umut ve Allah’ın kudretine güven.", "Âl-i İmrân 3:37–41; Meryem 19:2–11; Enbiyâ 21:89–90.", "İmkânsız görünen durumlarda bile dua edilir; Allah’ın rahmetinden ümit kesilmez."),
    ProphetProfile("Yahya", "Hikmet ve iffet verilen salih peygamber", "Yahya, Zekeriyya’ya müjdelenen oğuldur. Allah ona küçük yaşta hikmet verdi; temiz, takva sahibi, anne babasına iyi davranan ve zorba olmayan biri olarak tanıttı.", "Hikmet, iffet, merhamet ve anne babaya iyilik.", "Âl-i İmrân 3:39; Meryem 19:7–15; Enbiyâ 21:90.", "Bilgi ve hikmet, tevazu, merhamet ve aileye iyilikle birlikte olmalıdır."),
    ProphetProfile("İsa", "Meryem’in oğlu; Allah’ın kulu ve elçisi", "İsa babasız olarak Allah’ın yaratmasıyla dünyaya geldi. Beşikte konuştu; Allah’ın izniyle çeşitli mucizeler gösterdi ve kendisine İncil verildi. Kur’an, onun Allah’ın kulu ve elçisi olduğunu, öldürülmediğini ve çarmıha gerilmediğini bildirir.", "Tevhid, merhamet, Allah’ın izniyle mucizeler ve kulluk.", "Âl-i İmrân 3:45–55; Nisâ 4:157–172; Mâide 5:110–120; Meryem 19:16–36; Saff 61:6.", "Mucizeler peygamberin kendi gücünden değil, Allah’ın izni ve kudretindendir."),
    ProphetProfile("Muhammed", "Son peygamber; Kur’an’ın kendisine indirildiği elçi", "Muhammed’e ilk vahiy Hira’da geldi ve Kur’an yaklaşık 23 yıllık süreçte indirildi. Mekke’de tevhidi tebliğ etti; Müslümanlar Medine’ye hicret etti. Kur’an’ı insanlara açıkladı, örnek bir ahlak sergiledi ve Allah’ın dinini tebliğ etti. Kur’an onu peygamberlerin sonuncusu olarak bildirir.", "Güzel ahlak, rahmet, adalet, sabır ve güvenilirlik.", "Ahzâb 33:40; Enbiyâ 21:107; Kalem 68:4; Tevbe 9:128; Fetih 48:29; Necm 53:3–4.", "Onu örnek almak; merhametli, adaletli, güvenilir ve güzel ahlaklı yaşamaya çalışmaktır.")
)

@Composable
fun FeatureSectionScreen(
    context: Context,
    title: String,
    onBack: () -> Unit,
    onDataChanged: () -> Unit = {}
) {
    val prefs = remember(title) {
        context.getSharedPreferences("ibadet_feature_" + title, Context.MODE_PRIVATE)
    }
    var input by remember { mutableStateOf("") }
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
    val defaultDhikrNames = listOf("Sübhanallah", "Elhamdülillah", "Allahu Ekber", "Estağfirullah", "Salavat")
    var dhikrNames by remember {
        mutableStateOf(
            prefs.getString("dhikr_names", null)?.split("\\n")?.filter { it.isNotBlank() }
                ?.distinct() ?: defaultDhikrNames
        )
    }
    var newDhikrName by remember { mutableStateOf("") }
    var dhikrCounts by remember {
        mutableStateOf(dhikrNames.associateWith { prefs.getInt("dhikr_" + it, 0) })
    }
    var voiceStatus by remember { mutableStateOf("Sesli sayım için cihazda Türkçe çevrimdışı konuşma hizmeti gerekir.") }
    var voiceListening by remember { mutableStateOf(false) }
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
    var expandedName by remember { mutableStateOf<String?>(null) }
    var editingNoteId by remember { mutableStateOf<String?>(null) }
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
        if (parts.size >= 3 && number != null && action != null && section.isNotBlank()) {
            val trackingPrefs = context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE)
            val completed = trackingPrefs.getStringSet("completed", emptySet())?.toMutableSet() ?: mutableSetOf()
            val key = "$section:$number"
            if (action == "Tamamlandı") completed.remove(key)
            else if (action == "İşaret kaldırıldı") completed.add(key)
            trackingPrefs.edit().putStringSet("completed", completed.toSet()).apply()
            onDataChanged()
        }
        val next = historyEntries.filterNot { it == entry }
        historyEntries = next
        historyPrefs.edit().putStringSet("entries", next.toSet()).apply()
    }
    val todayLabel = remember(title) {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale("tr", "TR")).format(Date())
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
    fun saveDays(next: Set<String>) {
        selectedDays = next
        prefs.edit().putStringSet("days", next).apply()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
        }

        when (title) {
            "Zikirlerim" -> {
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
                                                    override fun onEndOfSpeech() { voiceListening = false }
                                                    override fun onError(error: Int) {
                                                        voiceListening = false
                                                        voiceStatus = "Ses algılanamadı. Tekrar deneyebilir veya elle sayabilirsin."
                                                        recognizer.destroy()
                                                        voiceRecognizer = null
                                                    }
                                                    override fun onResults(results: Bundle?) {
                                                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                                                        val normalized = phrase.lowercase(Locale("tr", "TR"))
                                                        val match = dhikrNames.firstOrNull { normalized.contains(it.lowercase(Locale("tr", "TR"))) }
                                                        if (match != null) {
                                                            val next = (dhikrCounts[match] ?: 0) + 1
                                                            dhikrCounts = dhikrCounts + (match to next)
                                                            prefs.edit().putInt("dhikr_" + match, next).apply()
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
                                dhikrCounts = dhikrCounts + (name to 0)
                                prefs.edit()
                                    .putString("dhikr_names", dhikrNames.joinToString("\\n"))
                                    .putInt("dhikr_" + name, 0)
                                    .apply()
                                newDhikrName = ""
                            }
                        },
                        enabled = newDhikrName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Zikir listeme ekle") }
                }
                items(dhikrNames, key = { it }) { dhikr ->
                    val count = dhikrCounts[dhikr] ?: 0
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(dhikr, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text("$count tekrar", color = featureMuted, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = {
                                val next = (count - 1).coerceAtLeast(0)
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                            }) { Text("−") }
                            Button(onClick = {
                                val next = count + 1
                                dhikrCounts = dhikrCounts + (dhikr to next)
                                prefs.edit().putInt("dhikr_" + dhikr, next).apply()
                            }) { Text("+") }
                            TextButton(onClick = {
                                dhikrCounts = dhikrCounts + (dhikr to 0)
                                prefs.edit().putInt("dhikr_" + dhikr, 0).apply()
                            }) { Text("Sıfırla") }
                        }
                    }
                }
            }
            "Notlarım" -> {
                item {
                    Text("Notlarını bu telefonda saklayabilirsin.", color = featureMuted, fontSize = 12.sp)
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
                }
                items(savedItems.toList().sortedByDescending { it.substringBefore("|").toLongOrNull() ?: 0L }, key = { it }) { entry ->
                    val note = entry.substringAfter("|", entry)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(note, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            TextButton(onClick = {
                                input = note
                                editingNoteId = entry.substringBefore("|")
                            }) { Text("Düzenle") }
                            TextButton(onClick = {
                                saveItems(savedItems - entry)
                                if (editingNoteId == entry.substringBefore("|")) {
                                    editingNoteId = null
                                    input = ""
                                }
                            }) { Text("Sil") }
                        }
                    }
                }
            }
            "Geçmişlerim" -> {
                item { Text("Takip kutularında yaptığın son işlemler burada görünür.", color = featureMuted, fontSize = 12.sp) }
                if (historyEntries.isEmpty()) item { Text("Henüz kayıtlı işlem yok.", color = featureMuted) }
                items(historyEntries, key = { it }) { entry ->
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
                            selectedDays = emptySet()
                            ramadanYear += 1
                            prefs.edit().putStringSet("days", emptySet()).putInt("ramadan_year", ramadanYear).apply()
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
                                Text(prayer, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("$count zikir", color = featureMuted, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = {
                                val next = (count - 1).coerceAtLeast(0)
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                            }) { Text("−") }
                            Button(onClick = {
                                val next = count + 1
                                counters = counters + (prayer to next)
                                prefs.edit().putInt("counter_" + prayer, next).apply()
                            }) { Text("+") }
                            TextButton(onClick = {
                                counters = counters + (prayer to 0)
                                prefs.edit().putInt("counter_" + prayer, 0).apply()
                            }) { Text("Sıfırla") }
                        }
                    }
                }
            }
            "Peygamberlerimiz" -> {
                item {
                    Text(
                        "Kur’an’da nebî veya resul olarak bildirilen 25 peygamber. Açılan profillerde Kur’an’ın açıkça anlattığı bilgiler, ilgili ayetler ve çıkarılabilecek dersler yer alır.",
                        color = featureMuted, fontSize = 12.sp
                    )
                    Text(
                        "Not: Kur’an’da ayrıntısı verilmeyen dönem, tarih, soy ve olaylar tahminle tamamlanmamıştır.",
                        color = featureMuted, fontSize = 11.sp
                    )
                }
                items(prophetProfiles, key = { it.name }) { prophet ->
                    val expanded = expandedName == prophet.name
                    ProphetProfileCard(prophet, expanded) {
                        expandedName = if (expanded) null else prophet.name
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("PEYGAMBERLİĞİ İHTİLAFLI ŞAHSİYETLER", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Bu kişilerin Kur’an’da anılması, peygamber olduklarının kesin olarak bildirildiği anlamına gelmez. Âlimler arasında farklı görüşler vardır.", color = featureMuted, fontSize = 11.sp)
                }
                items(disputedProphetProfiles, key = { it.name }) { person ->
                    val expanded = expandedName == person.name
                    ProphetProfileCard(person, expanded) {
                        expandedName = if (expanded) null else person.name
                    }
                }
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
                                saveItems(savedItems + "$dateValue|$titleValue")
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank() && eventDateInput.matches(Regex("\\d{2}\\.\\d{2}\\.\\d{4}")),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Etkinliği kaydet") }
                }
                items(savedItems.toList().sorted(), key = { it }) { event ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(event.substringAfter("|"), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text(event.substringBefore("|"), color = featureMuted, fontSize = 11.sp)
                            }
                            TextButton(onClick = { saveItems(savedItems - event) }) { Text("Sil") }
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
    }
}
