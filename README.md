# İBADET

Android için ibadet takip uygulaması. Uygulamanın görünen adı **İBADET** olarak yazılır.

## Teknoloji
- Kotlin
- Jetpack Compose
- Material 3
- Yerel veri saklama (ilk aşamada)

## Geliştirme durumu
Bu depo başlangıç iskeletidir; henüz APK veya tamamlanmış uygulama değildir.
İlk hedef, Android uygulamasının açılan temel ekranını kurmak ve GitHub Actions ile
debug APK derlemesini doğrulamaktır.

## İlkeler
- Eski `Uygulama` deposu bu projeden bağımsızdır ve değiştirilmez.
- Ana işlevler internet olmadan çalışacak şekilde tasarlanır.
- Bildirim, konum, ses ve yedekleme izinleri gerektiğinde kullanıcıdan istenir.
- Namaz vakti hesaplama yöntemi ve dini içerikler güvenilir kaynaklarla doğrulanır.
