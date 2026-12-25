#!/bin/sh
# Bağlı öykünücüde ölçümleri çalıştırır; hata olursa telefonun kendi günlüğünü de yazdırır.
if [ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" -lt 31 ]; then
    # Eski Android'de disk önbelleğini boşaltmak yönetici yetkisi ister.
    adb root
    adb wait-for-device
fi
./gradlew :benchmark:connectedBenchmarkAndroidTest && exit 0
adb logcat -d | grep -E 'AndroidRuntime|TestRunner|DEBUG|Benchmark|lowmemory|am_kill|Killing' | tail -150
exit 1
