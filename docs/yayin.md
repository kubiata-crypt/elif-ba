# APK yayımlamak

Hepsi ücretsizdir ve tarayıcıdan yapılır. Bir defalık hazırlık yaklaşık 10 dakika sürer.

## 1. İmza anahtarını oluşturun (bir kez, Windows'ta)

Anahtar, güncellemelerin gerçekten sizden geldiğini kanıtlar. **Kaybolursa** telefonlardaki uygulama bir daha
güncellenemez. **Başkasının eline geçerse** sizin adınıza güncelleme çıkarabilir.

1. [anahtar_olustur.ps1](https://github.com/kubiata-crypt/elif-ba/blob/main/tools/anahtar_olustur.ps1) sayfasını açın, sağ üstteki **indirme okuna** (Download raw file) basın.
2. İnen dosyaya **sağ tıklayın → PowerShell ile çalıştır**. (Windows 11'de önce *Diğer seçenekleri göster* gerekebilir.) Soru sorarsa **Aç** deyin.
3. Masaüstünde **elif-ba-anahtar** klasörü açılır. Bu klasörü hemen bir **USB belleğe kopyalayın**.

Klasördeki dosyaları kimseye göndermeyin, sohbete yapıştırmayın, depoya yüklemeyin.

## 2. Anahtarı GitHub'a tanıtın (bir kez)

GitHub bu bilgileri şifreli saklar; depo herkese açık olsa da kimse göremez.

1. [Depo ayarlarında Actions secrets](https://github.com/kubiata-crypt/elif-ba/settings/secrets/actions) sayfasını açın.
2. **New repository secret**'a basın.
   - **Name:** `ELIFBA_ANAHTAR`
   - **Secret:** `1-ELIFBA_ANAHTAR.txt` dosyasını açın, tümünü seçin (Ctrl+A), kopyalayın, yapıştırın.
   - **Add secret**
3. Aynısını ikinci dosya için yapın: ad `ELIFBA_SIFRE`, içerik `2-ELIFBA_SIFRE.txt`.

## 3. Yayımlayın (her sürümde)

1. [APK yayımla](https://github.com/kubiata-crypt/elif-ba/actions/workflows/release.yml) sayfasını açın, **Run workflow**'a basın.
2. Sürümü seçin:
   - **deneme:** taslak dersler görünür. Hocaya ve deneyenlere bu verilir.
   - **yayın:** yalnızca onaylı dersler görünür. En az bir dil tamamen onaylanmadan çıkmaz.
3. Yeşil **Run workflow** düğmesine basın. Birkaç dakika sonra APK [indirme sayfasında](https://github.com/kubiata-crypt/elif-ba/releases) olur.

Aynı sürüm numarasıyla ikinci kez **yayın** çıkarılamaz; önce `app/build.gradle.kts` içindeki `versionName` artırılır.

## İlk yayından önce

- [ ] Türkçe metinler onaylandı ([inceleme belgesi](mufredat-inceleme.md))
- [ ] Ses kayıtları eklendi ve dinlenip onaylandı (kayıtsız da yayımlanabilir; "Sesli eğitim" boş kalır)
- [ ] Kesin ad seçildi
- [ ] [Telefon denemesi](telefon-denemesi.md) gerçek telefonda yapıldı
- [ ] `versionName` 1.0.0 yapıldı

## Google'ın geliştirici kaydı

Google, mağaza dışındaki uygulamalar için de geliştirici kaydı istiyor (ayrıntı: [kurulum](kurulum.md)). Seçenekler:

| Yol | Ücret | Sonuç |
|---|---|---|
| Kayıt yaptırmamak | Ücretsiz | Kuralın başladığı ülkelerde kullanıcı bir defalık ayar yapar ve 24 saat bekler |
| Sınırlı dağıtım hesabı | Ücretsiz, kimlik belgesi istemez; yasal ad ve adres ister | En çok 50 telefon |
| Tam hesap | 25 dolar | Sınırsız |

Ücretler ve sınırlar Google'ın [soru-cevap](https://developer.android.com/developer-verification/guides/faq) ve
[sınırlı dağıtım](https://developer.android.com/developer-verification/guides/limited-distribution) sayfalarından alındı
(25 Aralık 2026). Bu proje ücretli bir yolu gerektirmez.
