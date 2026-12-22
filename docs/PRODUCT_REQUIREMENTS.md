# İBADET — Ürün Gereksinimleri ve Tamamlanma Kontrol Listesi

Bu belge, proje boyunca verilen kullanıcı isteklerini tek yerde toplar. Kodda bulunan bir özellik, aşağıdaki kabul ölçütleri test edilmeden "tamamlandı" sayılmaz. Durumlar: **Mevcut/temel** = kodda bir kısmı var; **Eksik** = geliştirme veya doğrulama gerekiyor; **Karar gerekli** = kullanıcıdan gelen iki farklı değer çelişiyor.

## 1. Genel ürün ilkeleri
- Android uygulaması: **İBADET**. Öncelikli test cihazı Xiaomi 14 Pro; yalnız telefonla kullanım.
- Temel işlevler internet olmadan çalışmalı. İnternet gerektiren içerik ilk erişimde alınmalı ve mümkünse yerelde önbelleğe alınmalı.
- Kayıtlar kullanıcı açıkça istemedikçe silinmemeli. Geri alma ve yedekleme güvenilir olmalı.
- Arayüz okunaklı, sade, tutarlı; seçilen tema ve ölçek ayarları uygulama yeniden açıldığında korunmalı.
- İzin istenen özelliklerde neden izin gerektiği açıklanmalı; izin yoksa sahte veri gösterilmemeli.
- Dinî metinler ve kaynaklar doğrulanmalı; emin olunmayan ayet/hadis veya isim kesin bilgi gibi sunulmamalı.
- Nihai APK ancak tüm ana özellikler ve testler tamamlandıktan sonra teslim edilmeli.

## 2. Ana ekran ve gezinme
- Ana başlık ve uygulama adı İBADET.
- Vakit kartları: ŞU ANKİ VAKİT, GEÇEN SÜRE, KALAN SÜRE, SONRAKİ VAKTİN ZAMANI.
- Konumu al / yenile; konum alınamadığında doğru durum mesajı göster.
- Kullanıcının belirttiği ana bölümler:
  1. Namazlarım
  2. Oruçlarım
  3. Zikirlerim
  4. Hatimlerim
  5. Peygamberlerimiz
  6. Kur’an-ı Kerim
  7. Notlarım
  8. Geçmişlerim
  9. Farz Namazlarımın Tesbihatları
  10. Ramazanlarım
  11. Takvimim
  12. Ayarlarım
- "Öne Çıkan Özellikler", "Hakkımızda/Hakkımda", "Diğer Seçenekler/Diğer Özellikler" ve "İmanla, Huzurla, Daima" bölümleri gösterilmemeli.
- Her ana bölüm doğru ekrana gitmeli; boş/yer tutucu ekranlar nihai sürümde kalmamalı.

## 3. Namaz vakitleri
- Türkiye hesaplama yöntemi; Hanefî/Şâfiî ikindi tercihi.
- Sabah, güneş, öğlen, ikindi, akşam, yatsı vakitleri; cihazın saat dilimi ve konumu ile hesaplama.
- Vakitler yerel hesaplanmalı; periyodik güncelleme ve doğru sonraki vakit geri sayımı.
- Konum izni, GPS/konum yenileme ve konum yokken hata durumu.
- Vakit bildirimleri her vakit için ayrı aç/kapat.
- Her vakit için ses ve titreşim ayrı ayarlanabilmeli; bildirim sesi seçme/önizleme/sıfırlama; hatırlatma süresi; sistem ses ve bildirim kanalı kısıtları açıkça ele alınmalı.
- Kesin alarm ve bildirim izinleri Android sürümlerine uygun yönetilmeli.
- Ana ekran ve widget verileri eşzamanlı olmalı.

## 4. Namazlarım
- Farz namazlar her vakit için ayrı takip edilmeli.
- Sünnetler: sabah sünneti; öğlen ilk/son sünnet; ikindi sünneti; akşam sünneti; yatsı ilk/son sünnet.
- Nafile/özel namaz seçenekleri: Vitir, Cuma, Şükür, İşrak, Seher, Kadir, Miraç, Berat, Evvabin, Mevlid, Regaip, Teheccüd, Kabir Nur, Ramazan ve bayram namazları.
- Günlük/aylık/yıllık hedefler ve toplamlar.
- Sayı kutuları 1–100 sayfa düzeni, işaretleme/geri alma, kalıcı kayıt; sütun sayısı ve kutu boyutu ayarı.
- Namaz türlerinin fıkhî sınıflandırması dikkatli ve açıklamalı olmalı; farz/sünnet/nafile birbirine karıştırılmamalı.

## 5. Oruçlarım
- Günlük ve toplam oruç takibi; hedef, geçmiş ve arşiv.
- Hedef sayısı için konuşmalarda **1.120** ve **1.225** değerleri geçti. Nihai hedef kullanıcı onayı olmadan sabitlenmemeli.
- Ramazan ve kaza/nafile oruçları ayrı kategoriler olarak desteklenmeli.

