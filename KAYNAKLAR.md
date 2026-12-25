# Kaynaklar ve lisanslar

Son kontrol: 25 Aralık 2026. Burada "kullanılıyor" olarak yer almayan hiçbir metin, ses veya yazı tipi uygulamaya eklenmez.

## Uygulamada kullanılanlar

### Tanzil Kur'an metni (Osmanî, 1.1)

| | |
|---|---|
| Adres | https://tanzil.net/download/ |
| Dosya | `content/src/main/assets/quran/tanzil-uthmani-1.1.txt` |
| Lisans | Creative Commons Attribution 3.0 ve Tanzil'in kendi koşulları ([metin](https://tanzil.net/docs/text_license), sitesinden okundu) |
| Atıf | Zorunlu: "Tanzil Project" adı ve tanzil.net bağlantısı uygulamada görünür |
| Ticari kullanım | CC BY 3.0 izin verir; Tanzil koşullarında ayrıca bir yasak yazmıyor |
| Çevrimdışı dağıtım | Serbest; metin **değiştirilemez**, telif notu dosyada kalır |
| Doğrulama | [docs/kuran-metni-dogrulama.md](docs/kuran-metni-dogrulama.md) |

### Yazılım kütüphaneleri

| Kaynak | Adres | Lisans | Atıf | Ticari | Çevrimdışı dağıtım |
|---|---|---|---|---|---|
| AndroidX, Jetpack Compose, Media3, Room | https://developer.android.com/jetpack/androidx | Apache 2.0 | Lisans metni | Evet | Evet |
| Kotlin, kotlinx.serialization | https://kotlinlang.org | Apache 2.0 | Lisans metni | Evet | Evet |
| Material Symbols simgeleri | https://github.com/google/material-design-icons | Apache 2.0 | Lisans metni | Evet | Evet |

Uygulamanın içindeki kaynaklar **Ayarlar → Kaynaklar ve lisanslar** ekranında, Apache 2.0 metniyle birlikte gösterilir.
JUnit ve Robolectric yalnızca testlerde kullanılır, APK'ya girmez.

### Uygulama simgesi

