# Hız ve çevrimdışı ölçümleri

GitHub her yüklemede uygulamayı en eski ve en yeni sanal telefonda, **internet kapalıyken** dener
(`tools/interneti_kes.sh`). Hız, yayın sürümüyle aynı biçimde küçültülmüş uygulamada ölçülür
(`tools/hiz_olc.sh`); sınır aşılırsa derleme başarısız olur (`tools/olcum_ozeti.py`).

25 Aralık 2026 sonuçları:

| Ölçüm | Android 7 (API 24) | Android 16 (API 36) | Sınır |
|---|---|---|---|
| Açılış, hiçbir kod önceden derlenmemişken | 0,47 sn | 0,78 sn | 2,5 sn |
| Açılış, olağan kurulum | 0,43 sn | 0,44 sn | 1,5 sn |
| Ekranlar gezilirken karelerin %99'unun hazırlanma süresi | en çok 31 ms | en çok 85 ms | 300 ms |

Yayın APK'sı 3 MB'tır (ses kayıtları hariç); deneme sürümü 20 MB'tır.

Sanal telefon güçlü bir sunucuda çalışır. Ucuz veya eski bir gerçek telefonda süreler daha uzun olabilir;
gerçek telefon denemesi ayrıca gerekir.
