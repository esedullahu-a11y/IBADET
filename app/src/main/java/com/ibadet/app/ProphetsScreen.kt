package com.ibadet.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ProphetProfile(
    val name: String,
    val summary: String,
    val story: String,
    val virtue: String,
    val references: String,
    val lesson: String,
    val category: String = "KUR’AN’DA ADI GEÇEN 25 PEYGAMBER"
)

private val disputedProphetProfiles = listOf(
    ProphetProfile("Lokman", "Kur’an’da hikmet sahibi olarak anılır; peygamberliği ihtilaflıdır", "Kur’an’da Lokman’a hikmet verildiği bildirilir. Oğluna Allah’a ortak koşmamasını, anne babasına iyi davranmasını, namazı kılmasını, iyiliği emredip kötülükten sakındırmasını ve kibirden uzak durmasını öğütler. Kur’an onun peygamber olduğunu açıkça söylemez.", "Hikmet, şükür, tevhit ve evlada güzel öğüt.", "Lokman 31:12–19. Diyanet ve TDV kaynaklarında peygamberliği hakkında farklı görüşler bulunduğu belirtilir.", "Çocuklara iman, güzel ahlak, tevazu ve sorumluluk küçük yaşta hikmetle öğretilmelidir."),
    ProphetProfile("Üzeyir", "Kur’an’da adı geçer; peygamberliği konusunda ihtilaf vardır", "Üzeyir’in adı Tevbe sûresinde geçer. Bakara sûresindeki yıkılmış bir beldeye uğrayan ve Allah’ın kudretini gösteren kıssadaki kişinin Üzeyir olduğu bazı tefsirlerde aktarılır; ancak ayette bu kişinin adı verilmez. Bu özdeşleştirme kesin bilgi değildir.", "Kur’an’da adı anılması ve Allah’ın kudretiyle ilişkilendirilen rivayetler.", "Tevbe 9:30. Bakara 2:259’daki kişinin Üzeyir olduğu kesin değildir. TDV İslâm Ansiklopedisi, “Üzeyir” maddesi peygamberliği konusundaki ihtilafı açıklar.", "Bir şahıs hakkında Kur’an’ın açıkça bildirmediği ayrıntıları kesin hüküm gibi aktarmamak gerekir."),
    ProphetProfile("Zülkarneyn", "Kehf sûresinde adaletli ve güçlü bir yönetici olarak anlatılır", "Allah ona yeryüzünde imkân ve güç verdi. Doğuya ve batıya yolculukları, farklı topluluklarla karşılaşması ve Ye’cûc-Me’cûc’e karşı bir set inşa etmesi anlatılır. Kur’an onun peygamber olduğunu açıkça belirtmez; kimliği hakkında da kesin bir tarihî özdeşleştirme yapılmamalıdır.", "Adalet, gücü iyilik için kullanma ve Allah’a karşı sorumluluk.", "Kehf 18:83–98. TDV İslâm Ansiklopedisi, “Zülkarneyn” maddesi kimliği ve peygamberliği hakkındaki görüş ayrılıklarını ele alır.", "Güç ve imkân, zulüm için değil adalet ve insanların korunması için kullanılmalıdır."),
    ProphetProfile("Hızır", "Musa ile yolculuk eden, Allah’ın rahmet ve ilim verdiği kul; statüsü ihtilaflıdır", "Kehf sûresinde Musa’nın karşılaştığı, Allah tarafından rahmet ve özel bilgi verilmiş bir kul anlatılır. Kur’an bu kulun adını Hızır olarak vermez; Hızır adı güvenilir hadis rivayetlerinde açıklanır. İslam âlimleri onun peygamber, veli veya melek olduğu konusunda farklı görüşler bildirmiştir.", "Allah’ın bilgisi karşısında tevazu ve bilginin hikmetini hemen kavrayamayan insanın sabrı.", "Kehf 18:60–82. Kur’an’da isim verilmez; Hızır adı hadis rivayetlerinde açıklanır. Peygamberlik/velilik statüsü ihtilaflıdır. TDV İslâm Ansiklopedisi, “Hızır”.", "İnsan bilgisinin sınırlı olduğunu bilmeli; anlamadığı olaylarda acele hüküm vermemelidir.")
)

