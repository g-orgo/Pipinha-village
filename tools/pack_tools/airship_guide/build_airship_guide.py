#!/usr/bin/env python3
"""Writes the texts of the starting boat quests (chapter getting_started) and of the "Piloto Automático" quests (chapter iii__advanced_farming) from content.json. Idempotent; shares the writers of ../pet_guide/build_pet_guide.py.
The texts live only in content.json: an edit made straight in the lang files is lost on the next run.
Position, dependencies, tasks and rewards live in the chapter files.
The lines a villager tells come from ../quest_voices: run ../gen_quest_voices.py after this one.
Run from anywhere: python3 -I tools/pack_tools/airship_guide/build_airship_guide.py
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "pet_guide"))
import build_pet_guide as guide  # noqa: E402

LANGS = ("en", "pt")


def check(section):
    """The boxes live in the chapter file; only their texts come from here."""
    chapter = (guide.QUESTS / "chapters" / (section["chapter"] + ".snbt")).read_text(encoding="utf-8")
    for quest in section["quests"]:
        for found in [quest["id"]] + [t["id"] for t in quest.get("tasks", [])]:
            if 'id: "%s"' % found not in chapter:
                sys.exit("id %s missing in %s.snbt" % (found, section["chapter"]))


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


def write_lang(prefix, loc, snbt):
    guide.merge_snbt_lang(guide.QUESTS / "lang/en_us.snbt", snbt, prefix)
    guide.merge_json_lang(guide.LOCALIZER / "en_us.json", loc["en"], prefix)
    guide.merge_json_lang(guide.LOCALIZER / "pt_br.json", loc["pt"], prefix)


def main():
    content = json.loads((HERE / "content.json").read_text(encoding="utf-8"))
    for section in content.values():
        check(section)
    for section in content.values():
        prefix = "ftbquests.chapter.%s." % section["filename"]
        loc, snbt = {lang: {} for lang in LANGS}, {}
        for quest in section["quests"]:
            add_texts(prefix, quest, [(t["id"], t["title"]) for t in quest.get("tasks", [])], loc, snbt)
        write_lang(prefix, loc, snbt)
        print("%s: %d quests" % (section["filename"], len(section["quests"])))


if __name__ == "__main__":
    main()