Elif ve be harflerinin çizgileri [Amiri](https://github.com/aliftype/amiri) yazı tipinden (SIL OFL 1.1) alındı.

### Amiri Quran yazı tipi (1.003)

| | |
|---|---|
| Adres | https://github.com/aliftype/amiri |
| Dosya | `core-ui/src/main/res/font/amiri_quran.ttf`, 1.003 sürümünden değiştirilmeden |
| Lisans | SIL Open Font License 1.1 |
| Atıf | Lisans metni uygulamada görünür |
| Ticari kullanım | Evet; yazı tipi tek başına satılamaz |
| Çevrimdışı dağıtım | Evet |
| Denetim | Kur'an metnindeki bütün karakterleri içerir |

### Ders metinleri

Projenin kendi metinleridir; hiçbir kitaptan kopyalanmadı. Yapay zekâ taslak olarak yazdı, henüz uzman onayı yok.
Tecvid ve mahreç metinlerinin yanında, uzmanın karşılaştıracağı klasik eser bölümü yazar (Cezeriyye, Tuhfetü'l-Etfâl).

### Ses kayıtları

Uygulamada henüz kayıt yok. Kayıtlar bir hocaya [listeden](docs/kayit-listesi.md) okutulacak ve [yazılı izinle](docs/kayit-izni.md) CC BY 4.0 olarak yayımlanacak.
Okuyanın ve denetleyenin adı `content/src/main/assets/audio/recordings.json` dosyasında durur; okuyanın adı uygulamada da görünür.

## Yalnızca denetimde kullanılanlar (uygulamada ve depoda yok)

| Kaynak | Adres | Lisans | Kullanım |
|---|---|---|---|
| quran-tajweed | https://github.com/cpfair/quran-tajweed | CC BY 4.0 | Gunne, ihfa, iklab, idgam, dudak ihfası, mim idgamı, bitişik, ayrık, lazım ve arız med ile kalkale örnekleri karşılaştırıldı; diğer kurallar denetlenmedi. Veri Tanzil'in eski kodlamasına göre olduğu için dört örnek denetlenemedi: 102:4:1, 101:6:2-3, 104:4:2, 105:4:1-2 |

## Lisansı uygun, sonraki aşamalarda eklenecekler

| Kaynak | Adres | Lisans | Atıf | Ticari | Çevrimdışı dağıtım |
|---|---|---|---|---|---|
| Scheherazade New yazı tipi | https://software.sil.org/scheherazade/ | SIL OFL 1.1 | Lisans metni | Evet, tek başına satılamaz | Evet |
| Noto yazı tipleri | https://github.com/notofonts | SIL OFL 1.1 | Lisans metni | Evet, tek başına satılamaz | Evet |
| quran-tajweed işaretleri | https://github.com/cpfair/quran-tajweed | CC BY 4.0 | Zorunlu | Evet | Evet; bakımı bırakılmış, uzman kontrolü şart |

## Ses adayları (hiçbiri onaylı değil)

| Kaynak | Adres | Etiketteki lisans | Atıf | Ticari | Çevrimdışı dağıtım | Engel |
|---|---|---|---|---|---|---|
| Harf adları (28), Lingua Libre | https://commons.wikimedia.org/wiki/Category:Lingua_Libre_pronunciation-ara | AlNatiq: CC0; Rashed Aljahdali (ز ظ): CC BY 4.0; Zinou2go (ب د و): CC BY-SA 3.0 | CC0 dışındakilerde zorunlu | Evet | Evet; CC BY-SA kesiti aynı lisansla | Hoca dinlemedi. Lisanslar 25.12.2026'da Commons'tan tek tek okundu; konuşan ve yükleyen aynı kişi |
| Harf adları (29), Ruaa Ghareeb | https://commons.wikimedia.org/wiki/File:Bapron.wav ve aynı yükleyenin öbür dosyaları | CC BY-SA 4.0 | Zorunlu | Evet | Evet; aynı lisansla | Hoca dinlemedi; ض/ظ ve ح/ه dosyalarının hangi harfe ait olduğu belirsiz |
| Mahreç sesleri | https://archive.org/details/tajweed_AEAE | CC0 | Gerekmez | Evet | Evet | Dinlenmedi; hak sahipliği ve okuyucu belirsiz |
| The Arabic Alphabet 2 | https://archive.org/details/TheArabicAlphabet2_201603 | CC0 | Gerekmez | Evet | Evet | Dinlenmedi; tek parça kayıt |
| Commons kısa sureler | https://commons.wikimedia.org | Dosyaya göre CC0 veya CC BY-SA 4.0 | Dosyaya göre | Evet | Evet | Okuyucu doğrulanmış bir kâri değil |
| Husarî, öğretmen kaydı | https://archive.org/details/dhikr-alhuda-alhusary-hafs | CC BY 4.0 | Zorunlu | Evet | Evet | Etiketi yükleyen koymuş; hak sahibi olduğu kanıtlanmadı |

## Kullanılmayanlar

| Kaynak | Neden |
|---|---|
| QuranicAudio | Yalnızca kişisel kullanım izni |
| EveryAyah | Lisans koşulları doğrulanamadı |
| Kral Fahd Kompleksi yazı tipleri ve metni | Çoğaltma için yazılı izin gerektiği görünüyor; metin yalnızca karşılaştırmada kullanıldı, depoda yoktur |
| Kaide-i Nuraniyye, Alaa Masri (github.com/tahaaljabre/qaida-noorania-audio) | Belgesinde serbest lisanslı olmadığı ve okuyanın izni gerektiği yazıyor |
| Yapay ses | Harf ve Kur'an telaffuzunda güvenilir değil |