private val narratedProphetProfiles = listOf(
    ProphetProfile("Yûşa‘ bin Nûn", "Musa’dan sonra Benî İsrail’e peygamberlik yaptığı TDV İslâm Ansiklopedisi’nde belirtilen şahsiyet", "Yûşa‘ bin Nûn Kur’an’da adıyla anılmaz. Kehf 18:60–63’te Musa’nın genç yardımcısı olarak geçen kişinin Yûşa‘ olduğu hadis ve tefsir rivayetlerinde açıklanır. TDV İslâm Ansiklopedisi onu Musa’dan sonra Benî İsrail’e peygamberlik yapan kişi olarak tanıtır; bu biyografik ayrıntılar Kur’an’da açıkça yer almaz.", "Sadakat, önderlik ve ilim yolculuğunda sabır.", "Kehf 18:60–63 (Yûşa‘ adı ayetlerde geçmez); TDV İslâm Ansiklopedisi, “Yûşa‘” ve “Hızır” maddeleri.", "Rivayetleri Kur’an’ın açık ifadesinden ayırarak aktarmak gerekir.", "DİĞER TARİHÎ VE RİVAYET KAYITLARI"),
    ProphetProfile("Dânyâl", "Kur’an’da adı geçmeyen; Kitâb-ı Mukaddes’te peygamber olarak tanıtılan şahsiyet", "Dânyâl Kur’an’da anılmaz. TDV İslâm Ansiklopedisi, onu Kitâb-ı Mukaddes’e göre Benî İsrail peygamberlerinden ve Daniel kitabının yazarı olarak tanıtır. Bu sebeple İslam inancında peygamberliğini Kur’an veya sahih hadisle sabitmiş gibi sunmak doğru değildir; İslamî tarih anlatılarında geçen bilgiler ayrıca kaynaklandırılmalıdır.", "Bu profil bir peygamberlik hükmü değil, tarihî-dinî gelenekteki yerinin ihtiyatlı kaydıdır.", "Kur’an’da adı geçmez. TDV İslâm Ansiklopedisi, “Dânyâl” maddesi (Kitâb-ı Mukaddes geleneği).", "Kaynağı ve kesinlik derecesi belirtilmeyen kıssalar kesin dinî bilgi gibi sunulmamalıdır.", "DİĞER TARİHÎ VE RİVAYET KAYITLARI"),
    ProphetProfile("Hâlid bin Sinân el-Absî", "TDV İslâm Ansiklopedisi'ne göre Câhiliye döneminde yaşamış salih kişi; peygamberliği sabit değildir", "Hâlid bin Sinân’ın peygamber olduğu yönünde bazı rivayetler aktarılmıştır. Ancak TDV İslâm Ansiklopedisi, onu Câhiliye döneminde yaşamış salih bir kişi olarak tanıtır; “kavminin kaybettiği nebî” rivayetinin sahih hadis kitaplarında bulunmadığını ve peygamberlik anlatılarını taşıyan haberlerin güvenilmez olduğunu belirtir. Bu nedenle peygamber olarak tanıtılmamalıdır.", "Tevhid inancına bağlı salih kişi olduğuna dair tarihî anlatılar vardır; peygamberlik niteliği kanıtlanmış değildir.", "Kur’an’da adı geçmez. TDV İslâm Ansiklopedisi, “Hâlid b. Sinân” maddesi; peygamberlik rivayetlerinin güvenilir olmadığına dair değerlendirme.", "Rivayet ile kesin inanç bilgisini birbirinden ayırmak gerekir.", "DİĞER TARİHÎ VE RİVAYET KAYITLARI"),
    ProphetProfile("Şît", "Kur’an’da adı geçmeyen; İsrâiliyat ve tarih rivayetlerinde Âdem’in oğlu olarak anılan şahsiyet", "Şît’in Âdem’in oğlu olduğu ve peygamberlik yaptığı İslamî tarih ve kıssa literatüründe nakledilir; TDV İslâm Ansiklopedisi bu bilgilerin İsrâiliyat ve rivayet kaynaklarıyla aktarıldığını belirtir. Kendisine suhuf verildiği yönündeki haberler de rivayettir; Kur’an’da Şît’in adı veya bu suhuf bilgisi yer almaz.", "Geleneksel anlatılarda salihlik ve Âdem’den sonra insanlara rehberlikle ilişkilendirilir; bunlar kesin Kur’an bilgisi değildir.", "Kur’an’da adı geçmez. TDV İslâm Ansiklopedisi, “Şît” maddesi; İsrâiliyat ve tarih rivayetleri.", "Kur’an’da açıkça bildirilmeyen ayrıntılar ihtiyatla ve kaynak notuyla aktarılmalıdır.", "DİĞER TARİHÎ VE RİVAYET KAYITLARI")
)

