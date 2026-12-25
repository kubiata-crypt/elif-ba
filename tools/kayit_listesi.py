#!/usr/bin/env python3
"""Hocanın okuyacağı docs/kayit-listesi.md belgesini ders içeriğinden üretir.

Kullanım: python3 tools/kayit_listesi.py
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from kuran_metni_karsilastir import read_tanzil  # noqa: E402

CURRICULUM = ROOT / "content/src/main/assets/curriculum/curriculum.json"
OUTPUT = ROOT / "docs/kayit-listesi.md"
VOWELS = (("fatha", "\u064e"), ("kasra", "\u0650"), ("damma", "\u064f"))
SUKUN = "\u0652"

curriculum = json.loads(CURRICULUM.read_text(encoding="utf-8"))
verses = read_tanzil()


def words(ref):
    surah, ayah, span = ref.split(":")
    first, _, last = span.partition("-")
    found = [w for w in verses[int(surah), int(ayah)].split(" ") if re.search("[\u0621-\u064a\u0671]", w)]
    return " ".join(found[int(first) - 1:int(last or first)])


def chunks(items, size):
    return [items[i:i + size] for i in range(0, len(items), size)]


def with_mark(char, mark):
    """Hemze, harekesine göre elifin üstünde veya altında yazılır."""
    if char == "ء":
        return ("إ" if mark == "\u0650" else "أ") + mark
    return char + mark


def sessions():
    """Her ses dosyası için (bölüm, başlık, [(kimlik, okunacak yazı)]) listesi."""
    letters = curriculum["letters"]
    voiced = [x for x in letters if x["id"] != "alif"]  # Uzatma elifinin kendi sesi yoktur.
    result = []

    def add(part, title, items):
        result.append((part, title, items))

    for group in chunks(letters, 10):
        add(1, "Harflerin adları", [(f"letter.{x['id']}.name", x["char"]) for x in group])
    for group in chunks(voiced, 10):
        add(1, "Cezmli okunuşlar", [(f"letter.{x['id']}.sukun", ("بَ" if x["char"] == "ء" else "أَ") + with_mark(x["char"], SUKUN))
             for x in group])
    for group in chunks(voiced, 4):
        add(1, "Harekeli okunuşlar",
            [(f"letter.{x['id']}.{key}", with_mark(x["char"], mark)) for x in group for key, mark in VOWELS])

    lessons = [lesson for level in curriculum["levels"] for lesson in level["lessons"]]
    refs = [x[k] for x in letters for k in ("start", "middle", "end") if k in x]
    refs += [ref for lesson in lessons for ref in lesson.get("examples", [])]
    unique = list(dict.fromkeys(refs))
    for group in chunks(unique, 10):
        add(2, "Kelimeler", [("word." + ref.replace(":", "."), words(ref)) for ref in group])

    for surah in dict.fromkeys(s for lesson in lessons for s in lesson.get("passages", [])):
        ayahs = sorted(a for s, a in verses if s == int(surah))
        add(3, f"{surah}. sure", [(f"ayah.{surah}.{a}", verses[int(surah), a]) for a in ayahs])
    return result


PARTS = {
    1: ("Birinci bölüm: Harfler", "Önce bu bölüm kaydedilsin; “Sesli eğitim” ekranı bununla çalışmaya başlar. "
        "Harflerin **Arapça adlarını** söyleyin, çünkü kayıtlar bütün dillerde kullanılacak."),
    2: ("İkinci bölüm: Kelimeler", "Kelimeleri **yazıldığı gibi**, son harekesini de söyleyerek okuyun. "
        "Birden fazla kelime aynı satırdaysa durmadan, birleştirerek okuyun."),
    3: ("Üçüncü bölüm: Kısa sureler", "Her ayet bir satırdır; ayet sonunda vakıf yapın. Euzü ve besmele okumayın "
        "(Fatiha'nın ilk ayeti hariç)."),
}


def main():
    items = sessions()
    total = sum(len(rows) for _, _, rows in items)
    out = [
        "# Ses kayıt listesi",
        "",
        "> Bu belge otomatik üretilir, elle düzenlemeyin: `python3 tools/kayit_listesi.py`",
        "",
        f"Toplam **{len(items)} ses dosyası**, {total} kısa okuyuş.",
        "",
        "## Nasıl kaydedilir",
        "",
        "1. Halılı, perdeli, sessiz bir oda seçin. Pencereyi, vantilatörü ve bildirimleri kapatın.",
        "2. Telefonun ses kaydedicisini açın. Telefonu ağzınızdan bir karış uzakta, hep aynı yerde tutun.",
        "3. Listedeki **her tablo ayrı bir ses dosyasıdır**. Tablodaki satırları sırayla okuyun.",
        "4. Her satırdan sonra **içinizden üçe kadar sayın** (3 saniye). Dosyalar bu sessizliklerden kesilir.",
        "5. Satır numarasını veya başka bir şeyi söylemeyin.",
        "6. Yanılırsanız o dosyayı baştan kaydedin.",
        "7. Dosyaya tablonun numarasını verin: `01`, `02`, `03` … Uzantısı önemli değildir (m4a, mp3, wav).",
        "",
        "Hafs rivayetiyle, tabii ve sakin bir hızda okuyun. Yavaş dinlemeyi uygulama kendisi yapar.",
        "",
        "Kayda başlamadan önce [izin metni](kayit-izni.md) imzalanmalıdır.",
        "",
    ]
    part = 0
    for number, (current, title, rows) in enumerate(items, 1):
        if current != part:
            part = current
            out += [f"## {PARTS[part][0]}", "", PARTS[part][1], ""]
        out += [f"### Dosya {number:02d}: {title}", "", "| Sıra | Okunacak | Kimlik |", "|---|---|---|"]
        out += [f"| {i} | {show} | `{clip}` |" for i, (clip, show) in enumerate(rows, 1)]
        out.append("")
    OUTPUT.write_text("\n".join(out), encoding="utf-8", newline="\n")
    print(f"{OUTPUT.relative_to(ROOT)}: {len(items)} dosya, {total} okuyuş")


if __name__ == "__main__":
    main()
