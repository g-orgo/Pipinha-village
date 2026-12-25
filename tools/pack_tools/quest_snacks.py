#!/usr/bin/env python3
"""Adds a small reward to some of the FTB quests: a cosmetic (clothes, hats and accessories) or, rarely,
a snack (one food or one drink, both with little saturation), drawn from three reward tables.

Idempotent: rewrites the tables that changed, skips quests that already have one of their random
rewards, takes the reward back from quests that are no longer picked and keeps the rest of every chapter file untouched (text insertion, no re-dump).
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

COLORS = ["white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow",
          "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink"]

# Cosmetic draw: (share of the table in %, entries). Each entry is one outfit piece and splits its
# share evenly among its variants, so 16 dyed sweaters do not bury the other clothes.
# Looks only: no combat armor and nothing with powers (Relics, Botania rings, LSO thermal sets).
COSMETICS = [
    # clothes
    (55, [
        ["etcetera:%s_sweater" % c for c in COLORS], ["etcetera:trader_robe"],
        ["candlelight:shirt"], ["candlelight:formal_shirt"], ["candlelight:trousers_and_vest"],
        ["candlelight:dress"], ["candlelight:chefs_jacket"], ["candlelight:chefs_pants"],
        ["candlelight:chefs_boots"], ["brewery:brewfest_dress"], ["brewery:brewfest_blouse"],
        ["brewery:brewfest_regalia"], ["brewery:brewfest_trousers"], ["brewery:brewfest_shoes"],
        ["brewery:brewfest_boots"], ["vinery:winemaker_apron"], ["vinery:winemaker_leggings"],
        ["vinery:winemaker_boots"], ["beachparty:trunks"], ["beachparty:bikini"],
        ["wildernature:fur_cloak"], ["windswept:snow_boots"],
    ]),
    # hats
    (25, [
        ["simplehats:hatbag_common"], ["simplehats:hatbag_common"], ["simplehats:hatbag_uncommon"],
        ["etcetera:%s_hat" % c for c in COLORS], ["railways:%s_conductor_cap" % c for c in COLORS],
        ["candlelight:cooking_hat"], ["candlelight:flower_crown"],
        ["brewery:brewfest_hat", "brewery:brewfest_hat_red"],
        ["vinery:straw_hat", "youkaishomecoming:straw_hat", "hearthandharvest:farmers_hat"],
        ["beachparty:beach_hat"], ["herbalbrews:top_hat"], ["herbalbrews:witch_hat"],
        ["wildernature:stylin_purple_hat"], ["windswept:lavender_crown"],
        ["windswept:antler_helmet"], ["crittersandcompanions:acorn_hat"],
    ]),
    # accessories
    (20, [
        ["candlelight:necktie"], ["crabbersdelight:pearl_necklace"], ["beachparty:sunglasses"],
        ["beachparty:swim_wings"],
        ["beachparty:rubber_ring_%s" % v for v in ("axolotl", "blue", "pelican", "pink", "stripped")],
    ] + [["botania:cosmetic_%s" % v] for v in (
        "puffy_scarf", "black_bowtie", "black_tie", "red_glasses", "orange_shades",
        "groucho_glasses", "engineer_goggles", "eyepatch", "cat_ears", "red_ribbons",
        "polka_dotted_bows", "pink_flower_bud", "blue_butterfly", "four_leaf_clover", "witch_pin",
        "devil_horns", "devil_tail", "unicorn_horn")]),
]


def cosmetic_items():
    """[(id, weight)] of the cosmetic table; the weights add up to 100."""
    out = {}
    for share, entries in COSMETICS:
        for variants in entries:
            for item in variants:
                out[item] = out.get(item, 0) + share / len(entries) / len(variants)
    return [(item, round(w, 3)) for item, w in out.items()]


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
        "items": cosmetic_items(),
        "title": {"en_us": "Quest Cosmetic", "pt_br": "Cosmético da missão"},
    },
}
SKIP_SLOTS = {0, 1, 2, 6, 7}   # out of 12: these eligible quests get nothing new
COSMETIC_ONE_IN = 4    # one in four picked quests gets the cosmetic; the others may get a snack
SNACK_ONE_IN = 10      # one in ten of those others gets a single food or drink, the rest get nothing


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
            w = ", weight: %sf" % float(weight) if weight else ""
            lines.append('\t\t{ id: "%s", item: { count: 1, id: "%s" }%s }' % (rid, item, w))
        text = "{\n\tid: \"%s\"\n\tloot_size: 1\n\torder_index: %d\n\trewards: [\n%s\n\t]\n}\n" % (
            t["id"], order, "\n".join(lines))
        order += 1
        path = "%s/reward_tables/%s.snbt" % (QUESTS, name)
        if os.path.exists(path) and loads(open(path, encoding="utf-8").read()) == loads(text):
            continue
        with open(path, "w", encoding="utf-8") as f:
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
    if h(qid, "skip") % 12 in SKIP_SLOTS:
        return []
    if h(qid, "kind") % COSMETIC_ONE_IN == 0:
        names = ["quest_cosmetic"]
    elif h(qid, "snack") % SNACK_ONE_IN == 0:
        names = [("quest_snack_food", "quest_snack_drink")[h(qid, "snack kind") % 2]]
    else:
        return []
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


def quest_span(text, qid):
    m = re.search(r'^\t\t\tid: "%s"$' % qid, text, re.M)
    start = text.rindex("\n\t\t{\n", 0, m.start()) + 3
    return start, match_bracket(text, start)


def strip_quest(block, ours):
    """Removes our random rewards from a quest and keeps its other rewards as they are."""
    m = re.search(r"^\t\t\trewards: \[", block, re.M)
    start = m.end() - 1
    end = match_bracket(block, start)
    i, keep, dropped = start + 1, [], 0
    while True:
        i = block.find("{", i, end)
        if i < 0:
            break
        j = match_bracket(block, i)
        if str(loads(block[i:j]).get("table_id")) in ours:
            dropped += 1
        else:
            keep.append(block[i:j])
        i = j
    if not dropped:
        return block
    if not keep:
        return block[:m.start()] + block[end:].lstrip("\n")
    return block[:start] + "[\n" + "".join("\t\t\t\t%s\n" % k for k in keep) + "\t\t\t]" + block[end:]


def patch_chapter(path, used, stats, check):
    text = open(path, encoding="utf-8").read()
    data = loads(text)
    ours = {table_long(t["id"]) for t in TABLES.values()}
    edits = []
    for q in data.get("quests", []):
        stats["quests"] += 1
        current = {str(r.get("table_id")) for r in q.get("rewards", [])} & ours
        if current:
            wanted = {t for t in ours if any(t in e for e in rewards_for(q["id"], set()))}
            if current == wanted:
                stats["already"] += 1
            elif wanted < current:
                stats["trimmed" if wanted else "removed"] += 1
                edits.append(quest_span(text, q["id"]) + (None, current - wanted))
            else:
                raise SystemExit("quest %s has another draw: %s" % (q["id"], current))
            continue
        if not eligible(q):
            stats["ineligible"] += 1
            continue
        entries = rewards_for(q["id"], used)
        if not entries:
            stats["skipped"] += 1
            continue
        cosmetic = table_long(TABLES["quest_cosmetic"]["id"]) in entries[0]
        stats["cosmetic" if cosmetic else "snack"] += 1
        edits.append(quest_span(text, q["id"]) + (entries, None))
    for start, end, entries, drop in sorted(edits, key=lambda e: e[0], reverse=True):
        block = text[start:end]
        block = patch_quest(block, entries) if entries else strip_quest(block, drop)
        text = text[:start] + block + text[end:]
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
    stats = dict.fromkeys(["quests", "already", "trimmed", "removed", "ineligible", "skipped", "snack", "cosmetic"], 0)
    for path in sorted(glob.glob(QUESTS + "/chapters/*.snbt")):
        patch_chapter(path, used, stats, check)
    print(stats)


if __name__ == "__main__":
    main()