private val prophetProfiles = listOf(
    ProphetProfile("Âdem", "İlk insan; yaratılış, imtihan ve tövbe", "Allah Âdem’i yarattı, ona isimleri öğretti ve meleklerin ona saygı göstermesini bildirdi. Âdem ile eşi yasaklanan ağaca yaklaşınca hatalarını kabul edip Allah’tan bağışlanma dilediler. Kur’an, tövbelerinin kabul edildiğini bildirir.", "Allah’ın öğrettiği bilgi, sorumluluk bilinci ve hatadan sonra samimi tövbe.", "Bakara 2:30–39; Âl-i İmrân 3:33; A’râf 7:19–27; Tâhâ 20:115–123.", "İnsan hata edebilir; önemli olan hatayı savunmak yerine Allah’a yönelip tövbe etmektir."),
    ProphetProfile("İdris", "Doğruluk ve yüksek makamla anılan peygamber", "Kur’an, İdris’i doğruluğuyla anılan bir peygamber olarak tanıtır ve onun yüksek bir makama yükseltildiğini bildirir. Hayatının ayrıntıları Kur’an’da açıklanmaz; bu nedenle yaygın kıssalardaki tarih ve ayrıntılar kesin bilgi olarak sunulmaz.", "Sıddîk oluşu ve sabır.", "Meryem 19:56–57; Enbiyâ 21:85–86.", "Doğruluk ve sabır, insanın değerini yükselten temel erdemlerdir."),
    ProphetProfile("Nuh", "Uzun süre kavmini tevhide çağıran peygamber", "Nuh kavmini Allah’a kulluğa çağırdı; kavminin büyük bölümü onu yalanladı. Allah’ın emriyle gemiyi yaptı. İman edenler gemiyle kurtarıldı; tufan hadisesi Kur’an’da anlatılır. Nuh’un duası ve oğluyla ilgili imtihanı da aktarılır.", "Israrlı tebliğ, sabır ve şükür.", "Hûd 11:25–49; Nûh 71:1–28; Mü’minûn 23:23–30; Şuarâ 26:105–122.", "Sonuç hemen görünmese de hakikati güzel bir dille anlatmaktan vazgeçilmemelidir."),
    ProphetProfile("Hûd", "Âd kavmine gönderilen peygamber", "Hûd, güçlü yapıları ve imkânlarıyla övünen Âd kavmini yalnız Allah’a kulluğa ve azgınlıktan vazgeçmeye çağırdı. Kavmi onu yalanlayınca Allah’ın azabıyla karşılaştı; Hûd ve iman edenler kurtarıldı.", "Tevekkül ve açık tebliğ.", "A’râf 7:65–72; Hûd 11:50–60; Şuarâ 26:123–140; Ahkāf 46:21–26.", "Güç ve zenginlik insanı kibirden korumaz; nimet şükür ve sorumluluk gerektirir."),
    ProphetProfile("Sâlih", "Semûd kavmine gönderilen peygamber", "Sâlih, Semûd kavmini Allah’a kulluğa çağırdı. Kur’an’da dişi deve, kavmi için bir işaret ve su paylaşımına ilişkin bir imtihan olarak anlatılır. Kavminin ileri gelenleri bu işarete karşı geldiler; iman edenler kurtarıldı.", "Uyarıya kulak verme ve Allah’ın işaretlerine saygı.", "A’râf 7:73–79; Hûd 11:61–68; Şuarâ 26:141–159; Şems 91:11–15.", "Allah’ın uyarılarını küçümsememek ve başkalarının haklarına riayet etmek gerekir."),
    ProphetProfile("İbrahim", "Tevhid mücadelesiyle öne çıkan ulu’l-azm peygamber", "İbrahim putperestliğe karşı çıktı ve kavmini tek Allah’a kulluğa çağırdı. Kur’an’da, kendisine hükümranlık verilmiş ve adı belirtilmemiş bir kişiyle tartışması, ateşe atılması ve Allah’ın ateşi ona serin ve esenlikli kılması anlatılır. Bu kişinin Nemrud olduğu sonraki tefsir ve tarih anlatılarında belirtilir. Kâbe’nin temellerini İsmail ile yükseltti; misafirleri ve oğlu ile imtihanı da kıssasında yer alır.", "Tevhid, teslimiyet, cömertlik ve Allah’a güven.", "Bakara 2:124–129; En’âm 6:74–83; Enbiyâ 21:51–73; Sâffât 37:83–113; İbrahim 14:35–41.", "Allah’a bağlılık, gerektiğinde en sevilen şeylerden vazgeçebilecek bir teslimiyet ister."),
    ProphetProfile("Lût", "Ahlaki bozulmaya karşı kavmini uyaran peygamber", "Lût kavmini kötülüklerden sakındırdı ve temiz bir hayat yaşamaya çağırdı. Kavmi uyarılarını reddetti. Allah’ın gönderdiği elçiler Lût’a geldiler; Lût ve ailesinden kurtarılması takdir edilenler kurtarıldı, eşi ise geride kalanlardan oldu.", "Ahlaki kararlılık ve Allah’a sığınma.", "A’râf 7:80–84; Hûd 11:77–83; Hicr 15:57–77; Şuarâ 26:160–175; Ankebût 29:28–35.", "Toplumun yanlışları yaygınlaşsa da insan doğru bildiği ahlaki ilkeleri korumalıdır."),
    ProphetProfile("İsmail", "Sözünde duran, sabırlı ve salih peygamber", "İsmail, Kur’an’da babası İbrahim’le birlikte Kâbe’nin temellerini yükseltirken anılır. Kurban edilme kıssasında oğlun adı Kur’an’da açıkça belirtilmez; İslam tefsir geleneğinde onun İsmail veya İshak olduğu yönünde farklı görüşler aktarılmıştır. Bu nedenle isimlendirme kesin Kur’an ifadesi olarak sunulmamalıdır. İsmail’in ailesine namazı ve zekâtı emrettiği de bildirilir.", "Sözünde durmak, sabır ve teslimiyet.", "Bakara 2:125–129; Meryem 19:54–55; Sâffât 37:100–107.", "Verilen sözü tutmak ve Allah’a güvenerek zorluklara sabretmek önemlidir."),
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
    ProphetProfile("Muhammed", "Son peygamber; Kur’an’ın kendisine indirildiği elçi", "Muhammed’e ilk vahiy Hira’da geldi ve Kur’an yaklaşık 23 yıllık süreçte indirildi. Mekke’de tevhidi tebliğ etti; Müslümanlar Medine’ye hicret etti. Kur’an’ı insanlara açıkladı, örnek bir ahlak sergiledi ve Allah’ın dinini tebliğ etti. Kur’an onu peygamberlerin sonuncusu olarak bildirir.", "Güzel ahlak, rahmet, adalet, sabır ve güvenilirlik.", "Alak 96:1–5 (ilk vahiy); Ahzâb 33:40; Enbiyâ 21:107; Kalem 68:4; Tevbe 9:128; Fetih 48:29; Necm 53:3–4. Hira’da ilk vahiy: Buhârî, Bed’ü’l-vahy, 1.", "Onu örnek almak; merhametli, adaletli, güvenilir ve güzel ahlaklı yaşamaya çalışmaktır.")
)


