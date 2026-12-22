# İBADET Projesi — Devam Notu

Son güncelleme: 22 Aralık 2026

Bu belge, başka bir ChatGPT hesabında veya yeni bir sohbette projeye kaldığımız yerden devam etmek içindir. Yeni sohbette bu dosyanın bağlantısını paylaş ve “Bu projeye bu devam notuna göre kaldığımız yerden devam et” de.

## Proje ve yetki sınırları
- Ana depo: https://github.com/esedullahu-a11y/IBADET
- Sahip/depo: esedullahu-a11y/IBADET
- Çalışma dalı: main
- Kullanıcı GitHub üzerinden doğrudan geliştirme yapma yetkisi verdi.
- Eski depo `tahakaranfil/Uygulama` kesinlikle değiştirilmemeli.
- Kod değişikliklerini mümkün olduğunca doğrudan ana depoda yap; kullanıcıdan telefonda kod düzenlemesini isteme.
- Kullanıcıya genel “çalışıyorum/yapıyorum” mesajları verme. Yalnızca doğrulanmış değişiklikleri, test sonuçlarını ve gerçek engelleri bildir.

## Çok önemli çalışma kuralı — APK
- Kullanıcı ara aşamalarda APK indirmek istemiyor.
- Eksik ve kusurlar tek tek düzeltilip test edilecek; kullanıcı yeni eksikleri bildirdikçe geliştirme devam edecek.
- Her düzeltmeden sonra APK indirmesi teklif etme veya indirmesini isteme.
- APK yalnızca kullanıcı açıkça “Artık son APK'yı hazırlayalım” (veya eşdeğeri) dediğinde hazırlanacak.
- Son APK öncesinde tüm birikmiş değişiklikler, testler ve son kontroller birlikte doğrulanmalı.
- CI'nın APK üretmesi teknik olarak mümkün olsa bile kullanıcıya ara APK indirme bağlantısı sunma.

## Kullanıcının widget gereksinimleri
1. Dua/namaz vakti widget'ından ayrı, genel amaçlı ve yapılandırılabilir bir içerik/takip widget'ı olmalı.
2. Sadece Namazlarım, Hatimlerim, Zikirlerim ile sınırlı değil; uygulamadaki bütün ana bölümleri ve içeriklerini kapsamalı.
3. Widget eklenirken yapılandırma ekranı açılmalı; kullanıcı uygulamadaki herhangi bir bölümü seçebilmeli.
4. Boyut sabit 3x2 olmamalı. Başlatıcıdan gelen gerçek boyuta göre 1x1, 2x2, 3x3 ve diğer boyutlara uyum sağlamalı.
5. Sayılabilir/takip bölümlerinde uygun +/−, tamamlanan ve kalan bilgileri; diğer bölümlerde o bölüme uygun içerik ve kısayollar gösterilmeli.
6. Widget üzerinden yapılan her veri değişikliği doğrudan kalıcı uygulama verisine yazılmamalı; önce bekleyen işlem olarak kuyruğa alınmalı.
7. Kullanıcı uygulamayı açtığında bekleyen widget işlemleri için ilgili bölüm/sekme ve onay inceleme ekranı açılmalı.
8. Kullanıcı her işlem için onay veya ret verebilmeli. Her iki karar ve zaman damgası geçmişte saklanmalı.
9. Onaylanan işlem uygulanmalı; sonradan geri alınabilmeli. Reddedilen işlem veri üzerinde değişiklik yapmamalı ve geçmişte kalmalı. Kullanıcı kararını daha sonra değiştirebilme/işlemi geri alma imkânına sahip olmalı.
10. Sadece gezinme/kısayol gibi veri değiştirmeyen dokunuşlar doğrudan ilgili bölümü açabilir; veri değiştiren widget eylemleri onay kuyruğuna girmeli.
11. Namaz vakitleri widget'ı ayrı kalmalı; genel widget ile birleştirilmemeli.

## Uygulama ana bölümleri
Ana ekranda görülen bölümler:
- Namazlarım
- Oruçlarım
- Zikirlerim
- Hatimlerim
- Kur’an-ı Kerim
- Peygamberlerimiz
- Allah
- Canlı Yayın
- Notlarım
- Geçmişlerim
- Ramazanlarım
- Farz Namazlarımın Tesbihatları
- Takvimim
- Ayarlarım
- Vakitler (namaz vakitleri ayrı widget ile de gösterilir)

## Teknik dosyalar ve mevcut durum
- `MainActivity.kt`: ana ekran ve bölüm yönlendirmesi; takip verilerinin bir kısmı burada.
- `FeatureSectionScreen.kt`: çeşitli bölümlerin kayıtları ve özellikleri.
- `AllahDhikrWidgetProvider.kt`: mevcut widget sağlayıcısı; genel amaçlı widget'a dönüştürülüyor, adı eski kalsa da mevcut widget kimliği korunmalı.
- `widget_allah.xml`: mevcut widget RemoteViews yerleşimi; genel widget için yeniden düzenleniyor.
- `widget_allah_info.xml`: AppWidget provider meta verisi; yapılandırma etkinliği ve esnek boyutlandırma ekleniyor.
- `AndroidManifest.xml`: receiver ve configure activity kayıtları.
- `PrayerWidgetProvider.kt`: namaz vakitleri widget'ı; ayrı tutulmalı.
- `WidgetActionStore.kt`: widget işlem kuyruğu için yeni veri deposu.
- `ProgressWidgetConfigureActivity.kt`: widget bölüm/içerik seçimi yapılandırma ekranı.

