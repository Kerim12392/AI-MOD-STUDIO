# Telefonda kurulum — AI MOD STUDIO 0.5.0

Bu paket kaynak koddur; doğrudan APK değildir. Android APK'sını GitHub Actions oluşturur.

## 1) ZIP'i çıkar

İndirdiğin `AI-MOD-STUDIO-v0.5.0.zip` dosyasını telefonda bir klasöre çıkart. Klasörün içinde `settings.gradle`, `app/` ve `.github/` görünmeli.

## 2) Mevcut GitHub projesini güncelle (Termux)

Termux'ta depoyu daha önce indirdiğin klasöre geç. Örneğin:

```bash
termux-setup-storage
pkg install git unzip -y
cd ~/storage/downloads/kerim-ai-build
```

ZIP'i Downloads klasörüne indirdiysen kaynakları mevcut depo klasörüne kopyala:

```bash
unzip -o ~/storage/downloads/AI-MOD-STUDIO-v0.5.0.zip -d ~/storage/downloads/aimodstudio-new
cp -r ~/storage/downloads/aimodstudio-new/. ~/storage/downloads/kerim-ai-build/
cd ~/storage/downloads/kerim-ai-build
git status
git add -A
git commit -m "AI MOD STUDIO 0.5.0"
git push
```

`git status` çıktısını kontrol et. `git remote -v` komutuyla doğru GitHub deposunda olduğunu doğrula. Klasör yolun farklıysa komutlardaki `kerim-ai-build` kısmını kendi depo klasörünle değiştir.

## 3) APK'yı al

GitHub deposunda **Actions** sekmesini aç. `Build AI MOD STUDIO APK` iş akışını seç. `Run workflow` ile başlat. Başarılı olursa işlem sayfasındaki **Artifacts** bölümünden `AI-MOD-STUDIO-debug-apk` paketini indir; içindeki `app-debug.apk` dosyasını telefona kur.

Bu işlem başarısız olursa Actions sayfasındaki ilk kırmızı hata satırını kontrol et. Bu kaynak paketi henüz gerçek Android SDK derlemesinden geçirilmiş değildir.

## 4) AI modelini bağla

Uygulamayı açıp **AI Ayarları** sayfasında **Kullanılabilir modelleri getir** düğmesine bas. Bir model seçip ayarları kaydet. Anonim AI Horde erişimi düşük önceliklidir; bekleme ve model bulunabilirliği değişebilir.

## 5) Oyun ve proje APK'ları

- Godot: oluşturulan proje ZIP'inde `Export Godot Android APK` iş akışı bulunur. Proje dosyalarını ayrı bir GitHub deposunun köküne koyup o workflow'u çalıştır.
- Unity: `Build Unity Android APK` iş akışı için `UNITY_LICENSE`, `UNITY_EMAIL` ve `UNITY_PASSWORD` GitHub Secrets değerlerini ayarlamak gerekir. Unity lisansı/Android desteği olmadan otomatik APK üretimi garanti edilmez.

Kaynak paketini indirmek veya GitHub'a göndermek tek başına APK oluşturmaz; APK yalnızca derleme workflow'u başarılı tamamlandığında oluşur.
