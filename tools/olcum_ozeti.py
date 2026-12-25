"""Ölçüm sonuçlarını tablo olarak yazdırır; bir sınır aşılırsa hata koduyla biter.

Sınırlar bilerek geniştir: ortak kullanılan bir sunucudaki öykünücü, gerçek telefon değildir.
Amaç belirgin bir yavaşlamayı yakalamaktır.

    python3 tools/olcum_ozeti.py benchmark/build/olcum
"""

import json
import sys
from pathlib import Path

# (test, ölçü) -> (hangi değer, üst sınır)
LIMITS = {
    ("coldStartNotCompiled", "timeToInitialDisplayMs"): ("median", 4000),
    ("coldStartWithProfile", "timeToInitialDisplayMs"): ("median", 3000),
    # Bir ekran karesini hazırlama süresi. 700 ms, gözle görülen takılmadır.
    ("walkThroughScreens", "frameDurationCpuMs"): ("P99", 700),
}


def main(folder):
    rows, failed, missing = [], [], dict(LIMITS)
    for file in sorted(Path(folder).rglob("*benchmarkData.json")):
        for test in json.loads(file.read_text(encoding="utf-8"))["benchmarks"]:
            name = test["name"].split("[")[0]
            for metric, values in {**test["metrics"], **test.get("sampledMetrics", {})}.items():
                kind, limit = LIMITS.get((name, metric), ("median" if "median" in values else "P90", None))
                missing.pop((name, metric), None)
                value = values[kind]
                rows.append(f"| {name} | {metric} ({kind}) | {value:.0f} | {limit or '—'} |")
                if limit and value > limit:
                    failed.append(f"{name}: {metric} {value:.0f} > {limit}")
    print("| Ölçüm | Değer | Sonuç | Sınır |\n|---|---|---|---|")
    print("\n".join(rows))
    if missing:
        sys.exit(f"Ölçüm sonucu yok: {sorted(missing)}")
    if failed:
        sys.exit("Sınır aşıldı: " + "; ".join(failed))


if __name__ == "__main__":
    main(sys.argv[1])
