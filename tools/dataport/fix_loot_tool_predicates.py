#!/usr/bin/env python3
"""Converts the 1.20 tool predicates of kubejs/data loot files to the 1.21 format.

1.21 ignores the old keys ("enchantments", "tag") without an error, which leaves an empty
predicate that is always true: leaves drop themselves by hand, ores as with Silk Touch.

Usage: python3 tools/dataport/fix_loot_tool_predicates.py [--check]
--check only lists the files still in the old format (exit 1 when there is any).
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "kubejs" / "data"
FOLDERS = ("loot_table", "loot_modifiers", "predicate", "item_modifier")
SHEARS = "#c:tools/shear"  # NeoForge tag: vanilla, forge:shears (magic shears) and Botania
TAGS = {"forge:shears": SHEARS}


def convert(predicate):
    """Rewrites one item predicate in place; returns True when it changed."""
    changed = False
    if "enchantments" in predicate:
        predicate.setdefault("predicates", {})["minecraft:enchantments"] = [
            {("enchantments" if key == "enchantment" else key): value for key, value in entry.items()}
            for entry in predicate.pop("enchantments")
        ]
        changed = True
    if "tag" in predicate:
        tag = predicate.pop("tag")
        predicate["items"] = TAGS.get(tag, "#" + tag)
        changed = True
    if predicate.get("items") in ("minecraft:shears", ["minecraft:shears"]):
        predicate["items"] = SHEARS
        changed = True
    return changed


def walk(node):
    changed = False
    if isinstance(node, dict):
        if str(node.get("condition", "")).endswith("match_tool") and isinstance(node.get("predicate"), dict):
            changed = convert(node["predicate"])
        for value in node.values():
            changed = walk(value) or changed
    elif isinstance(node, list):
        for value in node:
            changed = walk(value) or changed
    return changed


def main():
    check = "--check" in sys.argv[1:]
    found = []
    for path in sorted(ROOT.rglob("*.json")):
        if not set(FOLDERS) & set(path.relative_to(ROOT).parts):
            continue
        data = json.loads(path.read_text(encoding="utf-8"))
        if not walk(data):
            continue
        found.append(path)
        if not check:
            path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for path in found:
        print(path.relative_to(ROOT))
    print(f"{len(found)} file(s) {'in the old format' if check else 'converted'}")
    sys.exit(1 if check and found else 0)


main()