## 6. Zikirlerim
- Kişisel zikir ekleme, adlandırma, sayaç, hedef, geçmiş ve geri alma.
- Manuel +1/−1; azaltma sıfırın altına inmemeli.
- Sesli zikir algılama çevrimdışı çalışmalı; Xiaomi 14 Pro üzerinde gerçek cihaz testi yapılmalı.
- Türkçe telaffuz, tekrar sayımı, yanlış pozitifler ve aynı sesin birden fazla sayılmasını önleme test edilmeli.
- Kullanıcı tarafından sonradan eklenen zikirler kalıcı saklanmalı.
- Kullanıcının isteği: mevcut ve gelecekte eklenecek zikirlerin başlangıç sayısı **4.335.660**. Bu varsayılan davranış ayarlarda açıkça açıklanmalı; kullanıcı sıfırlama/manuel değişiklik yapabilmeli.
- Zikirlerim ve Allah ekranındaki Allah sayacı aynı veriyi göstermeli ve senkronize olmalı.

## 7. Allah / Esmâ-i Hüsnâ
- Ana ekranda **Allah** adlı ayrı sekme.
- Allah ismi ilk sırada.
- Meşhur 99'luk tertip ile Kur’an'da ve sahih hadislerde ayrıca geçen isim/nitelemeler ayrı, kaynaklı gruplar hâlinde sunulmalı.
- Allah'ın isimlerinin yalnız 99 ile sınırlı olduğu iddia edilmemeli; farklı tertip ve rivayetler belirtilmeli.
- Her isimde Arapça yazım, Türkçe ad, anlam ve kaynak gösterilmeli.
- Her isim seçildiğinde manuel ve sesli zikir sayımı; +1/−1; sayaç kalıcılığı.
- Başlangıç sayısı 4.335.660; sayaçta taşma/negatif değer ve eşzamanlama testleri.
- Kaynak gösterimleri ayet/sure veya hadis kitabı/bölüm bilgisiyle doğrulanmalı.

## 8. Hatimlerim
- Mushaf düzeninde 604 sayfa, 30 cüz; sayfa/cüz bazlı takip.
- Tamamlanan sayfalar, ilerleme, hatim geçmişi ve arşivi.
- 12 ay görünümü ve aylık takip.
- Kullanıcı aralığı konusunda iki istek verdi: **1995–2030** ve **1995–2035**. Arşiv yılı aralığı netleştirilmeli; takvim yılı varsayılanı ayrıca tanımlanmalı.
- Sayfa numaraları eksiksiz ve karışmadan gösterilmeli.

## 9. Kur’an-ı Kerim
- 114 sure, 6.236 ayet, 604 sayfa, 30 cüz.
- Arapça metin güvenilir mushaf kaynağıyla doğrulanmalı; ayet metni hiçbir şekilde uydurulmamalı.
- Türkçe meal, ilk indirmeden sonra çevrimdışı önbellekten okunabilmeli.
- Sure/ayet/cüz/sayfa gezinme; kaldığın yerden devam; yer imi ve not.
- Ayet seslendirme, okuyucu seçimi, tekrar (10 kez/sınırsız), ayeti takip, otomatik sonraki ayet ve bağımsız aç/kapat kontrolleri.
- Kullanıcının istediği okuyucular: Mansour Al-Salmi; Abdulrahman Mossad; Islam Sobhi/Subhi; Abdallah Kamel; Abdul Rahman Jamal Aloosi; Ahmed Al Ajmy; Ahed Bashir Zino; Abdullah Juhani.
- Ayete dokunma ile takip/ses davranışı, duraklatma ve 3 saniye sonra devam gibi tanımlı etkileşimler gerçek cihazda test edilmeli.
- Telif ve kaynak kullanım koşulları gözetilmeli.

## 10. Peygamberlerimiz
- Peygamberler listesi, güvenilir kaynaklı kısa biyografiler ve temel bilgiler.
- Kaynaklar ve kesinlik dereceleri belirtilmeli; ihtilaflı rivayetler kesin bilgi gibi sunulmamalı.
- Bölümde yer tutucu metin kalmamalı.

## 11. Farz Namazlarımın Tesbihatları
- Sabah, Öğlen, İkindi, Akşam, Yatsı için ayrı sayaç.
- Manuel artırma/azaltma, sıfırlama öncesi onay, geçmiş ve kalıcılık.
- Kullanıcı tarafından istenen tesbihat sırası ve adetleri açıkça gösterilmeli; varsayılan dinî uygulama kullanıcıya dayatılmamalı.

## 12. Ramazanlarım
- 30 günlük Ramazan çizelgesi; günlük işaretleme ve ilerleme.
- Yeni Ramazan başlatma; önceki Ramazanları hicrî yıl ile arşivleme.
- Sahur, iftar ve dua alanları; uygun hatırlatmalar.
- Bir önceki yıl kayıtları yeni dönemde silinmemeli.

## 13. Takvimim
- Hicrî ve miladî tarih birlikte.
- Dinî günler ve geceler; Ramazan/bayram geri sayımları.
- Kişisel etkinlik ekleme, düzenleme, silme ve bildirim.
- Hicrî tarihler hesaplama ve hilal gözlemine göre bir gün değişebileceği notu.
- Yerel takvim verisi ve hatırlatmalar test edilmeli.

