# İBADET — Son APK Öncesi Genel Denetim

Denetim tarihi: 23.12.2026  
Denetlenen dal: `main`  
Denetlenen kaynak revizyonu: `c0d74f2bed5a076a1fbe345fa9ced67a4850a7d5`  
Kapsam: ürün gereksinimleri, ana ekran/yönlendirme, namaz vakitleri, takip ekranları, widget'lar, Kur'an ve ses kaynakları, yedekleme, bildirimler, Android manifesti, testler ve GitHub Actions. Bu denetim Xiaomi 14 Pro üzerinde fiziksel cihaz testi değildir.

## Sonuç

**İBADET henüz son APK için kabul edilmiş durumda değildir.** Uygulamanın çalışan bir temeli ve önemli otomatik testleri vardır; ancak kullanıcının tanımladığı tüm özellikler tamamlanmış ve gerçek cihazda doğrulanmış değildir. Aşağıdaki eksikler kapanmadan son APK hazırlanmayacaktır.

## Son CI durumu

- Android workflow **#588**, run ID `51353673576`, kaynak revizyonu `c0d74f2`: **başarılı**.
- `:app:testDebugUnitTest` ve `:app:assembleDebug`: başarılı.
- `:app:connectedDebugAndroidTest`: başarılı.
- CI emülatöründe uygulama sürecini durdurma ve cihazı yeniden başlatma öncesi/sonrası sayaç geçmişi doğrulamaları başarılı.
- Önceki doğrulamada Android test paketi 78/78 başarılıydı.
- Bu CI çalışması fiziksel Xiaomi cihazı, tüm kullanıcı akışları veya bütün ürün kabul maddeleri için onay değildir.
- Depoda açık GitHub issue ve açık pull request bulunmadı.
- #588 bir push çalışmasıydı; APK artifact yükleme adımı atlandı. Kullanıcıya APK teslim edilmedi.

## Kodda doğrulanan mevcut işlevler

- Ana ekran, altı tema, yazı/görsel ölçek ayarları ve takip ızgarası için 3–5 sütun seçimi.
- Türkiye hesaplama yöntemiyle cihaz üzerinde namaz vakti hesaplama; Hanefî/Şâfiî ikindi tercihi.
- Vakit çizelgesi ve üç kerahat dönemi; uygulama ve namaz widget'ında 17 kayıt alanı.
- Namaz bildirimleri, aç/kapat tercihleri, ses/titreşim seçenekleri, özel ses seçimi ve yeniden başlatma sonrası alarm kurma akışı.
- Namaz, oruç, zikir ve 604 sayfalık hatim için takip ızgaraları.
- Zikir sayaçları, kişisel zikir ekleme, elle artırma/azaltma ve cihaz destekliyorsa cihaz içi konuşma tanıma.
- Allah/Esmâ ekranı, iki widget türü, widget üzerinden işlem onayı/ret/geri alma ve uygulama sayaçlarıyla veri paylaşımı.
- Kur'an Arapça metni, sure/ayet/cüz/sayfa gezinme, meal önbelleği ve çevrimiçi ayet sesi akışı.
- Peygamberler ekranı, metin notları, işlem geçmişi, Ramazan günleri, farz namaz tesbihat sayaçları ve Hicrî takvim.
- Yerel JSON yedekleme/geri yükleme; bozuk yedek ve kısmi geri yükleme senaryolarına yönelik testler.
- Canlı yayın ekranı; Mekke/Medine yayın bağlantıları ve ayrı mikrofon kaydı akışı.

## APK öncesi kapatılması gereken eksikler

### P0 — Kabulü engelleyenler

