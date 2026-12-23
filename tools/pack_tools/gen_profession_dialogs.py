#!/usr/bin/env python3
"""Generate the profession greeting dialogs for town NPCs.

Source of the texts: tools/pack_tools/profession_dialog_texts.json
  { npc: { profession: { lang: [line_0, line_1] } } }

Writes, idempotently:
  - kubejs/data/dialog/dialogs/<npc>_profession_<prof>_<n>.json
  - own keys (dialog.npc.<npc>.profession_<prof>_<n>) in kubejs/assets/dialog/lang/<lang>.json
  - the GENERATED block of kubejs/startup_scripts/professions/townLines.js

Usage:
  python3 gen_profession_dialogs.py          generate
  python3 gen_profession_dialogs.py --check  verify only, exit 1 on any drift
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TEXTS = ROOT / "tools/pack_tools/profession_dialog_texts.json"
DIALOG_DIR = ROOT / "kubejs/data/dialog/dialogs"
LANG_DIR = ROOT / "kubejs/assets/dialog/lang"
TOWN_LINES = ROOT / "kubejs/startup_scripts/professions/townLines.js"

LANGS = ["en_us", "pt_br", "fr_fr", "es_es", "ko_kr", "zh_cn", "th_th"]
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


def dialog_json(npc, prof, n, key):
    last, extra = chatter_ending(npc)
    return {
        "id": f"{npc}_profession_{prof}_{n}",
        "title": f"{npc} profession greeting: {prof} {n}",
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


def render_block(data):
    out = [BEGIN, "global.townProfessionLines = {"]
    for npc, profs in data.items():
        counts = ", ".join(f"{p}: {len(profs[p]['en_us'])}" for p in profs)
        out.append(f"\t{npc}: {{ {counts} }},")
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
    files = {}
    lang_lines = {lang: [] for lang in LANGS}
    prefix_re = re.compile(r'^\t"dialog\.npc\.(?:' + "|".join(data) + r')\.profession_')
    for npc, prof, n, key, texts in entries(data):
        files[DIALOG_DIR / f"{npc}_profession_{prof}_{n}.json"] = render_dialog(
            dialog_json(npc, prof, n, key)
        )
        for lang in LANGS:
            lang_lines[lang].append(f"\t{json.dumps(key)}: {json.dumps(texts[lang], ensure_ascii=False)}")
    for lang in LANGS:
        path = LANG_DIR / f"{lang}.json"
        current = path.read_text(encoding="utf-8") if path.exists() else "{\n}\n"
        files[path] = merge_lang(current, prefix_re, lang_lines[lang])
    current = TOWN_LINES.read_text(encoding="utf-8")
    files[TOWN_LINES] = replace_block(current, render_block(data)) + ""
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