## 14. Notlarım
- Not ekle/düzenle/sil; yanlışlıkla silmeye karşı geri al.
- Tarih/saat, bölüm bağlantısı, arama.
- Ses ve görsel ekleri.
- Kalıcı yerel kayıt; yedekleme ve geri yükleme.

## 15. Geçmişlerim
- Namaz, oruç, zikir, hatim, widget ve diğer kullanıcı işlemleri zaman damgasıyla kaydedilmeli.
- Filtreleme/arama ve geri alma.
- Silinen kayıtlar 7 gün saklanmalı; kalıcı silme öncesi onay.
- Geçmiş kaydı ile güncel sayaç/takip verisi tutarlı olmalı.

## 16. Widget sistemi
- Namaz vakti widget'ı ve Allah zikir widget'ı.
- Uygulama ve widget arasında çift yönlü veri senkronizasyonu.
- Widget yerleşimi, boyutu, yazı ölçeği, görsel ölçeği.
- Kullanıcı isteği: farklı widget görünümleri; buton/menü/kart/kutu; 3/4/5 sütun; sıralama ve görünürlük; yeniden boyutlandırma; varsayılan düzene dönme.
- Widget düğmeleri uygulamadaki sayaçları doğru değiştirmeli; uygulama değişiklikleri widget'a yansımalı.
- Android ana ekran/launcher farklılıkları ve gerçek cihaz davranışı test edilmeli.

## 17. Ayarlarım
- Temalar: zümrüt, mint, gece mavisi, ametist, siyah/altın, okyanus.
- Yazı boyutu ve görsel/arayüz yakınlaştırma tüm sekmelere uygulanmalı; kalıcı olmalı.
- Widget ve uygulama görünümü ayrı ayrı düzenlenebilmeli.
- Takip kutusu sütun sayısı 3/4/5 ve kutu boyutu.
- Ses, titreşim, bildirim ve vakit bazında ayrı tercih.
- Konum, namaz hesaplama yöntemi ve ikindi mezhebi.
- Hesap/oturum, yedekleme, gizlilik, mikrofon izni ve izin açıklaması.
- Varsayılan ayarlara dönme; veri silme öncesi açık onay.
- Gerçekte bulunmayan ayar seçenekleri gösterilmemeli.

## 18. Yedekleme, hesap ve gizlilik
- Yerel otomatik kayıt.
- Tek dosyaya dışa aktarma ve geri yükleme; yedek formatı sürümlenmeli ve bozuk dosya kontrolü olmalı.
- Google Drive yedekleme ancak kullanıcı açıkça bağlayıp izin verirse.
- E-posta/hesap oturumu ve bulut senkronizasyonu gerekiyorsa güvenli OAuth akışı.
- Senkronizasyon durumu, son yedek tarihi ve hata bildirimi.
- Hassas veriler gereksiz yere toplanmamalı; gizlilik açıklaması ve izin yönetimi.
- Şifrelenmeyen yedek dosyası varsa bu açıkça belirtilmeli; güvenli şifreli yedek tercih edilmeli.

## 19. Genel kalite ve kabul testleri
- Android birim testleri, Compose UI testleri, emülatör testleri ve mümkünse Xiaomi 14 Pro gerçek cihaz testleri.
- Uygulama ilk açılış, izin reddi, çevrimdışı mod, yeniden başlatma, tarih değişimi, saat dilimi değişimi, düşük bellek ve süreç sonlandırma senaryoları.
- Tüm sayaçlarda +1/−1, alt sınır, başlangıç değeri, kalıcı kayıt, eşzamanlama.
- Tüm sekmelerde metin taşması, Arapça karakterler, küçük/büyük ekran, yazı/görsel ölçekleri.
- Bildirimlerin Android 13+ izinleri ve Android 12+ exact alarm koşulları.
- Widget ekleme, kaldırma, yeniden boyutlandırma, butonlar ve launcher uyumluluğu.
- Kaynak linklerinin açılması; ağ yokken uygun geri bildirim.
- Erişilebilirlik: ekran okuyucu etiketleri, yeterli kontrast, dokunma hedefleri.
- Gizlilik: mikrofon ve konum sadece gerekli olduğunda; açık izin; veri silme/yedekleme davranışı.
- Nihai APK imza/versiyon, kurulum, başlatma, çökme kontrolü ve artifact doğrulaması.

## 20. Açık kararlar
1. Oruç hedefi: 1.120 mi, 1.225 mi?
2. Hatim arşiv yılı aralığı: 1995–2030 mu, 1995–2035 mi?
3. İstekte geçen 12. ana bölüm için Takvimim kullanımı burada tanımlandı; ana ekrandaki sıra ve adlar son tasarımda kullanıcı isteğiyle karşılaştırılmalı.
4. Herhangi bir sayaç için 4.335.660 varsayılanı değiştirilecekse, hangi sayaçlar kapsam dışı kalacak açıkça belirlenmeli.

---
Bu belge bir gereksinim/denetim kaydıdır; tek başına özelliklerin uygulandığını göstermez. Her madde kod, test ve cihaz davranışıyla doğrulanmalıdır.