1. **Kur'an okuyucu listesi:** Kodda 30 okuyucu seçeneği bulunuyor; ancak kullanıcının özellikle istediği sekiz isimden Ahmed Al Ajmy ve Abdullah Juhani karşılıkları mevcut listede bulunuyor. Mansour Al-Salmi, Abdulrahman Mossad, Islam Sobhi, Abdallah Kamel, Abdul Rahman Jamal Aloosi ve Ahed Bashir Zino seçenekleri mevcut listede yok. Kaynak klasörleri/ayet URL'leri doğrulanmadan isim eklenmemeli.
2. **Dinî vakit doğrulaması:** Üç kerahat süresinin her biri kodda sabit 60 dakika. Bu değer ve İşrak, Evvabin, Vitir, Teheccüd, Seher, Sahur ve İftar gösterim/bildirim saatleri güvenilir dinî kaynak ve Türkiye uygulamasıyla doğrulanmalı. Özellikle sabit dakika varsayımları kullanıcıya kesin hüküm gibi sunulmamalı.
3. **Yer tutucu dalı:** `FeatureSectionScreen.kt` içinde bilinmeyen/karşılanmayan başlıklar için hâlâ “Bu bölümün kapsamı ve içerikleri henüz tamamlanmadı.” metni var. Widget yapılandırmasından açılabilen her bölüm ve tüm ana ekran yönlendirmeleri gerçek ekranla tek tek sınanmalı.
4. **Gerçek cihaz kabulü:** Xiaomi 14 Pro üzerinde Türkçe çevrimdışı konuşma paketi, sesli zikir yanlış pozitifleri, bildirim kanalı ses/titreşim davranışı, widget yeniden boyutlandırma/launcher uyumu, yazı ölçekleri, Arapça RTL ve uzun metin taşmaları henüz fiziksel cihazda doğrulanmadı.
5. **Son dağıtım yapılandırması:** Gradle yapılandırmasında sürüm hâlâ `versionCode 1` / `versionName 0.1.0`; workflow debug APK derliyor. Nihai dağıtım sürüm numarası, release derlemesi, imzalama anahtarı ve imzalı APK doğrulaması ayrıca hazırlanmalı. İmzalama anahtarı güvenli biçimde kullanıcı/kurum kontrolünde tutulmalı.

### P1 — İstenen özelliklerle karşılaştırıldığında eksik

1. **Widget özelleştirme:** İki widget, bölüm/alt içerik seçimi ve launcher boyutuna göre kompakt/orta/tam görünüm mevcut. Ancak istenen bağımsız widget düzenleyicisi — öğeleri sürükleyip sıralama, göster/gizle, farklı kart/menü/kutu görünümleri ve widget'a özel 3/4/5 sütun — kodda doğrulanmadı. Uygulamadaki 3/4/5 sütun ayarı takip ızgarası içindir; widget düzenleyicisinin yerine geçmez.
2. **Oruç hedefi:** Kodda hedef kullanıcı tarafından girilebilir; kalıcı varsayılan hedef için gereksinimlerdeki 1.120 / 1.225 çelişkisi çözülmemiştir. Ramazan, kaza ve nafile oruçlarının ayrı raporlanması da kabul testine bağlanmalı.
3. **Hatim arşivi:** 604 sayfa takip desteği var; ancak 1995–2030 / 1995–2035 yıl aralığı kararı ve istenen 12 aylık arşiv görünümü henüz netleşmiş kabul kriteri değil.
4. **Notlarım:** Metin notu ekleme/düzenleme/silme ve arama var. Ses/görsel ekleri ve gelişmiş geri alma akışı tamamlanmış kabul edilmemeli.
5. **Geçmişlerim:** Sayaç hareketleri ve bazı geri alma kayıtları mevcut. Bütün uygulama/widget işlem türlerinin kapsanması ve silinen kayıtların 7 gün saklanması uçtan uca doğrulanmalı.
6. **Takvimim:** Hicrî tarih, dinî günler ve kişisel etkinlik akışı mevcut; etkinlik düzenleme ve bildirim/hatırlatma kabul testleri eksik.
7. **Ramazanlarım:** 30 günlük işaretleme ve arşiv temeli mevcut; sahur/iftar/dua alanları ve hatırlatmalar doğrulanmadı.
8. **Tesbihat:** Beş vakit için ayrı sayaçlar mevcut; kullanıcının istediği tam tesbihat metinleri, sıra ve adetler kaynaklarıyla son hâline getirilip test edilmeli.
9. **Kur'an çevrimdışı kullanımı:** Arapça metin yerel varlıkta, meal ilk erişimden sonra önbelleğe alınıyor; ayet sesi internetten akıyor. Tam çevrimdışı ses beklentisi varsa ayrıca çözülmeli. Ses denetim betiği URL/MP3 başlangıç verisini denetler; tilavetin doğruluğunu, tecvidi veya sesin doğru okuyucuya ait olduğunu kanıtlamaz.
10. **Canlı yayın kaydı:** Ekrandaki kayıt işlevi canlı yayının sesini kaydetmez; telefon mikrofonundan ortam sesi kaydeder. Bu ayrım arayüzde açık kalmalı ve kullanıcı beklentisiyle karşılaştırılmalı.
11. **Bulut yedekleme:** Yerel yedek var; Google Drive bağlantısı/OAuth ve otomatik bulut eşitleme yok. JSON yedeği şifrelenmiyor; bu durum kullanıcıya açıkça bildirilmeli.
12. **Yedek kapsamı:** Dinamik `ibadet_feature_*` tercihleri yedekleniyor; ancak widget bekleyen onaylarının yedekten özellikle hariç tutulması doğru güvenlik davranışı olarak korunmalı. Her veri türü için yedek/geri yükleme kabul matrisi tamamlanmalı.

