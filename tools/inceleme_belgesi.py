#!/usr/bin/env python3
"""Uzmanın inceleyeceği belgeleri ders içeriğinden üretir.

Türkçe: docs/mufredat-inceleme.md, öbür diller: docs/inceleme/<dil>.md (Türkçesiyle yan yana).

Kullanım: python3 tools/inceleme_belgesi.py
"""
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from kuran_metni_karsilastir import read_tanzil  # noqa: E402

ASSETS = ROOT / "content/src/main/assets/curriculum"
OUTPUT = ROOT / "docs/mufredat-inceleme.md"
HEAVY = {"always": "kalın", "never": "ince", "depends": "yerine göre değişir"}

curriculum = json.loads((ASSETS / "curriculum.json").read_text(encoding="utf-8"))
turkish = json.loads((ASSETS / "text-tr.json").read_text(encoding="utf-8"))
all_approvals = json.loads((ASSETS / "approvals.json").read_text(encoding="utf-8"))
# main() her dil için yeniden doldurur.
text = turkish
approvals = {}
verses = read_tanzil()
letters = {letter["id"]: letter for letter in curriculum["letters"]}


def quran_words(ref):
    surah, ayah, span = ref.split(":")
    first, _, last = span.partition("-")
    words = [w for w in verses[int(surah), int(ayah)].split(" ") if re.search("[\u0621-\u064a\u0671]", w)]
    return " ".join(words[int(first) - 1:int(last or first)])


def item(item_id, fields, details):
    """LearningContent.hash ile aynı özeti hesaplar."""
    entry = text["items"][item_id]
    lines = [("title", entry["title"])] + [("body", b) for b in entry["body"]]
    lines += [("source", s) for s in entry["sources"]] + fields
    digest = hashlib.sha256("\n".join(f"{k}={v}" for k, v in lines).encode()).hexdigest()[:16]
    approval = approvals.get((item_id, digest))
    out = [f"### {entry['title']}", ""]
    for paragraph in entry["body"]:
        out += [paragraph, ""]
    if text is not turkish:
        original = turkish["items"][item_id]
        out += [f"> **TR:** **{original['title']}.** " + " ".join(original["body"]), ""]
    out += [f"- {d}" for d in details if d]
    if entry["sources"]:
        out.append("- **Karşılaştırılacak kaynak:** " + "; ".join(text["sources"][s] for s in entry["sources"]))
    state = f"✅ {approval['reviewer']}, {approval['date']}" if approval else "☐ Doğru  ☐ Düzeltilmeli: ……………………"
    out += [f"- **Onay:** {state}", f"- `{item_id}` · `{digest}`", ""]
    return out


def examples(refs):
    return " · ".join(f"{quran_words(r)} ({r})" for r in refs)


def lesson(entry):
    keys = ("letters", "marks", "examples", "passages")
    return item(
        f"lesson.{entry['id']}",
        [(k, " ".join(entry.get(k, []))) for k in keys],
        [
            "letters" in entry and "**Harfler:** " + " ".join(letters[i]["char"] for i in entry["letters"]),
            "examples" in entry and "**Örnekler:** " + examples(entry["examples"]),
            "passages" in entry and "**Okunacak sure:** " + ", ".join(entry["passages"]),
        ],
    )


def letter(entry):
    keys = ("char", "connects", "heavy", "makhraj", "start", "middle", "end")
    value = lambda k: str(entry.get(k, "")).lower() if k == "connects" else entry.get(k, "")  # noqa: E731
    places = [f"{name}: {quran_words(entry[k])} ({entry[k]})"
              for k, name in (("start", "başta"), ("middle", "ortada"), ("end", "sonda")) if k in entry]
    return item(
        f"letter.{entry['id']}",
        [(k, value(k)) for k in keys],
        [
            f"**Harf:** {entry['char']} · {HEAVY[entry['heavy']]}",
            "**Mahreç:** " + text["items"]["makhraj." + entry["makhraj"]]["title"],
            places and "**Örnekler:** " + " · ".join(places),
        ],
    )


