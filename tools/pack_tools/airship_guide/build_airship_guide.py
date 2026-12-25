#!/usr/bin/env python3
"""Builds the "Seu Barco Voador" FTB Quests chapter and the texts of three quests of the Welcome
chapter (starting boat, /home and void) and of the "Piloto Automático" chapter from content.json. Idempotent; shares the writers of ../pet_guide/build_pet_guide.py.
The texts live only in content.json: an edit made straight in the lang files is lost on the next run.
Run from anywhere: python3 -I tools/pack_tools/airship_guide/build_airship_guide.py
"""
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "pet_guide"))
import build_pet_guide as guide  # noqa: E402

LANGS = ("en", "pt")


def collect_ids(content):
    found = [content["chapter"]["id"]]
    for quest in content["quests"]:
        found += [quest["id"]] + [e["id"] for e in quest["tasks"] + quest["rewards"]]
    return found


def check(content):
    found = collect_ids(content)
    bad = [i for i in found if not guide.ID_RE.match(i)]
    dup = {i for i in found if found.count(i) > 1} | (set(found) & guide.other_ids(content["chapter"]["filename"]))
    if bad or dup:
        sys.exit("invalid ids: %s, duplicated ids: %s" % (bad, sorted(dup)))
    welcome = (guide.QUESTS / "chapters/welcome.snbt").read_text(encoding="utf-8")
    for quest in content["welcome"]:
        if quest["id"] not in welcome or quest["task"] not in welcome:
            sys.exit("quest %s missing in welcome.snbt" % quest["id"])
    # The autopilot boxes live in the chapter file (position, tasks, rewards); only their texts come from here.
    filename = content["autopilot"]["filename"]
    chapter = (guide.QUESTS / "chapters" / (filename + ".snbt")).read_text(encoding="utf-8")
    for quest in [content["autopilot"]] + content["autopilot"]["quests"]:
        if quest["id"] not in chapter:
            sys.exit("id %s missing in %s.snbt" % (quest["id"], filename))


def add_texts(prefix, quest, tasks, loc, snbt):
    """Texts of one quest: localizer entries per language and the snbt keys that point to them."""
    base = "%squest%s." % (prefix, quest["id"])

    def put(key, values):
        for lang in LANGS:
            # Minecraft's I18n.get runs String.format on the text: a lone % shows "Format error".
            loc[lang][key] = values[lang].replace("%", "%%")
        return "{%s}" % key

    snbt["quest.%s.title" % quest["id"]] = '"%s"' % put(base + "title", quest["title"])
    snbt["quest.%s.quest_subtitle" % quest["id"]] = '"%s"' % put(base + "subtitle", quest["subtitle"])
    for task_id, title in tasks:
        snbt["task.%s.title" % task_id] = '"%s"' % put("%stask.%s.title" % (base, task_id), title)
    if len(quest["lines"]["en"]) != len(quest["lines"]["pt"]):
        sys.exit("en/pt line count differs: " + quest["id"])
    refs = [put("%sdescription%d" % (base, i + 1), {lang: quest["lines"][lang][i] for lang in LANGS})
            for i in range(len(quest["lines"]["en"]))]
    snbt["quest.%s.quest_desc" % quest["id"]] = "[\n%s\n\t]" % '\n\t\t""\n'.join('\t\t"%s"' % r for r in refs)


def chapter_texts(prefix, chapter):
    """Title and subtitle of a chapter: localizer entries per language and the snbt keys."""
    loc = {lang: {prefix + "title": chapter["title"][lang], prefix + "subtitle0": chapter["subtitle"][lang]}
           for lang in LANGS}
    snbt = {"chapter.%s.title" % chapter["id"]: '"{%stitle}"' % prefix,
            "chapter.%s.chapter_subtitle" % chapter["id"]: '["{%ssubtitle0}"]' % prefix}
    return loc, snbt


def existing_rewards(text):
    """Reward block of each quest already in the chapter; other tools edit them after this one."""
    blocks = {}
    for match in re.finditer(r'^\t\t\tid: "([0-9A-F]{16})"\n(\t\t\trewards: \[.*?^\t\t\t\}?\])$', text, re.M | re.S):
        blocks[match.group(1)] = match.group(2)
    return blocks


