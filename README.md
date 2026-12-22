# İBADET

Android için Kotlin ve Jetpack Compose ile geliştirilen ibadet ve takip uygulaması. Uygulamanın görünen adı **İBADET**'tir.

## Mevcut uygulama modülleri

- Konuma göre Türkiye hesaplama yöntemiyle namaz vakitleri ve Hanefî/Şâfiî ikindi tercihi.
- Dört kartlı vakit özeti ve ana ekran widget'ı.
- İmsak, Sabah, Güneş, İşrak, Öğlen, İkindi, Akşam, Evvabin, Yatsı, Vitir ve Teheccüd için hatırlatma ayarları.
- Namaz, oruç, zikir ve 604 sayfalık hatim takip kutuları.
- Kişisel zikir sayaçları ve cihaz destekliyorsa çevrimdışı konuşma tanıma.
- Kur’an-ı Kerim Arapça metni, sure/cüz/sayfa gezinmesi, Türkçe meal önbelleği, yer imleri, ayet notları ve ayet ses oynatımı.
- Peygamberler, notlar, geçmiş işlemleri, Ramazan takibi, farz namaz tesbihatları ve Hicrî takvim.
- Altı renk teması, takip ızgarası ayarları ve dosya üzerinden yedekleme/geri yükleme.

## Teknik yapı

- Kotlin, Jetpack Compose, Material 3.
- Android minSdk 26, compileSdk 35, JDK 17.
- Namaz vakti hesabı cihazda çevrimdışı yapılır; ilk konum edinimi için cihaz konum hizmeti kullanılır.
- Kişisel kayıtlar varsayılan olarak cihazda tutulur.
- Kur’an Arapça metni ve Türkçe meal kaynakları için lisans ve kaynak bildirimleri `THIRD_PARTY_NOTICES.md` dosyasındadır.

## Derleme ve doğrulama

GitHub Actions, her değişiklikte birim testlerini ve Android debug derlemesini çalıştırır. APK dosyası yalnızca iş akışı elle başlatıldığında yayımlanır; ara commit'ler için indirme paketi oluşturulmaz.

## Geliştirme ilkeleri

- Eski `Uygulama` deposu bu projeden bağımsızdır ve değiştirilmez.
- İzinler yalnızca ilgili özellik kullanıldığında istenir.
- Dini vakit ve içeriklerde hesaplama yöntemi, kaynak ve tahmin niteliği açıkça belirtilir.
- Ses dosyaları APK içine izinsiz kopyalanmaz; ses akışı kaynağı ayrıca belirtilir.
