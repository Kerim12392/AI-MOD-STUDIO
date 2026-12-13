# AI MOD STUDIO — Android kaynak paketi

**Sürüm: 0.5.0**

AI MOD STUDIO; Android üzerinde çalışan, AI destekli oyun geliştirme ve izinli mod arayüzü prototipidir. Proje dosyalarını AI ile üretir, inceler/düzenler, ZIP olarak içe ve dışa aktarır.

## Bu sürümde bulunan işlevler

- Mor/siyah Android arayüzü ve AI sohbeti.
- OpenAI uyumlu HTTPS API adresi; varsayılan AI Horde. Model listesini API üzerinden yenileme ve model seçme.
- Unity 2022.3.76f1 ve Godot 4.8 stable için oyun/mod proje şablonları.
- Godot için dokunmatik kontrollü, oynanabilir bir mini oyun şablonu (NEON ORB RUN) ve kendi projen için ayar/FPS menüsü.
- Unity için dokunmatik ayar menüsü ve hareket scripti. Projede sahne bulunmazsa Android derleme betiği basit demo sahnesi oluşturur.
- Proje Atölyesi: ZIP proje içe aktarma, dosya listesi, kaynak metnini düzenleme, AI ile dosya güncelleme, AI kod incelemesi ve ZIP dışa aktarma.
- AI proje düzenleme/gözden geçirme sırasında `.env`, kimlik bilgisi, özel anahtar ve sertifika dosyaları dışarıda bırakılır; yaygın API anahtarı/parola atamaları da maskelenir.
- Aynı anda birden fazla proje üretme/ZIP dışa aktarma isteği engellenir; içe aktarma dosya yolu, UTF-8 ve açılmış ZIP boyutu kontrollerinden geçer.
- Proje geçmişi ve son projenin uygulama belleğinde saklanması.
- AI MOD STUDIO debug APK'sı için GitHub Actions Gradle workflow'u.
- Godot 4.8 ve Unity Android için ayrı, proje bazlı GitHub Actions derleme iş akışları.

## Önemli sınırlar

Bu sürüm tam otonom oyun stüdyosu değildir. AI kod üretir ve atölye dosyaları düzenler; uygulama Android cihazda Unity/Godot motorunu çalıştırmaz, kodu derlemez veya oyun APK'sını doğrudan telefonda oluşturmaz. Oyun APK'sı için kaynak proje GitHub'a yüklenir ve ilgili Actions iş akışı çalıştırılır. Derleme sonucu başarılı olmadan APK hazır kabul edilmez.

AI Horde gönüllü çalışan modellere bağlıdır. Model bulunabilirliği, kuyruk ve yanıt kalitesi değişir; ücretsiz/sınırsız kullanım garantisi yoktur. Başka OpenAI uyumlu HTTPS API adresleri de ayarlardan girilebilir. API anahtarı kalıcı saklanmaz.

Mod menü araçları kullanıcının kendi oyununa veya resmî mod API'si olan projelere yöneliktir. Üçüncü taraf oyunlara izinsiz kod enjeksiyonu, anti-cheat aşma veya çevrimiçi oyun hilesi bu uygulamanın parçası değildir.

ZIP içe aktarma yalnızca sınırlı boyutta metin/kaynak dosyalarını alır; binary veya geçersiz UTF-8 asset'ler atlanır. Sıkıştırılmış ZIP 10 MB, açılmış toplam veri 20 MB, kaynak dosyası 350 KB ve içe aktarılan metin toplamı 2.2 MB ile sınırlıdır. İçe aktarılan veya AI tarafından yazılan kodlar otomatik çalıştırılmaz. AI'ya proje dosyası gönderirken seçilen sağlayıcının dosya içeriğini alacağını unutma; hiçbir otomatik gizli bilgi filtresi tüm anahtarları bulmayı garanti etmez.

## Android uygulamasını APK'ya dönüştürme

1. ZIP'i indirip telefonda çıkart.
2. İçindeki klasör ve dosyaları bir GitHub deposuna yükle (depo kökünde `settings.gradle` bulunmalı).
3. GitHub deposunda **Actions** sekmesini aç.
4. `Build AI MOD STUDIO APK` iş akışını çalıştır.
5. İşlem başarılı olursa Artifacts bölümünden `AI-MOD-STUDIO-debug-apk` dosyasını indir. ZIP içindeki `app-debug.apk` dosyasını telefona kur.

Bu kaynak paketi burada Android SDK üzerinde derlenmiş değildir; APK'yı GitHub Actions derlemesi üretmelidir.

## AI bağlantısı

Varsayılan API adresi: `https://oai.aihorde.net/v1`

Ayarlar > Kullanılabilir modelleri getir > model seç > Ayarları kaydet. Anonim erişim düşük öncelikli olabilir. API anahtarı yalnızca uygulama oturumu boyunca RAM'de tutulur. AI proje düzenleme/kod inceleme istekleri kaynak kodu seçilen sağlayıcıya iletir; anahtar veya gizli değerleri göndermeden önce kontrol et.

## Godot 4.8 Android APK

Oyun ZIP'inde `.github/workflows/export-android.yml` ve `export_presets.cfg` bulunur. Projeyi GitHub deposunun köküne yükle; Actions > Export Godot Android APK > Run workflow adımlarını izle. İş akışı Godot 4.8 stable, eşleşen export şablonları, Android SDK/NDK ve geçici debug imzası ayarlar. İlk derleme internet bağlantısı ve birkaç büyük indirme gerektirir.

## Unity Android APK

Unity ZIP'inde `.github/workflows/export-android.yml` bulunur. Workflow, GameCI Unity Builder kullanır. Demo sahne 3D zemini, dokunmatik hedef hareketini ve ayar menüsünü içerir; var olan sahnelerde menüyü kendin `StudioBootstrap` ile eklemelisin. GitHub Settings > Secrets and variables > Actions içine kendi geçerli Unity lisans bilgilerini `UNITY_LICENSE`, `UNITY_EMAIL` ve `UNITY_PASSWORD` isimleriyle eklemen gerekir. Unity Android Build Support ve lisans aktivasyonu gerekir; ücretsiz, anahtarsız ve her hesapta garantili bir derleme değildir.

## Hazır örnek projeler

Kaynak paketindeki `templates/godot-starter` ve `templates/unity-starter` klasörleri doğrudan motorlarda açılabilen örnek başlangıç projeleridir. Uygulama içindeki üretici de benzer temel dosyaları oluşturur ve AI yanıtıyla genişletir.

## Telefon üzerinde kullanım

Termux üzerinden mevcut GitHub depona yüklemek ve APK'yı Actions'tan almak için `TELEFONDAN_KURULUM_TR.md` dosyasındaki komutları izle.

Uygulama APK'sı kurulduktan sonra Ayarlar'dan API modelini seç. Oyun oluşturucu ile bir proje hazırla veya Atölye > ZIP içe aktar ile mevcut bir kaynak projeyi aç. Dosyayı seçip düzenle; ardından AI'ya ne eklemesini istediğini yaz. Son olarak ZIP dışa aktar ile güncel projeyi kaydet.