### P2 — Sağlamlaştırma ve kullanılabilirlik

- Aynı anda uygulama ve widget işlemleri, yinelenen eylem/istek kimliği, sayaç taşması ve oturum geçmişi tutarlılığı için ek testler.
- Android 12+ exact alarm, Android 13+ bildirim izni, Xiaomi HyperOS pil/arka plan kısıtları ve otomatik başlatma davranışı.
- İnternet yokluğu, konum izninin kaldırılması, GPS kapalı, saat dilimi/tarih değişimi, düşük bellek ve uygulama yükseltme senaryoları.
- Erişilebilirlik etiketleri, kontrast, dokunma hedefleri, küçük ekran ve yüksek yazı ölçeği.
- Arapça metin, meal, sure/ayet sayıları ve 604 sayfa eşleşmesinin bağımsız veri doğrulaması.

## Kullanıcıdan netleştirilmesi gereken iki ürün kararı

1. Oruç hedefi: **1.120 mi, 1.225 mi?**
2. Hatim arşiv aralığı: **1995–2030 mu, 1995–2035 mi?**

Bu iki karar dışındaki teknik denetim ve uygulama çalışmaları için kullanıcıdan tekrar tekrar onay istenmesine gerek yoktur.

## Son APK kabul sırası

1. P0 maddelerini kapat ve testlerini ekle.
2. P1 özelliklerini kullanıcının gereksinimlerine göre tamamla.
3. Tüm ana ekranlar, widget işlemleri ve veri saklama için otomatik kabul testlerini tamamla.
4. Ayrı Kur'an ses kaynağı/ayet kataloğu denetimini çalıştır ve raporla.
5. Xiaomi 14 Pro fiziksel cihazında son testleri yap; yapılamayan testleri açıkça işaretle.
6. Release sürümünü ve imzalamayı hazırla; imzalı APK'yı kurup açılış/çökme/veri koruma kontrollerini yap.
7. Ancak bütün kabul maddeleri geçince ve kullanıcı açıkça istediğinde nihai APK'yı oluştur ve teslim et.

**Not:** Bu rapor kaynak kodu ve mevcut CI kanıtlarına dayanır. Kodda bir özelliğin bulunması, o özelliğin tüm cihazlarda veya bütün kullanım senaryolarında sorunsuz çalıştığını tek başına kanıtlamaz.
