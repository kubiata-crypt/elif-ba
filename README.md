# Elif Ba (geçici ad)

Kur'an okumayı öğreten ücretsiz, reklamsız ve çevrimdışı Android uygulaması.
Hesap istemez; ilerleme yalnızca cihazda saklanır.

**Durum:** 2. aşama (kaynaklar ve Kur'an metni). Uygulama açılır, henüz ders içermez.

## Derleme

JDK 21 ve Android SDK gerekir. Android Studio ile açın ya da:

```sh
./gradlew assembleDebug                      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest lintDebug        # birim testleri ve lint
./gradlew :app:connectedDebugAndroidTest     # bağlı telefon veya öykünücü gerekir
```

GitHub her gönderimde APK'yı derler: **Actions → son çalışma → Artifacts → elif-ba-debug-apk**.

## Modüller

| Modül | Görev |
|---|---|
| `app` | Giriş noktası, gezinme |
| `core-ui` | Tema ve ortak arayüz parçaları |
| `core-data` | İlerleme ve ayarlar (Room, DataStore) |
| `core-audio` | Ses çalma (Media3) |
| `content` | Ders içeriği ve Kur'an metni |
| `feature-*` | Dersler, harfler, testler, ilerleme ekranları |

`app`, `core-ui` ve `content` dışındaki modüller şimdilik boştur. Ortak derleme ayarları `build-logic/` içindedir.

## Kurallar

- **İnternet izni yoktur.** Bir test bunu denetler.
- **Kur'an metni** elle yazılmaz veya düzeltilmez. Dosya değişirse derleme durur ([doğrulama](docs/kuran-metni-dogrulama.md)).
- **Dinî içerik**, kaynağı ve onaylayan uzmanı belli olmadan yayın sürümüne girmez.
- **Lisansı belirsiz** metin, ses veya yazı tipi eklenmez.
- **Çeviri:** `app/src/main/res/values-<dil>/strings.xml` ekleyin. Eksik metin lint'i durdurur.

## Lisans

Kod: [Apache 2.0](LICENSE). Kur'an metni ve diğer kaynakların kendi koşulları vardır: [KAYNAKLAR.md](KAYNAKLAR.md).
