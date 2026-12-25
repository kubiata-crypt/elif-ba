#!/bin/sh
# Bağlı öykünücüde ölçümleri çalıştırır; sonuçlar benchmark/build/olcum klasörüne gelir.
# Gradle'ın kendi görevi Android 7'de sonuç dosyalarını getirmediği için test doğrudan başlatılır.
set -e
if [ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" -lt 31 ]; then
    # Eski Android'de disk önbelleğini boşaltmak yönetici yetkisi ister.
    adb root
    adb wait-for-device
fi
./gradlew :app:assembleBenchmark :benchmark:assembleBenchmark
adb install -r -g app/build/outputs/apk/benchmark/app-benchmark.apk
adb install -r -g benchmark/build/outputs/apk/benchmark/benchmark-benchmark.apk

out=benchmark/build/olcum
mkdir -p "$out"
adb shell am instrument -w -e androidx.benchmark.suppressErrors EMULATOR \
    org.elifba.benchmark/androidx.test.runner.AndroidJUnitRunner | tee "$out/test.txt"
for file in $(adb shell "find /sdcard/ -name '*benchmarkData.json' 2>/dev/null" | tr -d '\r'); do
    adb pull "$file" "$out/"
done

if ! grep -q '^OK (' "$out/test.txt"; then
    adb logcat -d | grep -E 'AndroidRuntime|TestRunner: java|DEBUG|lowmemory' | tail -60
    exit 1
fi
