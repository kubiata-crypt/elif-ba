# Kur'an metni doğrulaması

**Sonuç:** Tanzil metni, Kral Fahd Kompleksi'nin (KFGQPC) Hafs metniyle 6236 ayetin tamamında karşılaştırıldı.
Kodlama farkları eşitlendikten sonra 6234 ayet aynı çıktı, **2 ayet uzman kontrolü bekliyor**.
Bu, bilgisayarla yapılan bir karşılaştırmadır; uzman onayının yerini tutmaz.

| | Kaynak | SHA-256 |
|---|---|---|
| Uygulamadaki metin | [Tanzil Uthmani 1.1](https://tanzil.net/download/) (durak, secde ve hizb işaretleriyle) | `7f30c647331a61100ebf24a80507dc0fcdd9f2df97f1312b5b2dfcb982a7f326` |
| Karşılaştırılan metin | KFGQPC Hafs, sürüm 13 ([quran-api](https://github.com/fawazahmed0/quran-api) kopyası; bazı tenvin kodları orada değiştirilmiş) | `1102ef9e0bab89a28c90b513b5281687948dddc905dcef2e1af9206bb151b91f` |

## Uzmanın bakması gerekenler

1. **2:72, "فَٱدَّٰرَْٰٔتُمْ" kelimesi:** Tanzil'de hemzenin olduğu yerde bir cezm işareti var, karşılaştırılan metinde yok.
2. **17:7, "لِيَسُـۥٓـُٔوا۟" kelimesi:** Tanzil'de küçük vav ve med işareti var, karşılaştırılan metinde yok.
3. **Durak işaretleri:** 322 ayette farklı. Bunlar mushaf baskısına göre değişebilen işaretlerdir; hangi baskının esas alınacağına uzman karar vermeli.

## Eşit sayılan kodlama farkları

Betik şu farkları hata saymaz: cezm ve okunmayan harf işaretinin kodu, açık/kapalı tenvin ayrımı,
iklabın yazılışı, hemzenin kodlanışı, ye harfinin noktası, secde üst çizgisi, imale ve işmam işaretlerinin kodu, boşluk ve uzatma çizgisi.
Bu yüzden yalnızca bu işaretlerdeki bir hata bu karşılaştırmada **görünmez**.

Tanzil, Fatiha ve Tevbe dışındaki surelerin ilk ayetinin başına besmeleyi de yazar. Karşılaştırmada ayrıldı.

## Yeniden çalıştırma

```sh
curl -LO https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/ara-quranuthmanihaf.json
python3 tools/kuran_metni_karsilastir.py ara-quranuthmanihaf.json
```

## Bozulmaya karşı koruma

Her derlemede dosyanın SHA-256 özeti denetlenir. Tek bir hareke değişse derleme durur.
