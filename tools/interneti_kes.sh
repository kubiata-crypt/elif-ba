#!/bin/sh
# Öykünücünün internetini kapatır ve gerçekten kapandığını doğrular; testler çevrimdışı çalışır.
set -e
adb shell svc wifi disable
adb shell svc data disable
for _ in $(seq 30); do
    if adb shell dumpsys connectivity | grep -q 'Active default network: none'; then
        echo 'Öykünücü çevrimdışı'
        exit 0
    fi
    sleep 1
done
echo 'Öykünücünün interneti kapatılamadı' >&2
exit 1
