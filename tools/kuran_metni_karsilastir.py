#!/usr/bin/env python3
"""Uygulamadaki Tanzil metnini Kral Fahd Kompleksi'nin (KFGQPC) Hafs metniyle karşılaştırır.

Kullanım: python3 tools/kuran_metni_karsilastir.py kfgqpc.json

kfgqpc.json (yalnızca karşılaştırma içindir, uygulamaya eklenmez):
https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/ara-quranuthmanihaf.json
"""
import json
import re
import sys
import unicodedata
from pathlib import Path

TANZIL = Path(__file__).parent.parent / "content/src/main/assets/quran/tanzil-uthmani-1.1.txt"

PAUSE = re.compile("[\u06d6-\u06db]")
# Boşluk, uzatma çizgisi, yön işareti, hizb ve secde simgesi, durak işaretleri.
NOT_READING = re.compile("[ \u0640\u200f\u06de\u06e9\u06d6-\u06db]")

# İki kaynağın aynı işaret için kullandığı farklı kodlar.
KFGQPC_CODES = {
    0x0652: 0x06DF,  # okunmayan harf işareti
    0x06E1: 0x0652,  # cezm
    0x08F0: 0x064B, 0x08F1: 0x064C, 0x08F2: 0x064D,  # açık tenvinler
    0x06E4: None,  # secde ayetlerindeki üst çizgi
    0x065C: 0x06EA,  # imale (11:41)
    0x06EC: 0x06EB,  # işmam (12:11); 41:44'teki teshil aşağıda ele alınır
}


def read_tanzil():
    verses = {}
    for line in TANZIL.read_text(encoding="utf-8").splitlines():
        if match := re.fullmatch(r"(\d+)\|(\d+)\|(.+)", line):
            verses[int(match[1]), int(match[2])] = match[3]
    # Tanzil besmeleyi surelerin ilk ayetinin başına da yazar; ayrı ayet değildir.
    for (surah, ayah), text in verses.items():
        if ayah == 1 and surah not in (1, 9):
            verses[surah, ayah] = text.split(" ", 4)[4]
    return verses


def read_kfgqpc(path):
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    return {(v["chapter"], v["verse"]): v["text"] for v in data["quran"]}


def normalize(text, kfgqpc=False):
    text = unicodedata.normalize("NFD", text)
    if kfgqpc:
        text = text.translate(KFGQPC_CODES)
        # Uzun "â" okunan hemze: KFGQPC elif+med+hemze, Tanzil hemze+üstün+elif yazar.
        text = re.sub("\u0627([\u0653\u0654]{2})", lambda m: "\u0654\u064e\u0627", text)
    else:
        text = text.replace("\u06ec", "\u06eb")
        # İklab: Tanzil tenvin+küçük mim, KFGQPC tek hareke+küçük mim yazar.
        for tanwin, vowel in ("\u064b\u064e", "\u064c\u064f", "\u064d\u0650"):
            text = re.sub(f"{tanwin}(?=[\u064b-\u0655]*[\u06e2\u06ed])", vowel, text)
    text = NOT_READING.sub("", text)
    text = text.replace("\u064a", "\u0649")  # noktalı/noktasız ye
    text = text.replace("\u0655", "\u0654")  # hemzenin üstte/altta kodlanması
    text = text.replace("\u06e3", "\u06dc")  # küçük sin (52:37)
    # Aynı harfin üzerindeki işaretleri sabit sıraya koy.
    return re.sub("[\u064b-\u065f\u0670\u06d6-\u06dc\u06df-\u06e4\u06e7\u06e8\u06ea-\u06ed]+",
                  lambda m: "".join(sorted(m[0])), text)


def main():
    tanzil, kfgqpc = read_tanzil(), read_kfgqpc(sys.argv[1])
    print(f"Ayet sayısı: Tanzil {len(tanzil)}, KFGQPC {len(kfgqpc)}")
    if tanzil.keys() != kfgqpc.keys():
        sys.exit("Ayet numaraları eşleşmiyor.")

    different = [k for k in tanzil if normalize(tanzil[k]) != normalize(kfgqpc[k], True)]
    print(f"Yazımı farklı ayet: {len(different)}")
    for key in different:
        print(f"  {key[0]}:{key[1]}\n    Tanzil: {tanzil[key]}\n    KFGQPC: {kfgqpc[key]}")

    pauses = [k for k in tanzil if PAUSE.findall(tanzil[k]) != PAUSE.findall(kfgqpc[k])]
    print(f"Durak işareti farklı ayet: {len(pauses)}")


if __name__ == "__main__":
    main()
