# Elif Ba (geçici ad)

Kur'an okumayı öğreten ücretsiz, reklamsız ve çevrimdışı Android uygulaması.
Hesap istemez; ilerleme yalnızca cihazda saklanır.

**Durum:** Yedi seviyenin bütün dersleri ve testleri çalışır: harfler, yazılış, harekeler, cezm-şedde-uzatma, kelime okuma, tecvid ve kısa sureler. İlerleme ve günlük hedef yalnızca cihazda tutulur. Ses sistemi hazırdır, hocanın kayıtları beklenir. Ders metinleri dokuz dilde taslaktır ve uzman onayı bekler (`docs/mufredat-inceleme.md`, `docs/inceleme/`); onaysız metin ve kayıt yayın sürümünde yer almaz. Çevrimdışı çalışma ve hız, eski ve yeni sanal telefonda sürekli denenir ([sonuçlar](docs/hiz-olcumleri.md)).

## Belgeler

- [Telefona kurulum](docs/kurulum.md) · [Kullanım kılavuzu](docs/kullanim.md)
- [APK yayımlamak](docs/yayin.md) · [Gerçek telefonda deneme listesi](docs/telefon-denemesi.md)
- [Kaynaklar ve lisanslar](KAYNAKLAR.md)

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

`benchmark` modülü hız ölçümüdür, uygulamaya girmez. Ortak derleme ayarları `build-logic/` içindedir.

## Ders içeriği

`content/src/main/assets/curriculum/` içindedir:

| Dosya | İçerik |
|---|---|
| `curriculum.json` | Seviyeler, dersler, harfler; bütün diller için ortak |
| `text-<dil>.json` | Ders metinleri; dokuz dilin her biri ayrı dosyadadır, aslı Türkçedir |
| `approvals.json` | Uzman onayları |

- Kur'an kelimesi içeriğe yazılmaz, `sure:ayet:kelime` adresiyle gösterilir (`1:2:3-4` gibi).
- Uzman [inceleme belgesini](docs/mufredat-inceleme.md) okur; öbür dillerin belgeleri `docs/inceleme/` klasöründedir. Onayladığı her madde, belgedeki özet koduyla `approvals.json` dosyasına eklenir:
  `{"language": "tr", "item": "lesson.ikhfa", "hash": "…", "reviewer": "Ad Soyad", "date": "2026-01-31"}`
- Onaydan sonra metin veya örnek değişirse onay kendiliğinden düşer.
- İçerik değişince `python3 tools/inceleme_belgesi.py` çalıştırın; belge eskiyse testler başarısız olur.

## Ses kayıtları

1. Hoca [izin metnini](docs/kayit-izni.md) imzalar ve [kayıt listesini](docs/kayit-listesi.md) okuyup `01.m4a`, `02.m4a` … olarak kaydeder.
2. `python3 tools/ses_aktar.py KLASÖR --okuyan "Ad Soyad"` kayıtları keser ve uygulamaya koyar (ffmpeg gerekir). Okuyuş sayısı tutmazsa hiçbir şey yazmaz.
3. Bir uzman kayıtları deneme sürümünde dinler. Onaylarsa `recordings.json` içindeki `reviewer` alanına adı yazılır; o zamana kadar kayıtlar yayın sürümünde duyulmaz.

İçerik değişince `python3 tools/kayit_listesi.py`, araç değişince `python3 tools/test_ses_aktar.py` çalıştırın.

## Kurallar

- **İnternet izni yoktur.** Bir test bunu denetler.
- **Kur'an metni** elle yazılmaz veya düzeltilmez. Dosya değişirse derleme durur ([doğrulama](docs/kuran-metni-dogrulama.md)).
- **Dinî içerik**, kaynağı ve onaylayan uzmanı belli olmadan yayın sürümüne girmez.
- **Lisansı belirsiz** metin, ses veya yazı tipi eklenmez.
- **Çeviri:** `app/src/main/res/values-<dil>/strings.xml` ekleyin. Eksik metin lint'i durdurur.

## Lisans

Kod: [Apache 2.0](LICENSE). Kur'an metni ve diğer kaynakların kendi koşulları vardır: [KAYNAKLAR.md](KAYNAKLAR.md).
