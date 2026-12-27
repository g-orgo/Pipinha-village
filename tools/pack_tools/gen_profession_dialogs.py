#!/usr/bin/env python3
"""Generate the profession greeting dialogs for town NPCs.

Source of the texts: tools/pack_tools/profession_dialog_texts.json
  { npc: { profession: { lang: [line_0, line_1] } } }
and tools/pack_tools/profession_romance_texts.json, the partner each profession comes with:
  { profession: { npc, start | low | mid | high: [[english, portuguese], ...] } }
  start is said once, when the partner sees the signed contract; the others go by friendship.
and tools/pack_tools/profession_shop_texts.json, the supplies shop the partner runs for each profession:
  the menu that asks which shop to open, when the player follows a profession of that partner.

Writes, idempotently:
  - kubejs/data/dialog/dialogs/<npc>_profession_<prof>_<n>.json
  - kubejs/data/dialog/dialogs/<npc>_romance_<prof>_<level>_<n>.json
  - kubejs/data/dialog/dialogs/<npc>_profession_shop_<prof>[_<prof>].json
  - own keys (dialog.npc.<npc>.profession_* and .romance_*) in kubejs/assets/dialog/lang/<lang>.json
  - the GENERATED block of kubejs/startup_scripts/professions/townLines.js

Usage:
  python3 gen_profession_dialogs.py          generate
  python3 gen_profession_dialogs.py --check  verify only, exit 1 on any drift
"""

import itertools
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TEXTS = ROOT / "tools/pack_tools/profession_dialog_texts.json"
ROMANCE = ROOT / "tools/pack_tools/profession_romance_texts.json"
SHOP_TEXTS = ROOT / "tools/pack_tools/profession_shop_texts.json"
DIALOG_DIR = ROOT / "kubejs/data/dialog/dialogs"
LANG_DIR = ROOT / "kubejs/assets/dialog/lang"
TOWN_LINES = ROOT / "kubejs/startup_scripts/professions/townLines.js"

LANGS = ["en_us", "pt_br"]
LEVELS = ["start", "low", "mid", "high"]
BEGIN = "// BEGIN GENERATED (tools/pack_tools/gen_profession_dialogs.py)"
END = "// END GENERATED"


def load_texts():
    data = json.loads(TEXTS.read_text(encoding="utf-8"))
    # Every NPC/profession must have all languages and exactly 2 lines.
    for npc, profs in data.items():
        for prof, langs in profs.items():
            for lang in LANGS:
                lines = langs.get(lang)
                if not lines or len(lines) != 2 or not all(lines):
                    raise SystemExit(f"missing or invalid text: {npc}/{prof}/{lang}")
    return data


def entries(data):
    """Yield (npc, prof, n, key_and_texts) for every generated line."""
    for npc, profs in data.items():
        for prof, langs in profs.items():
            for n in range(2):
                key = f"dialog.npc.{npc}.profession_{prof}_{n}"
                texts = {lang: langs[lang][n] for lang in LANGS}
                yield npc, prof, n, key, texts


def load_romance():
    data = json.loads(ROMANCE.read_text(encoding="utf-8"))
    for prof, partner in data.items():
        for level in LEVELS:
            lines = partner.get(level)
            if not lines or any(len(line) != len(LANGS) or not all(line) for line in lines):
                raise SystemExit(f"missing or invalid romance text: {prof}/{level}")
            if any(re.search("[\u2013\u2014]", text) for line in lines for text in line):
                raise SystemExit(f"no dashes: {prof}/{level}")
    return data


def romance_entries(romance):
    """Yield (npc, prof, name, key, texts) for every line of a partner."""
    for prof, partner in romance.items():
        npc = partner["npc"]
        for level in LEVELS:
            for n, line in enumerate(partner[level]):
                name = f"romance_{prof}_{level}_{n}"
                yield npc, prof, name, f"dialog.npc.{npc}.{name}", dict(zip(LANGS, line))


