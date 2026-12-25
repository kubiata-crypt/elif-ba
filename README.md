# Elif Ba (geçici ad)

Kur'an okumayı öğreten ücretsiz, reklamsız ve çevrimdışı Android uygulaması.
Hesap istemez; ilerleme yalnızca cihazda saklanır.

**Durum:** 5. aşama (harf eğitimi). 29 harfin sayfası ve ilk iki seviyenin dersleri çalışır. Ders metinleri yalnızca Türkçedir ve uzman onayı bekler; onaysız metin yayın sürümünde görünmez. Ses ve testler henüz yok.

## Derleme

JDK 21 ve Android SDK gerekir. Android Studio ile açın ya da:

```sh
./gradlew assembleDebug                      # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest lintDebug        # birim testleri ve lint; ekran görüntüleri: app/build/screenshots
./gradlew :app:connectedDebugAndroidTest     # bağlı telefon veya öykünücü gerekir
```

GitHub her gönderimde APK'yı derler: **Actions → son çalışma → Artifacts → elif-ba-debug-apk**.

## Modüller

| Modül | Görev |
|---|---|
| `app` | Giriş noktası, gezinme, ana ekran, dil ve ayarlar |
| `core-ui` | Tema ve ortak arayüz parçaları |
| `core-data` | İlerleme ve ayarlar (Room, DataStore) |
| `core-audio` | Ses çalma (Media3) |
| `content` | Ders içeriği ve Kur'an metni |
| `feature-*` | Dersler, harfler, testler, ilerleme ekranları |

`core-audio`, `feature-quiz` ve `feature-progress` modülleri şimdilik boştur. Ortak derleme ayarları `build-logic/` içindedir.

## Ders içeriği

`content/src/main/assets/curriculum/` içindedir:

| Dosya | İçerik |
|---|---|
| `curriculum.json` | Seviyeler, dersler, harfler; bütün diller için ortak |
| `text-tr.json` | Türkçe metinler; her dil için ayrı dosya |
| `approvals.json` | Uzman onayları |

- Kur'an kelimesi içeriğe yazılmaz, `sure:ayet:kelime` adresiyle gösterilir (`1:2:3-4` gibi).
- Uzman [inceleme belgesini](docs/mufredat-inceleme.md) okur. Onayladığı her madde, belgedeki özet koduyla `approvals.json` dosyasına eklenir:
  `{"language": "tr", "item": "lesson.ikhfa", "hash": "…", "reviewer": "Ad Soyad", "date": "2026-01-31"}`
- Onaydan sonra metin veya örnek değişirse onay kendiliğinden düşer.
- İçerik değişince `python3 tools/inceleme_belgesi.py` çalıştırın; belge eskiyse testler başarısız olur.

## Kurallar

- **İnternet izni yoktur.** Bir test bunu denetler.
- **Kur'an metni** elle yazılmaz veya düzeltilmez. Dosya değişirse derleme durur ([doğrulama](docs/kuran-metni-dogrulama.md)).
- **Dinî içerik**, kaynağı ve onaylayan uzmanı belli olmadan yayın sürümüne girmez.
- **Lisansı belirsiz** metin, ses veya yazı tipi eklenmez.
- **Çeviri:** `app/src/main/res/values-<dil>/strings.xml` ekleyin. Eksik metin lint'i durdurur.

## Lisans

Kod: [Apache 2.0](LICENSE). Kur'an metni ve diğer kaynakların kendi koşulları vardır: [KAYNAKLAR.md](KAYNAKLAR.md).
