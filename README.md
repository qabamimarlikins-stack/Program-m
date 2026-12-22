# ALPEREN Çatı Pro 4.3
Android 6+; güncel System WebView gerekir. Dosya → PDF/görselde iki nokta ve gerçek mesafe ile ölçek, DWG/DXF için birim onayı → dış sınır (çokgen veya iki köşe dikdörtgen), mahya/kırma/dere veya dikdörtgen şablonu → yüz hesapla → eğim/yön/kot kontrolü → metraj. PDF otomatik plan sınıflandırması yapmaz; vektör ve tarama için kullanıcı sınır seçer. Kaynak çizim yüklenmeden elle çizim de kullanılabilir.
DWG: izole Web Worker içinde LibreDWG WebAssembly sürüm 0.9.17; model uzayındaki düz LINE, LWPOLYLINE, POLYLINE2D ve desteklenen INSERT blokları dönüştürülür. Eğri, daire, tarama, yazı, ölçülendirme, dış referans, bazı blok/3D nesneler eksik olabilir; arayüz atlanan nesneleri bildirir. Kapalı poligon otomatik adaydır, çatı sınıflandırması değildir. Birim ve dış sınır her zaman kullanıcı tarafından onaylanmalı. 20 MB sınırı. ASCII DXF düz çizgi ve kapalı LWPOLYLINE. PDF şifreli veya bozuk ise hata bildirir.
Mevcut proje tercih anahtarı project_v3 korunur; JSON yedeği önerilir. Dosyalar cihazda işlenir. WebView yerel assets ve cache dosyalarını sanal HTTPS origin ile sunar; dış URL istekleri reddedilir. INTERNET izni yalnızca bu WebView yerel origin mekanizmasının çalışması için gereklidir; dış aktarım özelliği yoktur.
Metraj yaklaşık; statik uygunluk, ortak kenar, bağlantı, kot, tedarik ve kesim projeden doğrulanır.
## Build
npm ci --ignore-scripts; npm test; npm run build; gradle assembleDebug lintDebug.
## LibreDWG worker licensing
dwg-worker.mjs and cad-core.js are GPL-3.0-only; separate worker communication is plain geometry messages. The unmodified upstream @mlightcad/libredwg-web 0.9.17 (GPL-3.0) npm package is pinned in package-lock.json. Source: https://github.com/mlightcad/libredwg-web and https://www.npmjs.com/package/@mlightcad/libredwg-web/v/0.9.17 ; upstream LibreDWG source: https://github.com/LibreDWG/libredwg . Upstream build steps are in the packaged cad/README.md. COPYING is included in assets. App source and worker build scripts are in this branch: https://github.com/qabamimarlikins-stack/Program-m/tree/alperen-cati.

4.1: Proje ekranında taşıyıcı türü seçilir. Çelik profil ebatı ve stok boyu elle girilir; kg/ton hesabı yapılmaz. Toplam net metre, parça adedi, kesim boyları ve stok boyu adedi üretilir. Çelik fiyatı girilirse metre bazında hesaplanır.

4.3: Uzun elemanlar için her parça bazında stok bütçesi hesaplanır; bu, ek detayının onayı değildir. OSB/membran alan + fire tahmini, membranda etkin bindirme alanı, direk uyarıları, yatay/eğimli alan ayrımı. Eski yedekler ve kullanıcı ayarları korunur.
