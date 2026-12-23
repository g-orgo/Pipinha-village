#!/usr/bin/env python3
"""Adds a small reward to most FTB quests: a snack (one food + one drink, both with little
saturation) or a cosmetic (Simple Hats hat bag), drawn from three reward tables.

Idempotent: rewrites the three tables, skips quests that already have one of their random
rewards and keeps the rest of every chapter file untouched (text insertion, no re-dump).
Run from the instance root after any chapter generator (pet_guide, airship_guide).
  python3 tools/pack_tools/quest_snacks.py          # apply
  python3 tools/pack_tools/quest_snacks.py --check  # only report counts
"""
import glob
import hashlib
import os
import re
import sys

sys.path.insert(0, "tools/questport")
from snbt import loads  # noqa: E402

QUESTS = "config/ftbquests/quests"
LANG_SNBT = QUESTS + "/lang/en_us.snbt"
LOCALIZER = "kubejs/assets/ftbquestlocalizer/lang/%s.json"

# Low nutrition foods and drinks with low LSO hydration/saturation; canonical ids of
# normalizeDuplicateItems.js. Weights are equal so Spice of Life sees variety.
TABLES = {
    "quest_snack_food": {
        "id": "2C5A7E19D3B4F601",
        "items": [
            "minecraft:cookie", "farmersdelight:sweet_berry_cookie", "farmersdelight:honey_cookie",
            "farmersrespite:green_tea_cookie", "vintagedelight:oatmeal_cookie",
            "snowyspirit:gingerbread_cookie", "culturaldelights:popcorn", "hauntedharvest:candy_corn",
            "hearthandharvest:cotton_candy", "bakery:toast", "minecraft:sweet_berries",
            "minecraft:melon_slice",
        ],
        "title": {"en_us": "Quest Snack", "pt_br": "Lanchinho da missão"},
    },
    "quest_snack_drink": {
        "id": "3B6D8F2A4E5C7012",
        "items": [
            "farmersrespite:green_tea", "farmersrespite:black_tea", "farmersrespite:rose_hip_tea",
            "farmersrespite:dandelion_tea", "herbalbrews:hibiscus_tea", "farmersdelight:apple_cider",
            "farmersdelight:hot_cocoa", "farmersdelight:milk_bottle", "beachparty:coconut_cocktail",
            "beachparty:sweetberries_cocktail",
        ],
        "title": {"en_us": "Quest Drink", "pt_br": "Bebida da missão"},
    },
    "quest_cosmetic": {
        "id": "4C7E9A3B5F6D8123",
        "items": [("simplehats:hatbag_common", 16), ("simplehats:hatbag_uncommon", 4)],
        "title": {"en_us": "Quest Cosmetic", "pt_br": "Cosmético da missão"},
    },
}
SKIP_ONE_IN = 6        # one in six eligible quests gets nothing new
COSMETIC_ONE_IN = 4    # one in four rewarded quests gets the cosmetic instead of the snack


def h(*parts):
    return int(hashlib.sha1("|".join(parts).encode()).hexdigest(), 16)


def new_id(seed, used):
    n = 0
    while True:
        v = h(seed, str(n)) & 0x7FFFFFFFFFFFFFFF   # first hex digit 0-7 (FTB reads a signed long)
        s = "%016X" % v
        if s not in used:
            used.add(s)
            return s
        n += 1


def table_long(tid):
    return "%dL" % int(tid, 16)


def write_tables(used):
    orders = [int(m) for f in glob.glob(QUESTS + "/reward_tables/*.snbt")
              for m in re.findall(r"^\torder_index: (\d+)", open(f).read(), re.M)
              if not os.path.basename(f)[:-5] in TABLES]
    order = max(orders) + 1
    for name, t in TABLES.items():
        lines = []
        for entry in t["items"]:
            item, weight = entry if isinstance(entry, tuple) else (entry, None)
            rid = "%016X" % (h(name, item) & 0x7FFFFFFFFFFFFFFF)
            used.add(rid)
            w = ", weight: %d.0f" % weight if weight else ""
            lines.append('\t\t{ id: "%s", item: { count: 1, id: "%s" }%s }' % (rid, item, w))
        text = "{\n\tid: \"%s\"\n\tloot_size: 1\n\torder_index: %d\n\trewards: [\n%s\n\t]\n}\n" % (
            t["id"], order, "\n".join(lines))
        order += 1
        with open("%s/reward_tables/%s.snbt" % (QUESTS, name), "w", encoding="utf-8") as f:
            f.write(text)


def match_bracket(s, i):
    """Index just after the bracket that closes s[i] ('[' or '{'), skipping strings."""
    depth, q = 0, None
    while i < len(s):
        c = s[i]
        if q:
            if c == "\\":
                i += 1
            elif c == q:
                q = None
        elif c in "\"'":
            q = c
        elif c in "[{":
            depth += 1
        elif c in "]}":
            depth -= 1
            if depth == 0:
                return i + 1
        i += 1
    raise ValueError("unbalanced")


