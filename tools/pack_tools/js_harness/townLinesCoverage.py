"""Checks that every id global.townProfessionDialog can return has a dialog file and lang keys.

Usage: python3 tools/pack_tools/js_harness/townLinesCoverage.py (from the project root)
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
LANGS = ["en_us", "pt_br"]
TOWN = ROOT / "kubejs/startup_scripts/professions/townLines.js"
DIALOGS = ROOT / "kubejs/data/dialog/dialogs"
LANG_DIR = ROOT / "kubejs/assets/dialog/lang"


def table():
    text = TOWN.read_text(encoding="utf-8")
    block = re.search(r"global\.townProfessionLines = \{(.*?)\n\};", text, re.S)
    if not block:
        sys.exit("townLines table not found")
    table = {}
    for npc, body in re.findall(r"^\t(\w+): \{(.*?)\},?$", block.group(1), re.M):
        table[npc] = {p: int(c) for p, c in re.findall(r"(\w+): (\d+)", body)}
    return table


def main():
    errors = []
    langs = {}
    for lang in LANGS:
        langs[lang] = json.loads((LANG_DIR / f"{lang}.json").read_text(encoding="utf-8"))
    ids = 0
    for npc, profs in table().items():
        for prof, count in profs.items():
            for n in range(count):
                ids += 1
                name = f"{npc}_profession_{prof}_{n}"
                key = f"dialog.npc.{npc}.profession_{prof}_{n}"
                if not (DIALOGS / f"{name}.json").is_file():
                    errors.append(f"missing dialog file {name}.json")
                for lang in LANGS:
                    if key not in langs[lang]:
                        errors.append(f"missing {key} in {lang}")
    partners = re.findall(r'^\t(\w+): \{ npc: "(\w+)", (.*?) \},$', TOWN.read_text(encoding="utf-8"), re.M)
    if not partners:
        errors.append("professionPartners table not found")
    for prof, npc, counts in partners:
        for level, count in re.findall(r"(\w+): (\d+)", counts):
            for n in range(int(count)):
                ids += 1
                name = f"romance_{prof}_{level}_{n}"
                if not (DIALOGS / f"{npc}_{name}.json").is_file():
                    errors.append(f"missing dialog file {npc}_{name}.json")
                for lang in LANGS:
                    if f"dialog.npc.{npc}.{name}" not in langs[lang]:
                        errors.append(f"missing {npc} {name} in {lang}")
    if "wise_oak" in table():
        errors.append("wise_oak must not have profession lines")
    for err in errors[:20]:
        print("FAIL " + err)
    print(f"ids={ids} errors={len(errors)}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
