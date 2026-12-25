#!/usr/bin/env python3
"""Hocanın kayıtlarını (docs/kayit-listesi.md) parçalara ayırıp uygulamaya koyar.

Kullanım: python3 tools/ses_aktar.py KLASÖR --okuyan "Ad Soyad" [--denetleyen "Ad Soyad"]

Klasördeki 01.m4a, 02.m4a … dosyaları sessizliklerden kesilir. Bir dosyadaki okuyuş sayısı
listeyle tutmazsa hiçbir şey yazılmaz. Eksik dosyalar sonra eklenebilir.
--denetleyen verilmezse kayıtlar onaysız sayılır ve yayın sürümünde duyulmaz.
ffmpeg gerekir.
"""
import argparse
import hashlib
import json
import math
import re
import subprocess
import sys
import tempfile
from array import array
from pathlib import Path

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from kayit_listesi import sessions  # noqa: E402

RATE = 16000
FRAME = RATE // 50  # 20 ms
MIN_PAUSE = 1.5  # saniye; ayet içindeki kısa duraklar kesilmez
MIN_LENGTH = 0.08  # daha kısa sesler tıkırtıdır
BEFORE, AFTER = 0.12, 0.25  # okuyuşun başı ve sonu yutulmasın
PEAK_DB, MAX_GAIN_DB = -3.0, 24.0


def levels(path):
    """Her 20 ms için ses düzeyi (dB)."""
    raw = subprocess.run(
        ["ffmpeg", "-v", "error", "-nostdin", "-i", str(path), "-ac", "1", "-ar", str(RATE), "-f", "s16le", "-"],
        check=True, capture_output=True).stdout
    samples = array("h", raw[:len(raw) // 2 * 2])
    if sys.byteorder == "big":
        samples.byteswap()
    out = []
    for i in range(0, len(samples) - FRAME + 1, FRAME):
        power = sum(s * s for s in samples[i:i + FRAME]) / FRAME
        out.append(10 * math.log10(power / 32768 ** 2 + 1e-12))
    return out


def split(path):
    """Okuyuşların (başlangıç, bitiş) saniyeleri."""
    db = levels(path)
    if not db:
        return []
    ordered = sorted(db)
    noise, loud = ordered[len(ordered) // 10], ordered[int(len(ordered) * 0.98)]
    # Oda gürültüsü ile ses arasında, gürültüye yakın bir eşik.
    threshold = max(noise + (loud - noise) * 0.3, loud - 40)
    segments = []
    for i, value in enumerate(db):
        if value < threshold:
            continue
        start, end = i / 50, (i + 1) / 50
        if segments and start - segments[-1][1] < MIN_PAUSE:
            segments[-1][1] = end
        else:
            segments.append([start, end])
    return [(a, b) for a, b in segments if b - a >= MIN_LENGTH]


def encode(source, start, end, target):
    begin, length = max(0.0, start - BEFORE), end - start + BEFORE + AFTER
    cut = ["-ss", f"{begin:.3f}", "-t", f"{length:.3f}", "-i", str(source)]
    report = subprocess.run(["ffmpeg", "-hide_banner", "-nostdin", *cut, "-ac", "1", "-af", "volumedetect", "-f", "null", "-"],
                            check=True, capture_output=True, text=True).stderr
    peak = float(re.search(r"max_volume: (-?[\d.]+) dB", report)[1])
    gain = min(PEAK_DB - peak, MAX_GAIN_DB)
    subprocess.run(
        ["ffmpeg", "-v", "error", "-nostdin", "-y", *cut, "-map_metadata", "-1", "-ac", "1", "-ar", "48000",
         "-af", f"volume={gain:.2f}dB,afade=t=in:d=0.02,afade=t=out:st={length - 0.05:.3f}:d=0.05",
         "-c:a", "libopus", "-b:a", "48k", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(target)],
        check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("folder", type=Path)
    parser.add_argument("--okuyan", required=True)
    parser.add_argument("--denetleyen", default="")
    parser.add_argument("--hedef", type=Path, default=ROOT / "content/src/main/assets/audio", help=argparse.SUPPRESS)
    args = parser.parse_args()

    files = {}
    for path in sorted(args.folder.iterdir()):
        if path.is_file() and path.stem.isdigit():
            if int(path.stem) in files:
                sys.exit(f"Aynı numaralı iki dosya var: {path.name}, {files[int(path.stem)].name}")
            files[int(path.stem)] = path
    plan = {number: rows for number, (_, _, rows) in enumerate(sessions(), 1)}
    if not files:
        sys.exit("Klasörde 01, 02 … adlı ses dosyası yok.")

    jobs, problems = [], []
    for number, path in files.items():
        if number not in plan:
            problems.append(f"{path.name}: listede bu numara yok")
            continue
        found = split(path)
        if len(found) != len(plan[number]):
            times = ", ".join(f"{a:.1f}-{b:.1f}" for a, b in found)
            problems.append(f"{path.name}: {len(plan[number])} okuyuş bekleniyordu, {len(found)} bulundu ({times})")
            continue
        jobs += [(path, a, b, clip) for (a, b), (clip, _) in zip(found, plan[number])]
    if problems:
        sys.exit("Hiçbir kayıt eklenmedi:\n" + "\n".join(problems))

    manifest_path = args.hedef / "recordings.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    if manifest["clips"] and manifest["reader"] != args.okuyan:
        sys.exit(f"Uygulamadaki kayıtlar başka birine ait: {manifest['reader']}")
    with tempfile.TemporaryDirectory() as temp:
        for path, start, end, clip in jobs:
            encode(path, start, end, Path(temp) / f"{clip}.ogg")
        for *_, clip in jobs:
            data = (Path(temp) / f"{clip}.ogg").read_bytes()
            (args.hedef / f"{clip}.ogg").write_bytes(data)
            manifest["clips"][clip] = hashlib.sha256(data).hexdigest()
    manifest.update(reader=args.okuyan, reviewer=args.denetleyen, clips=dict(sorted(manifest["clips"].items())))
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")
    total = sum(len(rows) for rows in plan.values())
    print(f"{len(jobs)} kayıt eklendi; uygulamada {len(manifest['clips'])} / {total}")
    if not args.denetleyen:
        print("Onaysız: deneme sürümünde duyulur, yayın sürümünde duyulmaz.")


if __name__ == "__main__":
    main()