def chatter_ending(npc):
    """Return (last entry fields, extra entries) copied from the NPC's daily chatter.

    The profession greeting replaces the daily chatter, so it must end the same way:
    the entry-level "openshop" command, or the Carpenter's shop options plus their "end" target.
    Without it the first click of the day only showed the line and the shop needed a second click.
    """
    chatter = DIALOG_DIR / f"{npc}_chatter_friendship0_0.json"
    if not chatter.exists():
        raise SystemExit(f"missing chatter dialog to copy the ending from: {chatter.name}")
    found = json.loads(chatter.read_text(encoding="utf-8"))["entries"]
    with_options = [e for e in found if e.get("options")]
    if with_options:
        last = {"options": with_options[-1]["options"]}
        extra = [e for e in found if e.get("id") == "end"]
        return last, extra
    commands = found[-1].get("commands")
    if not commands:
        raise SystemExit(f"{chatter.name} has neither options nor commands at the end")
    return {"commands": commands}, []


def shop_option(key, shop):
    return {"text": {"translate": key}, "target": "end", "commands": [f"dialogshop shop {shop}"]}


def supplies_option(npc, prof, shops):
    return shop_option(f"dialog.npc.{npc}.profession_shop_{prof}", shops["professions"][prof]["shop"])


def with_supplies(ending, npc, profs, shops):
    """Add the supplies shops right after the NPC's own shop. A talk that opens the shop by itself gets a menu."""
    last, extra = ending
    options = last.get("options") or [shop_option(f"dialog.npc.{npc}.profession_shop_own", npc)]
    supplies = [supplies_option(npc, prof, shops) for prof in profs]
    return {"options": [options[0], *supplies, *options[1:]]}, extra or [{"id": "end"}]


def line_ending(npc, prof, romance, shops):
    """A partner who already ends the talk with a menu (Ace) offers the supplies there too."""
    ending = chatter_ending(npc)
    if "options" in ending[0] and prof in shops["professions"] and romance[prof]["npc"] == npc:
        return with_supplies(ending, npc, [prof], shops)
    return ending


def partner_shops(romance, shops):
    """Yield (npc, professions) for every set of professions with a shop that a player can hold per partner."""
    by_npc = {}
    # Order of global.professionIds, which is also the order of this file.
    for prof in shops["professions"]:
        by_npc.setdefault(romance[prof]["npc"], []).append(prof)
    for npc, profs in by_npc.items():
        for size in range(1, len(profs) + 1):
            for held in itertools.combinations(profs, size):
                yield npc, held


def dialog_json(npc, name, title, key, ending):
    last, extra = ending
    return {
        "id": f"{npc}_{name}",
        "title": title,
        "description": f"dialog.npc.{npc}.chatter.description",
        "allowClose": True,
        "entries": [
            {
                "id": "start",
                "speaker": {"translate": f"dialog.npc.{npc}.name", "color": "white"},
                "text": [{"translate": key}],
                "portraits": [{"path": f"{npc}.png", "position": "INLINE", "brightness": 1}],
                **last,
            },
            *extra,
        ],
    }


def render_dialog(obj):
    return json.dumps(obj, indent="\t", ensure_ascii=False) + "\n"


def merge_lang(text, own_prefix_re, own_lines):
    """Replace our own keys in a flat lang file, keep everything else untouched."""
    lines = text.splitlines()
    if not lines:
        lines = ["{", "}"]
    head, body, tail = lines[0], lines[1:-1], lines[-1]
    if head != "{" or tail != "}":
        raise SystemExit("unexpected lang file layout")
    body = [line for line in body if not own_prefix_re.match(line)]
    if body:
        body[-1] = body[-1].rstrip().rstrip(",") + ("," if own_lines else "")
    body.extend(line + "," for line in own_lines[:-1])
    body.extend(own_lines[-1:])
    return "\n".join(["{", *body, "}"]) + "\n"


