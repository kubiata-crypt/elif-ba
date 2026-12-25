"""Yayın sürümü çıkmadan önce onayları denetler; eksik varsa hata koduyla biter.

En az bir dilin bütün metinleri onaylı olmalıdır. Onayı eksik diller yayını durdurmaz:
o dillerde onaysız metinler gizlidir.

    python3 tools/yayin_denetimi.py
"""

import re
import sys
from pathlib import Path

DOCS = Path(__file__).resolve().parent.parent / "docs"


def main():
    ready = []
    # Belgelerin güncel olduğunu LearningContentTest denetler.
    for file in [DOCS / "mufredat-inceleme.md", *sorted((DOCS / "inceleme").glob("*.md"))]:
        approved, count = map(int, re.search(r"\*\*Onay durumu:\*\* (\d+) / (\d+)", file.read_text(encoding="utf-8")).groups())
        language = "tr" if file.parent == DOCS else file.stem
        print(f"{language}: {approved} / {count}")
        if approved == count:
            ready.append(language)
    if not ready:
        sys.exit("Hiçbir dilin metinleri tam onaylı değil. Yayın sürümü boş görünürdü; deneme sürümünü seçin.")
    print("Tam onaylı: " + ", ".join(ready))


if __name__ == "__main__":
    main()