private fun encodeProphetProfiles(profiles: List<ProphetProfile>): String {
    val array = org.json.JSONArray()
    profiles.forEach { profile ->
        array.put(org.json.JSONObject().apply {
            put("name", profile.name); put("summary", profile.summary); put("story", profile.story)
            put("virtue", profile.virtue); put("references", profile.references)
            put("lesson", profile.lesson); put("category", profile.category)
        })
    }
    return array.toString()
}

private fun decodeProphetProfiles(raw: String?): List<ProphetProfile>? {
    if (raw.isNullOrBlank()) return null
    return try {
        val array = org.json.JSONArray(raw)
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            ProphetProfile(
                name = item.optString("name"), summary = item.optString("summary"),
                story = item.optString("story"), virtue = item.optString("virtue"),
                references = item.optString("references"), lesson = item.optString("lesson"),
                category = item.optString("category", "KUR’AN’DA ADI GEÇEN 25 PEYGAMBER")
            )
        }
    } catch (_: Exception) { null }
}

private fun prophetSourceLinks(profile: ProphetProfile): List<Pair<String, String>> {
    val quran = mapOf(
        "Âdem" to (2 to 31), "İdris" to (19 to 56), "Nuh" to (11 to 25),
        "Hûd" to (7 to 65), "Sâlih" to (7 to 73), "İbrahim" to (2 to 124),
        "Lût" to (7 to 80), "İsmail" to (19 to 54), "İshak" to (11 to 71),
        "Yakub" to (12 to 6), "Yusuf" to (12 to 4), "Eyyûb" to (21 to 83),
        "Şuayb" to (7 to 85), "Musa" to (20 to 9), "Harun" to (19 to 53),
        "Zülkifl" to (21 to 85), "Davud" to (2 to 251), "Süleyman" to (27 to 15),
        "İlyas" to (37 to 123), "Elyesa" to (6 to 86), "Yunus" to (21 to 87),
        "Zekeriyya" to (3 to 37), "Yahya" to (3 to 39), "İsa" to (3 to 45),
        "Muhammed" to (33 to 40), "Lokman" to (31 to 12), "Üzeyir" to (9 to 30),
        "Zülkarneyn" to (18 to 83), "Hızır" to (18 to 60), "Yûşa‘ bin Nûn" to (18 to 60)
    )
    val links = mutableListOf<Pair<String, String>>()
    quran[profile.name]?.let { (sure, ayet) ->
        val label = when (profile.name) {
            "Hızır", "Yûşa‘ bin Nûn" -> "Diyanet – Kehf 18:60 (Kur’an’da isim verilmeyen kıssa)"
            "Muhammed" -> "Diyanet – Ahzâb 33:40 (Muhammed adı ve son peygamberlik)"
            else -> "Diyanet Kur’an Yolu – ilgili ayet"
        }
        links += label to
            "https://kuran.diyanet.gov.tr/kuran?ayet=$ayet&mode=tefsir&sure=$sure"
    }
    if (profile.name == "Muhammed") {
        links += "Diyanet – Alak 96:1–5 (ilk vahiy)" to
            "https://kuran.diyanet.gov.tr/kuran?ayet=1&mode=tefsir&sure=96"
    }
    val tdv = mapOf(
        "Lokman" to "lokman", "Üzeyir" to "uzeyir", "Zülkarneyn" to "zulkarneyn",
        "Hızır" to "hizir", "Yûşa‘ bin Nûn" to "yusa", "Dânyâl" to "danyal",
        "Hâlid bin Sinân el-Absî" to "halid-b-sinan", "Şît" to "sit"
    )
    tdv[profile.name]?.let { slug ->
        links += "TDV İslâm Ansiklopedisi – " + profile.name to
            "https://islamansiklopedisi.org.tr/" + slug
    }
    return links
}
@Composable
private fun ProphetProfileCard(
    prophet: ProphetProfile, expanded: Boolean, onClick: () -> Unit,
    onEdit: () -> Unit, onDelete: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val sourceLinks = remember(prophet.name, prophet.category) { prophetSourceLinks(prophet) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(onClick = onClick).testTag("prophet-profile-${prophet.name}")) {
                    Text(prophet.name, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (!expanded) Text(prophet.summary, color = Color(0xFF71847E), fontSize = 11.sp)
                }
                TextButton(onClick = onEdit) { Text("Düzenle") }
                TextButton(onClick = onDelete) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            }
            if (expanded) {
                Spacer(Modifier.height(7.dp))
                Text(prophet.summary, color = Color(0xFF71847E), fontSize = 12.sp)
                Spacer(Modifier.height(7.dp))
                Text("Hayatı ve anlatılanlar: " + prophet.story, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(7.dp))
                Text("Öne çıkan özellik: " + prophet.virtue, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(7.dp))
                Text("Kur’an ve kaynak notu: " + prophet.references + (if (prophet.category == "KUR’AN’DA ADI GEÇEN 25 PEYGAMBER") " | Açıklama kaynağı: Diyanet Kur’an Yolu Tefsiri, belirtilen ayetler." else ""), color = Color(0xFF71847E), fontSize = 11.sp, lineHeight = 17.sp)
                if (sourceLinks.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Text("DOĞRUDAN KAYNAK BAĞLANTILARI", color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    sourceLinks.forEach { (label, url) ->
                        TextButton(onClick = { uriHandler.openUri(url) },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                            Text("↗ $label", fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text("Çıkarılacak ders: " + prophet.lesson, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, lineHeight = 18.sp)
            } else {
                TextButton(onClick = onClick) { Text("Açıklamayı genişlet") }
            }
        }
    }
}

@Composable
fun ProphetsScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("prophets_manager", android.content.Context.MODE_PRIVATE) }
    val defaults = remember {
        prophetProfiles.map { it.copy(category = "KUR’AN’DA ADI GEÇEN 25 PEYGAMBER") } +
            disputedProphetProfiles.map { it.copy(category = "PEYGAMBERLİĞİ İHTİLAFLI ŞAHSİYETLER") } +
            narratedProphetProfiles.map { it.copy(category = "DİĞER TARİHÎ VE RİVAYET KAYITLARI") }
    }
    val profiles = remember {
        mutableStateListOf<ProphetProfile>().apply {
            addAll(decodeProphetProfiles(prefs.getString("profiles", null)) ?: defaults)
        }
    }
    val deletedProfiles = remember {
        mutableStateListOf<ProphetProfile>().apply {
            addAll(decodeProphetProfiles(prefs.getString("deleted_profiles", null)) ?: emptyList())
        }
    }
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ProphetProfile?>(null) }
    var pendingDelete by remember { mutableStateOf<ProphetProfile?>(null) }
    var showDeleted by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun saveAll() {
        prefs.edit().putString("profiles", encodeProphetProfiles(profiles))
            .putString("deleted_profiles", encodeProphetProfiles(deletedProfiles)).apply()
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 32.sp,
                modifier = Modifier.clickable(onClick = onBack).padding(end = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(PersonalizationStore.label(context,"Peygamberlerimiz","PEYGAMBERLERİMİZ"), color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Profilleri düzenleyebilir, silebilir ve geri getirebilirsin.", color = Color(0xFF71847E), fontSize = 11.sp)
            }
            TextButton(onClick = { showDeleted = !showDeleted }) {
                Text(if (showDeleted) "Profiller" else "Silinenler (" + deletedProfiles.size + ")")
            }
            if (!showDeleted) TextButton(onClick = { showAddDialog = true }) { Text("+ Ekle") }
        }
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("prophet-search-input"),
            label = { Text("Peygamber veya şahsiyet ara") }, singleLine = true)
        LazyColumn(Modifier.weight(1f).testTag("prophet-profiles-list"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showDeleted) {
                item {
                    Text("SİLİNEN PROFİLLER", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Silinen kayıtlar burada korunur; istediğin zaman geri getirebilirsin.", color = Color(0xFF71847E), fontSize = 11.sp)
                }
                items(deletedProfiles.filter { it.name.contains(query, ignoreCase = true) }, key = { "deleted-" + it.name }) { profile ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(profile.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(profile.summary, color = Color(0xFF71847E), fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                deletedProfiles.remove(profile); profiles.add(profile); saveAll()
                            }) { Text("Geri getir") }
                        }
                    }
                }
                if (deletedProfiles.isEmpty()) item { Text("Silinmiş profil bulunmuyor.", color = Color(0xFF71847E)) }
            } else {
                val categories = listOf("KUR’AN’DA ADI GEÇEN 25 PEYGAMBER", "PEYGAMBERLİĞİ İHTİLAFLI ŞAHSİYETLER", "DİĞER TARİHÎ VE RİVAYET KAYITLARI")
                categories.forEach { category ->
                    val matches = profiles.filter { it.category == category &&
                        (query.isBlank() || it.name.contains(query, true) || it.summary.contains(query, true)) }
                    if (matches.isNotEmpty() || query.isBlank()) {
                        item(key = "heading-" + category) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick={activeCategory=if(activeCategory==category) null else category},modifier=Modifier.fillMaxWidth()) { Text(category) }
                            val note = when (category) {
                                "PEYGAMBERLİĞİ İHTİLAFLI ŞAHSİYETLER" -> "Peygamberlik statüsü hakkında farklı görüşler vardır."
                                "DİĞER TARİHÎ VE RİVAYET KAYITLARI" -> "Bu isimlerin peygamberliği kesinleşmiş kabul edilmemelidir."
                                else -> "Açılan profillerde hayat, özellikler, ayetler ve çıkarılacak ders bulunur."
                            }
                            Text(note, color = Color(0xFF71847E), fontSize = 11.sp)
                        }
                        items(if(query.isNotBlank() || activeCategory==category) matches else emptyList(), key = { category + "-" + it.name }) { profile ->
                            ProphetProfileCard(profile, expanded == profile.name,
                                { expanded = if (expanded == profile.name) null else profile.name },
                                { editing = profile }, { pendingDelete = profile })
                        }
                    }
                }
                item {
                    Text("Kur’an’da adı verilmeyen başka peygamberlerin de gönderildiği bildirilir. İsimleri ve sayıları hakkında kesin bir liste bulunmadığından tahminî isimler eklenmemiştir.",
                        color = Color(0xFF71847E), fontSize = 9.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var story by remember { mutableStateOf("") }
        var virtue by remember { mutableStateOf("") }
        var references by remember { mutableStateOf("") }
        var lesson by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("DİĞER TARİHÎ VE RİVAYET KAYITLARI") }
        var categoryMenuExpanded by remember { mutableStateOf(false) }
        val categories = listOf(
            "KUR’AN’DA ADI GEÇEN 25 PEYGAMBER",
            "PEYGAMBERLİĞİ İHTİLAFLI ŞAHSİYETLER",
            "DİĞER TARİHÎ VE RİVAYET KAYITLARI"
        )
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Yeni profil ekle") },
            text = {
                Column(Modifier.heightIn(max = 500.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Profilin yer alacağı başlık", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Box {
                        OutlinedButton(onClick = { categoryMenuExpanded = true }) { Text(category) }
                        DropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                            categories.forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    category = option
                                    categoryMenuExpanded = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("İsim") }, singleLine = true)
                    OutlinedTextField(summary, { summary = it }, label = { Text("Kısa açıklama") })
                    OutlinedTextField(story, { story = it }, label = { Text("Hayatı ve anlatılanlar") })
                    OutlinedTextField(virtue, { virtue = it }, label = { Text("Öne çıkan özellik") })
                    OutlinedTextField(references, { references = it }, label = { Text("Ayetler ve kaynak notu") })
                    OutlinedTextField(lesson, { lesson = it }, label = { Text("Çıkarılacak ders") })
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val newProfile = ProphetProfile(name.trim(), summary, story, virtue, references, lesson, category)
                    profiles.add(newProfile)
                    saveAll()
                    showDeleted = false
                    query = ""
                    expanded = newProfile.name
                    showAddDialog = false
                }) { Text("Profili ekle") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Vazgeç") } }
        )
    }

    editing?.let { profile ->
        var name by remember(profile) { mutableStateOf(profile.name) }
        var summary by remember(profile) { mutableStateOf(profile.summary) }
        var story by remember(profile) { mutableStateOf(profile.story) }
        var virtue by remember(profile) { mutableStateOf(profile.virtue) }
        var references by remember(profile) { mutableStateOf(profile.references) }
        var lesson by remember(profile) { mutableStateOf(profile.lesson) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Profili düzenle") },
            text = {
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("İsim") }, singleLine = true)
                    OutlinedTextField(summary, { summary = it }, label = { Text("Kısa açıklama") })
                    OutlinedTextField(story, { story = it }, label = { Text("Hayatı ve anlatılanlar") })
                    OutlinedTextField(virtue, { virtue = it }, label = { Text("Öne çıkan özellik") })
                    OutlinedTextField(references, { references = it }, label = { Text("Ayetler ve kaynak notu") })
                    OutlinedTextField(lesson, { lesson = it }, label = { Text("Çıkarılacak ders") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        val index = profiles.indexOfFirst { it == profile }
                        if (index >= 0) {
                            profiles[index] = profile.copy(name = name.trim(), summary = summary, story = story,
                                virtue = virtue, references = references, lesson = lesson)
                            expanded = null; saveAll()
                        }
                        editing = null
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Vazgeç") } })
    }

    pendingDelete?.let { profile ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Profili sil?") },
            text = { Text(profile.name + " silinenler bölümüne taşınacak. İstediğin zaman geri getirebilirsin.") },
            confirmButton = {
                TextButton(onClick = {
                    profiles.remove(profile); deletedProfiles.add(profile); saveAll()
                    if (expanded == profile.name) expanded = null
                    pendingDelete = null
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("İptal") } })
    }
}