def eligible(q):
    tasks = q.get("tasks", [])
    if not tasks or {t.get("type") for t in tasks} <= {"checkmark"}:
        return False
    if str(q.get("invisible")) == "true" or str(q.get("can_repeat")) == "true":
        return False
    return not any(r.get("type") in ("choice", "random") for r in q.get("rewards", []))


def rewards_for(qid, used):
    if h(qid, "skip") % SKIP_ONE_IN == 0:
        return []
    if h(qid, "kind") % COSMETIC_ONE_IN == 0:
        names = ["quest_cosmetic"]
    else:
        names = ["quest_snack_food", "quest_snack_drink"]
    return ['\t\t\t\t{ id: "%s", table_id: %s, type: "random" }'
            % (new_id(qid + name, used), table_long(TABLES[name]["id"])) for name in names]


def patch_quest(block, entries):
    """block is the quest text from '{' to '}' (quest keys at three tabs)."""
    m = re.search(r"^\t\t\trewards: \[", block, re.M)
    if m:
        start = m.end() - 1
        end = match_bracket(block, start)
        inner = block[start + 1:end - 1]
        if inner.startswith("{"):   # single-entry form: rewards: [{ ... }]
            body = "\n".join(("\t" + ln) if ln else ln for ln in ("\t\t\t" + inner).split("\n"))
            inner = "\n" + body + "\n\t\t\t"
        inner = inner.rstrip("\t").rstrip("\n") + "\n" + "\n".join(entries) + "\n\t\t\t"
        return block[:start + 1] + inner + block[end - 1:]
    keys = [(k.start(), k.group(1)) for k in re.finditer(r"^\t\t\t([a-z_]+):", block, re.M)]
    pos = next((p for p, k in keys if k > "rewards"), block.rindex("\n"))
    if pos == block.rindex("\n"):
        pos += 1
    return block[:pos] + "\t\t\trewards: [\n%s\n\t\t\t]\n" % "\n".join(entries) + block[pos:]


def patch_chapter(path, used, stats, check):
    text = open(path, encoding="utf-8").read()
    data = loads(text)
    ours = {table_long(t["id"]) for t in TABLES.values()}
    edits = []
    for q in data.get("quests", []):
        stats["quests"] += 1
        if any(str(r.get("table_id")) in ours for r in q.get("rewards", [])):
            stats["already"] += 1
            continue
        if not eligible(q):
            stats["ineligible"] += 1
            continue
        entries = rewards_for(q["id"], used)
        if not entries:
            stats["skipped"] += 1
            continue
        stats["cosmetic" if len(entries) == 1 else "snack"] += 1
        m = re.search(r'^\t\t\tid: "%s"$' % q["id"], text, re.M)
        start = text.rindex("\n\t\t{\n", 0, m.start()) + 3
        end = match_bracket(text, start)
        edits.append((start, end, entries))
    for start, end, entries in sorted(edits, reverse=True):
        text = text[:start] + patch_quest(text[start:end], entries) + text[end:]
    if edits and not check:
        loads(text)   # must still parse
        with open(path, "w", encoding="utf-8") as f:
            f.write(text)


def write_lang():
    path = LANG_SNBT
    text = open(path, encoding="utf-8").read()
    add = []
    for name, t in TABLES.items():
        key = "reward_table.%s.title" % t["id"]
        if key not in text:
            add.append('\t%s: "{ftbquests.reward_table.%s.title}"' % (key, name))
    if add:
        text = text.rstrip().rstrip("}").rstrip("\n") + "\n" + "\n".join(add) + "\n}\n"
        open(path, "w", encoding="utf-8").write(text)
    for loc in ("en_us", "pt_br"):
        p = LOCALIZER % loc
        text = open(p, encoding="utf-8").read()
        add = []
        for name, t in TABLES.items():
            key = "ftbquests.reward_table.%s.title" % name
            if '"%s"' % key not in text:
                add.append('  "%s": "%s"' % (key, t["title"][loc]))
        if add:
            body = text.rstrip().rstrip("}").rstrip()
            text = body + ",\n" + ",\n".join(add) + "\n}\n"
            open(p, "w", encoding="utf-8").write(text)


def main():
    check = "--check" in sys.argv
    used = set()
    for f in glob.glob(QUESTS + "/**/*.snbt", recursive=True):
        used.update(re.findall(r'\bid: "([0-9A-F]{16})"', open(f, encoding="utf-8").read()))
    if not check:
        write_tables(used)
        write_lang()
    stats = dict.fromkeys(["quests", "already", "ineligible", "skipped", "snack", "cosmetic"], 0)
    for path in sorted(glob.glob(QUESTS + "/chapters/*.snbt")):
        patch_chapter(path, used, stats, check)
    print(stats)


if __name__ == "__main__":
    main()
