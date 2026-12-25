#!/bin/sh
# Öykünücünün internetini kapatır ve gerçekten kapandığını doğrular; testler çevrimdışı çalışır.
set -e
# Android 7'de svc işini yapar ama hata koduyla biter; asıl sonuca aşağıda bakılır.
adb shell svc wifi disable || true
adb shell svc data disable || true
for _ in $(seq 30); do
    if adb shell dumpsys connectivity | grep -q 'Active default network: none'; then
        echo 'Öykünücü çevrimdışı'
        exit 0
    fi
    sleep 1
done
echo 'Öykünücünün interneti kapatılamadı' >&2
exit 1
