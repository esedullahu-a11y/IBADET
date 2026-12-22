# İBADET — İlk Genel Kod Denetimi

Denetim tarihi: 22.12.2026  
Kapsam: GitHub `main` dalındaki kaynak kodu ve Actions çalışmaları. Bu denetim kaynak kodu incelemesidir; Xiaomi 14 Pro üzerinde fiziksel cihaz testi değildir.

## Genel sonuç

**Proje çalışır bir temel ve bazı gelişmiş özellikler içeriyor; ancak kullanıcının tüm isteklerini karşılayan tamamlanmış ürün değil.** Özellikle bazı ana bölümler yer tutucu/temel durumda, widget özelleştirme ve bulut yedekleme yok, istenen bazı Kur’an okuyucuları listede bulunmuyor.

## Kaynak kodunda doğrulananlar

- Ana ekran ve bölüm kartları mevcut.
- Namaz vakitleri için Türkiye yöntemi, Hanefî/Şâfiî tercihi ve konum tabanlı hesaplama mevcut.
- Namaz vakti bildirimleri, her tanımlı vakit için aç/kapat; ses/titreşim tercihleri ve özel ses seçimi mevcut.
- Yazı ve görsel ölçek ayarları ana Compose yoğunluğuna uygulanıyor; tema ve takip kutusu sütun/boyut ayarları mevcut.
- Yerel JSON yedek oluşturma ve geri yükleme mevcut; ekranda yedeğin şifrelenmediği belirtiliyor.
- Namaz/oruç/hatim gibi takip ekranları mevcut.
- Zikirlerim ekranında yerel sayaçlar, +/−, yeni zikir ekleme ve cihaz destekliyorsa on-device SpeechRecognizer ile Türkçe çevrimdışı tanıma akışı mevcut.
- Allah ekranında Allah ilk sırada; geleneksel 99'luk tertip, Kur’an'da ayrıca geçen isim/nitelemeler ve hadislerde ayrıca bildirilenler ayrı gruplarda. Kaynak çerçevesi açıklanıyor.
- Allah widget'ı ve namaz widget'ı kayıtlı.
- Kur’an okuyucu ekranında Arapça metin var; meal sure bazında indirilip SharedPreferences içinde önbelleğe alınıyor. Ayet sesi internetten akıyor.
- Peygamberler ekranında kaynak notları ve kesinlik ayrımları içeren profiller mevcut.
- Takvimde Hicrî tarih, tahminî dinî günler ve kişisel etkinlik ekleme/silme mevcut.

## Tespit edilen eksikler / riskler

### P0 — Nihai sürümden önce giderilmeli
1. `FeatureSectionScreen.kt` genel `else` dalı hâlâ “Bu bölümün kapsamı ve içerikleri henüz tamamlanmadı” yer tutucusunu gösteriyor. Ana ekranda tanımlı her bölümün yönlendirmesi ve içeriği tek tek doğrulanmalı.
2. Kur’an okuyucusundaki mevcut okuyucu listesi kullanıcının istediği listeyle örtüşmüyor. İstenen Mansour Al-Salmi, Abdulrahman Mossad, Islam Sobhi, Abdallah Kamel, Abdul Rahman Jamal Aloosi, Ahmed Al Ajmy, Ahed Bashir Zino ve Abdullah Juhani kaynak/URL eşleşmeleriyle eklenmeli; yalnızca doğrulanmış ses yolları sunulmalı.
3. Çevrimdışı sesli zikir, cihazda uygun Türkçe konuşma modeli kurulu olmasına bağlı. Bu nedenle “her cihazda çevrimdışı çalışır” garantisi verilemez. Xiaomi 14 Pro üzerinde Türkçe paket/servis ve yanlış sayım testleri yapılmalı.
4. Son workflow #199'da birim testleri ve APK derleme adımı başarılı; emülatör kaynak bağlantısı testi son kontrolde sürüyordu. Sonuç tamamlanmadan CI bütünü başarılı sayılmamalı.
5. Yeni dokümantasyon commit'i sonrası workflow #200 beklemede. Bu rapor hazırlanırken sonuçlanmamıştı.