def render_block(data, romance, shops):
    out = [BEGIN, "global.townProfessionLines = {"]
    for npc, profs in data.items():
        counts = ", ".join(f"{p}: {len(profs[p]['en_us'])}" for p in profs)
        out.append(f"\t{npc}: {{ {counts} }},")
    out.append("};")
    out.append("global.professionPartners = {")
    for prof, partner in romance.items():
        counts = ", ".join(f"{level}: {len(partner[level])}" for level in LEVELS)
        shop = f', shop: "{shops["professions"][prof]["shop"]}"' if prof in shops["professions"] else ""
        out.append(f'\t{prof}: {{ npc: "{partner["npc"]}", {counts}{shop} }},')
    out.append("};")
    out.append(END)
    return "\n".join(out)


def replace_block(source, block):
    pattern = re.compile(re.escape(BEGIN) + r".*?" + re.escape(END), re.S)
    if not pattern.search(source):
        raise SystemExit("GENERATED markers not found in townLines.js")
    return pattern.sub(lambda _m: block, source, count=1)


def build():
    data = load_texts()
    romance = load_romance()
    shops = json.loads(SHOP_TEXTS.read_text(encoding="utf-8"))
    files = {}
    lang_lines = {lang: [] for lang in LANGS}
    prefix_re = re.compile(r'^\t"dialog\.npc\.(?:' + "|".join(data) + r')\.(?:profession|romance)_')
    for npc, prof, n, key, texts in entries(data):
        files[DIALOG_DIR / f"{npc}_profession_{prof}_{n}.json"] = render_dialog(
            dialog_json(npc, f"profession_{prof}_{n}", f"{npc} profession greeting: {prof} {n}", key,
                        line_ending(npc, prof, romance, shops))
        )
        for lang in LANGS:
            lang_lines[lang].append(f"\t{json.dumps(key)}: {json.dumps(texts[lang], ensure_ascii=False)}")
    for npc, prof, name, key, texts in romance_entries(romance):
        files[DIALOG_DIR / f"{npc}_{name}.json"] = render_dialog(
            dialog_json(npc, name, f"{npc}, partner of the {prof}: {name}", key,
                        line_ending(npc, prof, romance, shops))
        )
        for lang in LANGS:
            lang_lines[lang].append(f"\t{json.dumps(key)}: {json.dumps(texts[lang], ensure_ascii=False)}")
    shop_keys = {}
    for npc, profs in partner_shops(romance, shops):
        name = f"profession_shop_{'_'.join(profs)}"
        key = f"dialog.npc.{npc}.profession_shop_line"
        ending = with_supplies(chatter_ending(npc), npc, profs, shops)
        files[DIALOG_DIR / f"{npc}_{name}.json"] = render_dialog(
            dialog_json(npc, name, f"{npc}, which shop to open: {', '.join(profs)}", key, ending)
        )
        shop_keys[key] = shops["greeting"][npc]
        if ending[0]["options"][0]["text"]["translate"].endswith(".profession_shop_own"):
            shop_keys[f"dialog.npc.{npc}.profession_shop_own"] = shops["own_shop"]
        for prof in profs:
            shop_keys[f"dialog.npc.{npc}.profession_shop_{prof}"] = shops["professions"][prof]["option"]
    for key, texts in shop_keys.items():
        for lang, text in zip(LANGS, texts, strict=True):
            lang_lines[lang].append(f"\t{json.dumps(key)}: {json.dumps(text, ensure_ascii=False)}")
    for lang in LANGS:
        path = LANG_DIR / f"{lang}.json"
        current = path.read_text(encoding="utf-8") if path.exists() else "{\n}\n"
        files[path] = merge_lang(current, prefix_re, lang_lines[lang])
    current = TOWN_LINES.read_text(encoding="utf-8")
    files[TOWN_LINES] = replace_block(current, render_block(data, romance, shops)) + ""
    return files


def main():
    check = "--check" in sys.argv[1:]
    files = build()
    drift = []
    for path, content in files.items():
        if path.exists() and path.read_text(encoding="utf-8") == content:
            continue
        drift.append(path)
        if not check:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
    for path, content in files.items():
        if path.suffix == ".json":
            json.loads(content)  # raises on invalid JSON
    for path in drift:
        print(("DRIFT " if check else "WROTE ") + str(path.relative_to(ROOT)))
    if check and drift:
        return 1
    print(f"ok: {len(files)} files, {len(drift)} changed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
