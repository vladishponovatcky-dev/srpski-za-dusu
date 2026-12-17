# -*- coding: utf-8 -*-
"""Собирает контент в app/src/main/assets/content/*.json и проверяет его.
Запуск: python3 tools/content/build.py"""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(__file__))
from base import UNITS
from tracks import TRACKS
from reference import ARTICLES
from scenarios import SCENARIOS
from pronunciation import SETS
from library import SECTIONS

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "assets", "content")
VOW = set("aeiouAEIOU")
warn, err = [], []

def syllables(w):
    w = w.replace("'", "")
    n = sum(1 for c in w if c in VOW)
    # слоговое r: r между согласными или в начале перед согласным
    n += len(re.findall(r"(?:^|[^aeiouAEIOU])[rR](?=[^aeiouAEIOU'\W]|$)", w)) if re.search(r"[rR]", w) else 0
    return n

def check_marked(sr, where):
    for w in re.findall(r"[\w']+", sr):
        if "'" in w:
            i = w.index("'")
            if i == 0 or w[i-1] not in "aeiouAEIOUrR": err.append(f"{where}: метка не после гласной: {w}")
            if w.count("'") > 1: err.append(f"{where}: две метки: {w}")
            if syllables(w) <= 1 and not re.search(r"r'", w): warn.append(f"{where}: метка в односложном: {w}")
        else:
            if syllables(w) >= 2 and w.lower() not in NO_MARK_OK:
                warn.append(f"{where}: нет ударения: {w}")

# служебные слова, где ударения нет или оно переходит на соседнее слово
NO_MARK_OK = {"nije","nisu","nismo","niste","nisi","sa","li","je","su","smo","ste","se","mi","ti","me","te","vas","nas","im","joj","mu","ga","ću","ćeš","će","ćemo","ćete","bih","da","ne","na","u","od","do","iz","za","po","pa","a","i","o","s","k","ka","bre","kafa","ovo"}

course_units = []
total = 0
for u in UNITS + TRACKS:
    lessons = []
    for li, l in enumerate(u["lessons"], 1):
        lid = f"{u['id']}l{li}"
        phrases = []
        for pi, p in enumerate(l["phrases"], 1):
            q = dict(p); q["id"] = f"{lid}p{pi:02d}"
            check_marked(q["sr"], q["id"]); phrases.append(q)
        total += len(phrases)
        for d in l.get("drills", []):
            if d["answer"] not in d["options"]: err.append(f"{lid}: ответ не в вариантах: {d['q']}")
            if "___" not in d["q"]: err.append(f"{lid}: нет ___ в {d['q']}")
        for d in l.get("drills", []):
            check_marked(d["q"].replace("___", ""), lid + " drill")
            for o in d["options"]: check_marked(o, lid + " option")
        r = l.get("reading")
        if r:
            check_marked(r["sr"], lid + " reading")
            for qq in r["questions"]:
                if not 0 <= qq["answer"] < len(qq["options"]): err.append(f"{lid}: плохой ответ чтения")
        for ex in re.findall(r"\[\[(.+?)\]\]", l.get("grammar", "")): check_marked(ex, lid + " grammar")
        lessons.append(dict(id=lid, title=l["title"], grammarTitle=l.get("grammarTitle", ""), grammar=l.get("grammar", ""),
                            refId=l.get("refId", ""), phrases=phrases, drills=l.get("drills", []), reading=r))
    course_units.append(dict(id=u["id"], title=u["title"], subtitle=u["subtitle"], kind=u["kind"], icon=u["icon"], lessons=lessons))

ids = {a["id"] for a in ARTICLES}
for u in course_units:
    for l in u["lessons"]:
        if l["refId"] and l["refId"] not in ids: err.append(f"{l['id']}: нет статьи {l['refId']}")
for s in SCENARIOS:
    check_marked(s["opening"], "scenario " + s["id"])
    s["hints"] = [dict(h, id=f"{s['id']}h{i}") for i, h in enumerate(s["hints"])]

os.makedirs(OUT, exist_ok=True)
def dump(name, obj):
    with open(os.path.join(OUT, name), "w", encoding="utf-8") as f: json.dump(obj, f, ensure_ascii=False, indent=1)
dump("course.json", dict(units=course_units))
dump("reference.json", dict(articles=ARTICLES))
dump("scenarios.json", dict(scenarios=SCENARIOS))
for st in SETS:
    st["items"] = [dict(it, id=f"pron-{st['id']}-{i}") for i, it in enumerate(st["items"])]
    for it in st["items"]: check_marked(it["sr"], it["id"])
dump("pronunciation.json", dict(sets=SETS))
for sec in SECTIONS:
    for it in sec["items"]:
        if not it["url"].startswith("https://"): err.append("плохая ссылка: " + it["title"])
dump("library.json", dict(sections=SECTIONS))
print(f"Фраз: {total}, тем: {len(course_units)}, уроков: {sum(len(u['lessons']) for u in course_units)}, статей: {len(ARTICLES)}, ситуаций: {len(SCENARIOS)}")
print("ОШИБКИ:", *err, sep="\n  ") if err else print("Ошибок нет")
print(f"Предупреждений: {len(warn)}"); print(*warn[:80], sep="\n  ")
sys.exit(1 if err else 0)