TURKISH_HEAD = [
    "## İnceleyecek hocaya",
    "",
    "Metinleri yapay zekâ taslak olarak yazdı. Kaynak satırları metnin **alındığı** yeri değil,",
    "**karşılaştırılacağı** bölümü gösterir; bu karşılaştırma henüz yapılmadı.",
    "",
    "Her maddede şunlara bakın: Bilgi doğru mu? Örnek kelime kurala uyuyor mu? Yeni başlayan biri yanlış anlar mı?",
    "",
    "Kur'an kelimeleri elle yazılmadı, doğrulanmış metinden `sure:ayet:kelime` adresiyle alındı.",
    "Sure başındaki besmelenin kelimeleri sayılmaz.",
    "",
    "Özellikle karar vermeniz gerekenler:",
    "",
    "1. **Uzatma ölçüsü:** Metinler “hareke” ile anlatıyor (bitişik med 4-5 hareke). “Elif miktarı” mı kullanılsın?",
    "2. **Hareke okunuşu:** Üstün “e/a”, esre “i/ı”, ötre “ü/u” diye anlatıldı. Türkçe öğrenenler için uygun mu?",
    "3. **Dad harfi:** Tarif yeterli mi?",
    "4. **Durak işaretleri:** Medine mushafının mı, Türkiye mushaflarının mı işaretleri öğretilsin?",
    "5. **Cezm şekli:** Uygulamada cezm küçük daire olarak çizilir ve okunmayan elifin işaretiyle neredeyse aynı "
    "görünür. Böyle kalsın mı, yoksa Medine mushafındaki gibi küçük hı başı mı kullanılsın?",
    "",
]

TRANSLATION_HEAD = [
    "## İnceleyecek hocaya / To the reviewer",
    "",
    "Metinleri yapay zekâ taslak olarak yazdı; her maddenin altında Türkçesi vardır. Ses tarifleri bu dilin kendi",
    "seslerine göre yazıldı, bu yüzden Türkçesinden farklı olabilir. Bilgi ve terimler doğru mu, dil doğal mı?",
    "",
    "These texts are AI-written drafts, shown with the Turkish original (**TR**). Sound descriptions are adapted to",
    "speakers of this language. Please check that the facts and terms are correct and the language is natural.",
    "Mark each item **Doğru** (correct) or **Düzeltilmeli** (needs correction).",
    "",
]


def document(language):
    global text, approvals
    text = turkish if language == "tr" else json.loads((ASSETS / f"text-{language}.json").read_text(encoding="utf-8"))
    approvals = {(a["item"], a["hash"]): a for a in all_approvals if a["language"] == language}
    output = OUTPUT if language == "tr" else ROOT / f"docs/inceleme/{language}.md"
    count = len(text["items"])
    body = []
    for number, level in enumerate(curriculum["levels"], 1):
        body += [f"## Seviye {number}: {text['levels'][level['id']]}", ""]
        for entry in level["lessons"]:
            body += lesson(entry)
    body += ["## Harflerin sesleri", ""]
    for entry in curriculum["letters"]:
        body += letter(entry)
    body += ["## Mahreçler", ""]
    for makhraj in curriculum["makharij"]:
        body += item(f"makhraj.{makhraj}", [], [])
    approved = sum(line.startswith("- **Onay:** ✅") for line in body)
    title = "Müfredat inceleme belgesi" + ("" if language == "tr" else f" ({language})")
    head = [
        f"# {title}",
        "",
        "> Bu belge otomatik üretilir, elle düzenlemeyin: `python3 tools/inceleme_belgesi.py`",
        "",
        f"**Onay durumu:** {approved} / {count}. Onaysız metinler taslaktır ve yayın sürümünde görünmez.",
        "",
    ] + (TURKISH_HEAD if language == "tr" else TRANSLATION_HEAD)
    output.parent.mkdir(exist_ok=True)
    output.write_text("\n".join(head + body), encoding="utf-8", newline="\n")
    print(f"{output.relative_to(ROOT)}: {approved}/{count} onaylı")


def main():
    for file in sorted(ASSETS.glob("text-*.json")):
        document(file.stem.removeprefix("text-"))


if __name__ == "__main__":
    main()
