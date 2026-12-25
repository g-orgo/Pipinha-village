#!/usr/bin/env python3
"""Applies quest_voices/*.txt: portrait, name and in-character text of each quest.

Run from the instance root: python3 -I tools/pack_tools/gen_quest_voices.py [--check]
Idempotent. Touches only quest_desc in lang/en_us.snbt and the description keys of
those quests in ftbquestlocalizer en_us/pt_br. Format in quest_voices/README.md.
"""
import json
import re
import sys
from pathlib import Path

SOURCE = Path("tools/pack_tools/quest_voices")
SNBT = Path("config/ftbquests/quests/lang/en_us.snbt")
LOCALIZER = "kubejs/assets/ftbquestlocalizer/lang/%s.json"
PORTRAIT = "dialog:textures/portraits/%s.png"
SPEAKERS = {
    "maria": ("Maria", "shepherd"), "leon": ("Leon", "market"), "caroline": ("Caroline", "banker"),
    "aiden": ("Aiden", "blacksmith"), "ace": ("Ace", "carpenter"), "veronica": ("Veronica", "librarian"),
    "carlos": ("Carlos", "trader"), "evelyne": ("Evelyne", "witch"), "haruna": ("Haruna", "fisher"),
    "selene": ("Selene", "goddess"), "wise_oak": ("{ftbquests.voice.wise_oak}", None),
}
# Only name that changes with the language.
WISE_OAK_NAME = {"en_us": "Wise Oak", "pt_br": "Carvalho Sábio"}
DIAGRAM = "\u2b1c"
KEY = re.compile(r"\{(ftbquests\.[^}]*\.)(description\d+|voice)\}")


def parse_sources():
    quests, errors = {}, []
    for path in sorted(SOURCE.glob("*.txt")):
        current = None
        for number, line in enumerate(path.read_text().splitlines(), 1):
            where = f"{path.name}:{number}"
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            if line.startswith("= "):
                parts = line.split()
                if len(parts) != 3 or parts[2] not in SPEAKERS or parts[1] in quests:
                    errors.append(f"{where}: bad or repeated header")
                    current = None
                    continue
                current = quests[parts[1]] = {"speaker": parts[2], "lines": [], "where": where}
                continue
            halves = [half.strip() for half in line.split(" | ")]
            if current is None or len(halves) != 2 or not all(halves):
                errors.append(f"{where}: expected 'english | português' under a header")
                continue
            kind = "text"
            for prefix, name in (("link:", "link"), ("+ ", "opening")):
                if halves[0].startswith(prefix):
                    kind, halves[0] = name, halves[0][len(prefix):].strip()
                    halves[1] = halves[1].removeprefix(prefix).strip()
            for half in halves:
                if re.search(r"[\u2013\u2014]", half):
                    errors.append(f"{where}: dash not allowed")
                if re.search(r"(?<!%)(%%)*%(?!%)", half):
                    errors.append(f"{where}: write % as %%")
                if re.search(r"&[^0-9a-fk-or]", half):
                    errors.append(f"{where}: stray &")
                if re.search(r"&[0-9a-fk-o]", half.rpartition("&r")[2]):
                    errors.append(f"{where}: color without &r")
                if "{" in half or '"' in half and kind == "link":
                    errors.append(f"{where}: brace or quote not allowed")
            if halves[0].startswith("- ") != halves[1].startswith("- "):
                errors.append(f"{where}: list marker only on one side")
            # A row of the diagram needs its indentation: ~ is a leading space.
            halves = [half.replace("~", " ") if DIAGRAM in half else half for half in halves]
            current["lines"].append((kind, *halves))
    return quests, errors


def is_generated(line):
    names = {f"&6&l{name}&r" for name, _ in SPEAKERS.values()}
    return line.startswith(("{image:dialog:", "{image:mysticaloaktree:")) or line in names


def is_tight(line):
    """List items and diagram rows stay together, without a blank line."""
    return line.startswith("- ") or DIAGRAM in line


def header(speaker):
    name, portrait = SPEAKERS[speaker]
    image = PORTRAIT % portrait if portrait else "mysticaloaktree:textures/block/wise_oak.png"
    return ["{image:%s width:64 height:64 align:left}" % image, f"&6&l{name}&r", ""]


def main():
    quests, errors = parse_sources()
    text = SNBT.read_text()
    langs = {code: json.loads(Path(LOCALIZER % code).read_text()) for code in ("en_us", "pt_br")}
    for quest_id, quest in quests.items():
        pattern = re.compile(r"^\tquest\.%s\.quest_desc: (\[\n(?:\t\t.*\n)*\t\]|\[.*\])$" % quest_id, re.M)
        found = pattern.search(text)
        if not found or not quest["lines"]:
            errors.append(f"{quest['where']}: quest without description or without lines")
            continue
        old = json.loads("[" + ",".join(re.findall(r'"(?:[^"\\]|\\.)*"', found[1])) + "]")
        old = [line for line in old if not is_generated(line)]
        prefix = next((m[1] for m in map(KEY.fullmatch, old) if m), None)
        links = [line for line in old if line.startswith("[")]
        images = [line for line in old if ".image" in line]
        unknown = [l for l in old if l and not KEY.fullmatch(l) and l not in links + images]
        kinds = [kind for kind, _, _ in quest["lines"]]
        if not prefix or unknown or kinds.count("link") != len(links):
            errors.append(f"{quest['where']}: unsupported description or missing link line {unknown}")
            continue
        entries, body = {}, []
        if "opening" in kinds:
            if kinds != ["opening"]:
                errors.append(f"{quest['where']}: an opening line goes alone")
                continue
            entries[prefix + "voice"] = quest["lines"][0][1:]
            kept = [line for line in old if not line.endswith(".voice}")]
            while kept and not kept[0]:
                kept.pop(0)
            body = ["{%svoice}" % prefix, ""] + kept
        else:
            for code in langs:
                for line in old:
                    if KEY.fullmatch(line):
                        langs[code].pop(line[1:-1], None)
            previous, count = None, 0
            for kind, english, portuguese in quest["lines"]:
                if kind == "link":
                    line = links.pop(0)
                    key = re.search(r'"translate":"([^"]+)"', line)[1]
                else:
                    count += 1
                    key = f"{prefix}description{count}"
                    line = "{%s}" % key
                entries[key] = (english, portuguese)
                if previous is not None and not (is_tight(previous) and is_tight(english)):
                    body.append("")
                body.append(line)
                previous = english
            for image in images:
                body += ["", image]
        for key, pair in entries.items():
            langs["en_us"][key], langs["pt_br"][key] = pair
        lines = "".join("\t\t%s\n" % json.dumps(l, ensure_ascii=False) for l in header(quest["speaker"]) + body)
        text = text[:found.start(1)] + "[\n" + lines + "\t]" + text[found.end(1):]
    print(f"{len(quests)} quests, {len(errors)} errors")
    print("\n".join(errors[:60]))
    if errors:
        sys.exit(1)
    if "--check" in sys.argv:
        return
    SNBT.write_text(text)
    for code, data in langs.items():
        data["ftbquests.voice.wise_oak"] = WISE_OAK_NAME[code]
        Path(LOCALIZER % code).write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n")


if __name__ == "__main__":
    main()