def quest_snbt(quest, ids, kept):
    out = ["\t\t{"]
    if quest["deps"]:
        out.append("\t\t\tdependencies: [%s]" % ", ".join('"%s"' % ids[d] for d in quest["deps"]))
    out += ['\t\t\ticon: { id: "%s" }' % quest["icon"], '\t\t\tid: "%s"' % quest["id"]]
    if quest["id"] in kept:
        out.append(kept[quest["id"]])
    elif quest["rewards"]:
        rewards = ['\t\t\t\t{ count: %d, id: "%s", item: { count: 1, id: "%s" }, type: "item" }'
                   % (r["count"], r["id"], r["item"]) for r in quest["rewards"]]
        out.append("\t\t\trewards: [\n%s\n\t\t\t]" % "\n".join(rewards))
    if "size" in quest:
        out.append("\t\t\tsize: %.1fd" % quest["size"])
    tasks = ['\t\t\t\t{ id: "%s", item: { count: 1, id: "%s" }, type: "item" }' % (t["id"], t["item"])
             if "item" in t else '\t\t\t\t{ id: "%s", type: "checkmark" }' % t["id"] for t in quest["tasks"]]
    out.append("\t\t\ttasks: [\n%s\n\t\t\t]" % "\n".join(tasks))
    out += ["\t\t\tx: %sd" % float(quest["x"]), "\t\t\ty: %sd" % float(quest["y"]), "\t\t}"]
    return "\n".join(out)


def write_lang(prefix, loc, snbt):
    guide.merge_snbt_lang(guide.QUESTS / "lang/en_us.snbt", snbt, prefix)
    guide.merge_json_lang(guide.LOCALIZER / "en_us.json", loc["en"], prefix)
    guide.merge_json_lang(guide.LOCALIZER / "pt_br.json", loc["pt"], prefix)


def main():
    content = json.loads((HERE / "content.json").read_text(encoding="utf-8"))
    check(content)
    chapter, quests = content["chapter"], content["quests"]
    prefix = "ftbquests.chapter.%s." % chapter["filename"]
    loc, snbt = chapter_texts(prefix, chapter)
    for quest in quests:
        add_texts(prefix, quest, [(t["id"], t["title"]) for t in quest["tasks"] if "title" in t], loc, snbt)
    ids = {quest["key"]: quest["id"] for quest in quests}
    path = guide.QUESTS / "chapters" / (chapter["filename"] + ".snbt")
    old = path.read_text(encoding="utf-8") if path.exists() else ""
    kept = existing_rewards(old)
    index = re.search(r"^\torder_index: (\d+)$", old, re.M)
    text = ('{\n\tautofocus_id: "%s"\n\tdefault_hide_dependency_lines: false\n\tdefault_quest_shape: ""\n'
            '\tfilename: "%s"\n\tgroup: "%s"\n\ticon: {\n\t\tid: "%s"\n\t}\n\tid: "%s"\n\timages: [ ]\n'
            '\torder_index: %s\n\tquest_links: [ ]\n\tquests: [\n%s\n\t]\n}\n'
            % (quests[0]["id"], chapter["filename"], guide.GROUP, chapter["icon"], chapter["id"],
               index.group(1) if index else "0",
               "\n".join(quest_snbt(q, ids, kept) for q in quests)))
    path.write_text(text, encoding="utf-8")
    write_lang(prefix, loc, snbt)

    for welcome in content["welcome"]:
        loc, snbt = {lang: {} for lang in LANGS}, {}
        add_texts("ftbquests.chapter.welcome.", welcome, [(welcome["task"], welcome["task_title"])], loc, snbt)
        write_lang("ftbquests.chapter.welcome.quest%s." % welcome["id"], loc, snbt)
    autopilot = content["autopilot"]
    prefix = "ftbquests.chapter.%s." % autopilot["filename"]
    loc, snbt = chapter_texts(prefix, autopilot)
    for quest in autopilot["quests"]:
        add_texts(prefix, quest, [], loc, snbt)
    write_lang(prefix, loc, snbt)
    # The chapter order is only set when the chapter is new, so later reorders survive.
    changed = "kept" if old else guide.set_order() or "none"
    print("quests: %d, rewards kept: %d, order changed: %s" % (len(quests), len(kept), changed))


if __name__ == "__main__":
    main()
