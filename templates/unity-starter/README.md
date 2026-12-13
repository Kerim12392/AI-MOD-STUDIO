# Studio_Demo

Bu proje AI MOD STUDIO tarafından başlangıç şablonu olarak oluşturuldu.

Motor: UNITY
Tür: game

AI'nın ürettiği kodları çalıştırmadan önce incele.

## Unity setup

Unity 2022.3.76f1 LTS ile projeyi aç. Boş bir sahne oluştur; bir GameObject'e StudioBootstrap.cs, zemindeki 3D nesneye StudioTapMover.cs ekle. Kamera ve sprite/nesne sahnede bulunmalıdır. Menü yalnızca bu projeye eklenir ve dokunmatik ekrandaki STUDIO MENU düğmesiyle açılır.

## Android APK

GitHub deposuna yükledikten sonra Actions > Build Unity Android APK iş akışını çalıştır. GitHub Settings > Secrets and variables > Actions alanına kendi Unity lisans bilgilerini UNITY_LICENSE, UNITY_EMAIL ve UNITY_PASSWORD adlarıyla eklemen gerekir. Bunları kaynak dosyaya yazma. Unity Android Build Support ve uygun Unity lisansı gerekir; bu akış her hesapta otomatik çalışacağı garanti edilen bir ücretsiz derleyici değildir. Projede sahne yoksa derleme betiği basit bir demo sahnesi üretir; sahne varsa onu kullanır.