## Mevcut kod değişiklikleri ve CI
- Son commit: `44defa8c340df0d4db7c12ebc4dcb0a6ef92ebb4`
- Son commit mesajı: “Test Asma-ul-Husna widget selection coverage”
- Widget yapılandırma, seçilen bölüm başlığını gösterme, küçük boyutta +/− kontrolleri, Kur’an'da son konum, son not ve Hicrî/miladî takvim özeti eklendi.
- Allah bölümünde Esmâü'l-Hüsnâ isimleri seçilebilir; seçilen ismin zikir sayacı widget'tan onay kuyruğuna alınır ve uygulamada onaylanınca uygulanır.
- Widget işlem deposu karar zamanlarını ve denetim kayıtlarını saklar. Ret, onay, geri alma ve yeniden değerlendirme olayları audit geçmişine eklenir.
- Geri alma, sayaçta araya giren değişiklikleri ezmemek için önce son değeri karşılaştırır; gerekirse işlemin ters yönünü uygular.
- Ana uygulama, bekleyen widget işlemi varsa ilgili bölümü seçerek onay ekranını öne getirir.
- `WidgetActionStoreTest.kt` içinde onay/ret/geri alma/yeniden açma ve tüm Allah isimlerinin widget seçimine uygunluğu için Android testleri eklendi.
- Önceki CI derlemelerinde iki ayrı hata görüldü:
  - `strings.xml` içinde `widget_allah_description` metninde geçersiz Unicode kaçış dizisi.
  - `AllahDhikrWidgetProvider.kt` içinde `configurePending` tanımlama sırası.
- En son kod test çalıştırması: https://github.com/esedullahu-a11y/IBADET/actions/runs/51123663478 (Esmâ widget desteği öncesi; sonradan yeni commit ile iptal edildi).
- En güncel test çalıştırması, yeni test commit'i `44defa8c340df0d4db7c12ebc4dcb0a6ef92ebb4` için push sonrası tetiklenmelidir. Yeni sohbette önce Actions ve main dalını kontrol et; sonucu doğrulamadan başarılı/başarısız deme.
- Önceki başarılı test/artefakt çalıştırmaları eski kod içindi; yeni genel widget'ın tamamlandığının kanıtı değildir.
- Henüz genel widget gereksinimlerinin tamamı bitmiş veya gerçek cihazda doğrulanmış değildir. Kullanıcıya tamamlandı diye sunma.

## Test ve kalite beklentisi
- Widget işlem kuyruğu için: bekleyen işlem, ret (veri değişmez), onay (uygular), geri alma (önceki duruma döner), karar değiştirme ve geçmiş kaydı test edilmeli.
- Bölüm kataloğunun ana ekrandaki tüm bölümleri kapsadığı test edilmeli.
- 1x1, 2x2, 3x3 ve ara boyutlar için boyut uyarlama test edilmeli.
- Widget konfigürasyonu, AndroidManifest kayıtları, PendingIntent ve bölüm yönlendirmeleri test edilmeli.
- Mevcut namaz vakti widget'ının tüm vakitleri ve üç kerahat aralığını eksiksiz gösterme gereksinimi korunmalı.
- Emülatör testleri gerçek Xiaomi 14 Pro başlatıcısında görsel/işlevsel doğrulama yerine geçmez. Bu ayrımı açıkça belirt.
- Ara APK kullanıcıya indirilmek üzere verilmemeli.

## Kullanıcıyla iletişim
- Kullanıcı Android telefon (Xiaomi 14 Pro) kullanıyor, bilgisayarı yok.
- Kullanıcı kod düzenleme veya terminal işlemlerini kendisi yapmak istemiyor; yetki verdiği GitHub bağlantısı üzerinden mümkün olduğunca doğrudan uygula.
- Kullanıcı yalnızca gerçek, somut ilerleme ve engelleri duymak istiyor.
- Kullanıcı eksikleri kendisi tek tek bildirecek; bu aşamada önce widget ve onay/ret/geri alma sistemini tamamla, ardından yeni geri bildirimleri işle.
- Kullanıcıyı adıyla hitap ederek çağırma.

## Yeni sohbette ilk yapılacaklar
1. Ana depoda `main` dalının son commit'ini kontrol et.
2. Actions run `51121435067` ve daha yeni run'ların sonucunu kontrol et; gerekiyorsa job loglarını incele.
3. Derleme hatalarını düzelt; ara APK'yı kullanıcıya sunma.
4. Widget yapılandırması ve işlem kuyruğu dosyalarının gerçekten mevcut ve derlenebilir olduğunu doğrula.
5. Ardından tüm ana bölümleri kapsayan widget ve onay/ret/geri alma akışını tamamla; test ekle.
6. Kullanıcı “son APK” demeden son APK indirme bağlantısı verme.