### P1 — Kullanıcı istekleriyle karşılaştırıldığında eksik
1. Widget sisteminde iki widget var; fakat kullanıcı istediği genel widget düzenleyicisi (sürükle/sırala, göster/gizle, farklı kart/menü/kutu görünümü, bağımsız 3/4/5 sütun ve varsayılan düzene dön) görünmüyor.
2. Yerel yedekleme mevcut; Google Drive OAuth/bağlama ve otomatik bulut senkronizasyonu mevcut değil.
3. Notlarımda metin ekleme/düzenleme/silme var; ses/görsel ekleri, arama ve gelişmiş geçmiş/geri alma görünmüyor.
4. Geçmişlerim temel takip işaretlemelerini gösteriyor ve geri alma sunuyor; tüm uygulama/widget işlemlerini kapsayan, 7 gün silinen kayıt saklayan kapsamlı geçmiş değil.
5. Takvimim kişisel etkinlik ekleme/silme sunuyor; etkinlik düzenleme ve bildirim/hatırlatma görünmüyor.
6. Ramazanlarım 30 gün takibi ve arşiv sunuyor; sahur/iftar/dua alanları ve bildirimleri görünmüyor.
7. Hatimlerim temel sayfa işaretleme ekranına dayanıyor; 12 aylık gelişmiş arşiv ve kullanıcının istediği yıl aralığı henüz doğrulanmadı.
8. Namazlarım ve oruçlarım için gelişmiş kategori/alt tür, hedef, aylık/yıllık rapor ve tüm istenen nafile seçeneklerin tamamı kod üzerinden doğrulanmalı.
9. Farz namaz tesbihatında ayrı sayaçlar var; kullanıcının istediği tam tesbihat metin/sırası ve adetleri tanımlı görünmüyor.
10. Vakit hesaplama/hatırlatma listesinde Güneş, İşrak, Evvabin, Vitir ve Teheccüd gibi türetilmiş saatler de var. Bunların dinî açıklaması, hesaplama yöntemi ve kullanıcının istediği ekrandaki sırası açıkça tanımlanmalı; sabit dakika varsayımları yerel/uzman doğrulamasından geçmeli.

### P2 — Sağlamlaştırma ve kullanılabilirlik
1. Yedekleme formatı sürüm numarası içeriyor ancak geri yükleme öncesi doğrulama, bozuk/çok büyük dosya sınırı, atomik geri yükleme ve şifreleme testleri eklenmeli.
2. Sayaçlarda uygulama ve widget arasında çift yönlü senkronizasyon, aynı anda güncelleme ve taşma testleri yapılmalı.
3. Android bildirim kanalı ses/titreşim ayarları kanal oluşturulduktan sonra sistem tarafından sabitlenebilir; özel ses değişiminde kanal yenileme ve Android sürümü davranışı gerçek cihazda doğrulanmalı.
4. Erişilebilirlik, ekran okuyucu etiketleri, dokunma hedefleri, Arapça metin/RTL ve küçük ekran/ölçek uçları test edilmeli.
5. Tüm önemli verilerin yedek kapsamı ve silme/geri alma kuralları tek tek doğrulanmalı.

## Kullanıcıdan netleştirilmesi gereken iki çelişkili tanım
- Oruç hedefi: 1.120 mi, 1.225 mi?
- Hatim arşiv yılı: 1995–2030 mu, 1995–2035 mi?

Bu iki konu dışında, kod denetimine devam etmek için kullanıcıdan tekrar tekrar onay istenmesine gerek yoktur.

## CI snapshot
- Workflow #199 / run ID `51092701429`: birim testleri ve `:app:assembleDebug` adımı başarılıydı; emülatör kaynak bağlantısı testi son kontrolde çalışıyordu.
- Workflow #200: gereksinim dokümanı commit'i sonrası beklemede.
- Bu rapor, son workflow'ların nihai sonucunu veya fiziksel cihaz testini temsil etmez.

## Sonraki teknik kabul sırası
1. CI #199 ve #200 nihai sonuçlarını doğrula.
2. Yer tutucu ekranları ve ana ekran yönlendirmelerini kapat.
3. Kur’an okuyucu listesi ve ayet/ses kaynaklarını doğrula.
4. Widget düzenleyici ve eksik ana ekran işlevlerini uygula.
5. Yedekleme, geçmiş, not, takvim ve Ramazan eksiklerini tamamla.
6. İstenen tüm ekranlar için otomatik testler; ardından Xiaomi 14 Pro gerçek cihaz testi.
7. Ancak tüm kabul ölçütleri geçince nihai APK oluştur ve teslim et.
