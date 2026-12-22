# İBADET

Android için Kotlin ve Jetpack Compose ile geliştirilen ibadet ve takip uygulaması. Uygulamanın görünen adı **İBADET**'tir.

## Mevcut uygulama modülleri

- Konuma göre Türkiye hesaplama yöntemiyle namaz vakitleri ve Hanefî/Şâfiî ikindi tercihi.
- Namaz vakitleri özeti ve ana ekran widget'ları.
- 17 kalemli vakit çizelgesi: İmsak, Sabah, Güneş Kerahati, İşrak, Öğlen Öncesi Kerahati, Öğlen, İkindi, Akşam Öncesi Kerahati, Akşam, Evvabin, Yatsı, Vitir, Kabir Nur, Teheccüd, Seher, Sahur ve İftar.
- Vakit çizelgesinde kullanıcı tarafından değiştirilebilen sıralama; uygulama, geniş widget ve bildirim ayarlarında ortak sıralama.
- Zamanlı hatırlatmalar; Kabir Nur sabit saatli bildirim yerine "Uyumadan önce" olarak gösterilir.
- Namaz, oruç, zikir ve 604 sayfalık hatim takip kutuları.
- Kişisel zikir sayaçları ve cihaz destekliyorsa çevrimdışı konuşma tanıma.
- Kur’an-ı Kerim Arapça metni, sure/cüz/sayfa gezinmesi, Türkçe meal önbelleği, yer imleri, ayet notları ve ayet ses oynatımı.
- Hafız/ses kaynağı seçimi ve kullanıcı tarafından özel ses klasörü ekleme.
- Peygamberler, notlar, geçmiş işlemleri, Ramazan takibi, farz namaz tesbihatları ve Hicrî takvim.
- Renk temaları, takip ızgarası ayarları ve dosya üzerinden yedekleme/geri yükleme.

## Teknik yapı

- Kotlin, Jetpack Compose, Material 3.
- Android minSdk 26, compileSdk 35, CI derleme ortamı JDK 21.
- Namaz vakti hesabı cihazda çevrimdışı yapılır; ilk konum edinimi için cihaz konum hizmeti kullanılır.
- Kişisel kayıtlar varsayılan olarak cihazda tutulur.
- Kur’an Arapça metni ve Türkçe meal kaynakları için lisans ve kaynak bildirimleri `THIRD_PARTY_NOTICES.md` dosyasındadır.

## Derleme ve doğrulama

GitHub Actions, her değişiklikte birim testlerini, Android debug derlemesini ve emülatör testlerini çalıştırır. APK dosyası yalnızca iş akışı elle başlatıldığında saklanır; normal ara commit'ler için APK indirme paketi oluşturulmaz.

## Geliştirme ilkeleri

- Eski `Uygulama` deposu bu projeden bağımsızdır ve değiştirilmez.
- İzinler yalnızca ilgili özellik kullanıldığında istenir.
- Dini vakit ve içeriklerde hesaplama yöntemi, kaynak ve tahmin niteliği açıkça belirtilir.
- Ses dosyaları APK içine izinsiz kopyalanmaz; ses akışı kaynağı ayrıca belirtilir.
