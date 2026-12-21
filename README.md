# ALPEREN Şantiye Yönetimi
Türkçe, tek kullanıcılı, çevrimdışı Android uygulaması. Android 6.0+ (API 23), güncel Android System WebView önerilir. Android 15 hedeflenir. Kamera için cihazın kamera uygulaması kullanılır; fotoğraf galeriden de seçilebilir. Google ML Kit'in paketlenmiş Latin OCR modeli cihazda çalışır. Fiş bilgileri tahminidir ve kullanıcı doğrulaması gerekir.

## Kurulum
GitHub Actions > ALPEREN Android APK > başarılı derleme > Artifacts > ALPEREN-Android ZIP > ALPEREN-debug.apk. APK test/debug imzasıyla oluşturulur; kalıcı üretim dağıtımından önce özel imzalama anahtarı yönetimi yapılmalıdır. Android Studio ile açılabilir: JDK 17, Gradle 8.9, Android SDK 35. `gradle assembleDebug`.

## İşleyiş
- Birden fazla şantiye, gelir/gider defteri ve yakıt: yakıt gideri kasa hesabına otomatik eklenir.
- Personel kartı; tam/yarım gün, mesai bedeli, avans ve ödeme; kalan = gün × ücret + mesai - avans - ödeme.
- Cari, stok, bakım ve yevmiye ayrı takip edilir; gerçek kasa ödemeleri ayrıca kasa kaydı gerektirir.
- Görev, şantiye günlüğü, araç bakım, stok, cari, namaz ve kişisel program. Namaz vakitleri elle girilir; otomatik vakit sağlayıcısı yok.
- Hatırlatmalar tek seferlik Android bildirimleridir; sistem pil ve bildirim ayarlarına bağlı olarak gecikebilir. Yeniden başlatmada planları yeniler.
- PDF: rapor ekranında Android yazdırma penceresinden “PDF olarak kaydet”. Excel: noktalı virgüllü UTF-8 CSV; gerçek .xlsx değildir.
- Yedek: kayıtları ve fotoğrafları JSON olarak dışarı aktar. Yedeği güvenli sakla; dışa aktarılan dosya şifreli değildir. Geri yükleme var olan kayıtları değiştirir.
- İsteğe bağlı cihaz ekran kilidi/parmak izi doğrulaması. Bu uygulama seviyesinde giriş korumasıdır, bağımsız şifreli veri kasası değildir.
- Kamera ve biyometri gerçek telefon üzerinde doğrulanmalıdır. Test APK üretim yayını değildir.
- Kaynak kodu herkese açık olabilir; iş verileri GitHub'a yüklenmez. Uygulamanın internet izni yoktur.

## Testler
`node tests/logic.test.js`: hesaplama, OCR ayrıştırma, şantiye filtresi, kayıt ve yedek doğrulama, temel kaçış kontrolleri.
Actions: Android birim testi, debug derleme, lint, APK imza doğrulama. Gerçek kamera/bildirim testi ayrıca yapılmalıdır.
