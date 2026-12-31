#!/usr/bin/env python3
"""Builds the "Companheiros" FTB Quests chapter (tameable mob guide, no rewards) from content.json.

Idempotent: rewrites the chapter file, replaces every lang entry of the chapter (stale ones are
removed), regenerates the quest maps of kubejs/server_scripts/entities/petGuideQuests.js, writes the
Redomesticate taming definitions of content.json "taming" (kubejs/data/society/redomesticate/taming
and the entity tags they use), writes the tag of the mobs tamed by petting (content.json
"tame_by_petting", read by kubejs/startup_scripts/petTaming.js) and turns off the Redomesticate built-in
item taming of those mobs, writes the Redomesticate command whitelist (every tameable mob of the
guide minus content.json "command_exclude": an empty-hand click of the owner cycles follow, stay and
wander), and sets the order of the chapters of the Tutorial and Guides groups.
Chapter texts live only in content.json: an edit made straight in the lang files is lost on the next run.
Run from anywhere: python3 -I tools/pack_tools/pet_guide/build_pet_guide.py
Print fresh ids for new boxes: python3 -I tools/pack_tools/pet_guide/build_pet_guide.py --new-ids 4
"""
import hashlib
import json
import math
import random
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
QUESTS = ROOT / "config/ftbquests/quests"
LOCALIZER = ROOT / "kubejs/assets/ftbquestlocalizer/lang"
JS = ROOT / "kubejs/server_scripts/entities/petGuideQuests.js"
TAMING_JS = ROOT / "kubejs/startup_scripts/petTaming.js"
TRAITS_JS = ROOT / "kubejs/startup_scripts/petTraits.js"
GROUP = "439B0423947443D3"  # Guides
TUTORIAL = ["welcome", "getting_started", "ii__building_up_the_farm", "iii__advanced_farming",
            "iv__prismatic_farming", "ivi__mechanical_farming", "botania"]
GUIDES = ["valley_life", "transportation", "villagers", "tools", "armor_weapons__tools", "creatures",
          "settings_interface", "companheiros", "profissoes"]
COINS = {"crown": {"en": "Crowns", "pt": "Moedas de Ouro"},
         "ancient": {"en": "Ancient Coins", "pt": "Moedas Antigas"}}
EGG_LINE = {"en": "Spawn egg: crafting table with &6{m}&r, 4 &6{c}&r, 3 Bone Blocks and an egg.",
            "pt": "Ovo de spawn: bancada com &6{m}&r, 4 &6{c}&r, 3 Blocos de Osso e um ovo."}
# FTB Quests reads ids as signed longs: an id starting with 8-F is replaced on load and the
# lang keys lose their quest. Ids must start with 0-7.
ID_RE = re.compile(r"^[0-7][0-9A-F]{15}$")
# Item taming definitions shipped inside the Redomesticate jar (data/redomesticate/redomesticate/taming).
# A mob of "tame_by_petting" listed here gets an override pointing to the empty #society:no_taming tag,
# so the item no longer tames (nor is used up). Keep in sync with the jar when it updates.
REDOMESTICATE_BUILTIN = {
    "axolotl": {"entity": "minecraft:axolotl", "items": {"tag": "minecraft:axolotl_food"}},
    "frog": {"entity": "minecraft:frog", "items": {"tag": "redomesticate:tame_frogs_with"}},
    "ocelot": {"entity": "minecraft:ocelot", "items": {"tag": "minecraft:cat_food"}},
    "rabbit": {"entity": "minecraft:rabbit", "items": {"item": "minecraft:hay_block"}},
}


# Plain lines between boxes that do not depend on each other. FTB only draws lines for
# dependencies, and a dependency here would lock the box.
LINK_TEXTURE = "society:textures/gui/quest_link.png"


def link_images(filename, links):
    """Chapter images, one per link [x1, y1, x2, y2], as an SNBT list."""
    out = []
    for x1, y1, x2, y2 in links:
        key = "%s:%s,%s,%s,%s" % (filename, x1, y1, x2, y2)
        iid = "%016X" % (int(hashlib.sha256(key.encode()).hexdigest()[:16], 16) >> 1)
        # FTB scales image sizes by 1.5 and positions by 1.75, hence the 7/6.
        length = math.hypot(x2 - x1, y2 - y1) * 7 / 6
        angle = math.degrees(math.atan2(y2 - y1, x2 - x1))
        out.append("\t\t{\n\t\t\talpha: 150\n\t\t\tcolor: 13411235\n\t\t\theight: 0.12d\n\t\t\tid: \"%s\"\n"
                   "\t\t\timage: \"%s\"\n\t\t\trotation: %sd\n\t\t\twidth: %sd\n\t\t\tx: %sd\n\t\t\ty: %sd\n\t\t}"
                   % (iid, LINK_TEXTURE, round(angle, 3), round(length, 3),
                      round((x1 + x2) / 2, 3), round((y1 + y2) / 2, 3)))
    return "[\n%s\n\t]" % "\n".join(out) if out else "[ ]"


def other_ids(filename):
    ids = set()
    for path in (QUESTS / "chapters").glob("*.snbt"):
        if path.stem != filename:
            ids.update(re.findall(r'\bid: "([0-9A-F]{16})"', path.read_text(encoding="utf-8")))
    return ids


def check_ids(content):
    found = [content["chapter"]["id"], content["intro"]["id"], content["intro"]["task"]]
    for mob in content["pets"] + content["others"]:
        found += [mob["id"], mob["task"]]
    bad = [i for i in found if not ID_RE.match(i)]
    dup = {i for i in found if found.count(i) > 1} | (set(found) & other_ids(content["chapter"]["filename"]))
    if bad or dup:
        sys.exit("invalid ids: %s, duplicated ids: %s" % (bad, sorted(dup)))


def trait_lines(content, mob, lang):
    """What the mob gives as its affection grows: "trait" text and "aura" effect (petTraits.js)."""
    lines = [mob["trait"][lang]] if "trait" in mob else []
    if "aura" in mob:
        auras = content["auras"]
        line = auras["line"][lang].format(e=auras["names"][mob["aura"]][lang])
        lines.append(line + (auras["level"][lang] if mob["aura"] in auras["leveled"] else ""))
    return lines


def other_lines(content, mob, lang):
    group = content["groups"][mob["perk"]]
    lines = mob["lines"][lang] + [group["bonus"][lang]]
    if "scare" in group:
        lines.append(group["scare"][lang])
    return lines + trait_lines(content, mob, lang)


def pet_lines(content, pet, lang):
    group = content["groups"][pet["group"]]
    lines = [pet["intro"][lang], group["bonus"][lang]]
    if "scare" in group:
        lines.append(group["scare"][lang])
    lines += trait_lines(content, pet, lang)
    lines.append(pet["gift"][lang])
    mineral = pet.get("mineral_pt", pet["mineral"]) if lang == "pt" else pet["mineral"]
    lines.append(EGG_LINE[lang].format(m=mineral, c=COINS[pet.get("coin", "crown")][lang]))
    return lines


def build(content):
    ch = content["chapter"]
    base = "ftbquests.chapter." + ch["filename"]
    loc = {"en": {}, "pt": {}}
    snbt_lang = {}
    quests = []

    def add_text(obj_key, field_key, values):
        for lang in ("en", "pt"):
            loc[lang][field_key] = values[lang]
        snbt_lang[obj_key] = '"{' + field_key + '}"'

    add_text("chapter.%s.title" % ch["id"], base + ".title", ch["title"])
    for lang in ("en", "pt"):
        loc[lang][base + ".subtitle0"] = ch["subtitle"][lang]
    snbt_lang["chapter.%s.chapter_subtitle" % ch["id"]] = '["{' + base + '.subtitle0}"]'

    def add_quest(qid, tid, title, subtitle, lines, task_title):
        qkey = "%s.quest%s" % (base, qid)
        add_text("quest.%s.title" % qid, qkey + ".title", title)
        add_text("quest.%s.quest_subtitle" % qid, qkey + ".subtitle", subtitle)
        add_text("task.%s.title" % tid, qkey + ".task.title", task_title)
        refs = []
        for i in range(len(lines["en"])):
            key = "%s.description%d" % (qkey, i + 1)
            for lang in ("en", "pt"):
                loc[lang][key] = lines[lang][i]
            if refs:
                refs.append('\t\t""')
            refs.append('\t\t"{%s}"' % key)
        snbt_lang["quest.%s.quest_desc" % qid] = "[\n" + "\n".join(refs) + "\n\t]"

    intro = content["intro"]
    add_quest(intro["id"], intro["task"], intro["title"], intro["subtitle"], intro["lines"], intro["task_title"])
    quests.append("\t\t{\n\t\t\ticon: { id: \"%s\" }\n\t\t\tid: \"%s\"\n\t\t\tsize: 2.0d\n"
                  "\t\t\ttasks: [{\n\t\t\t\tid: \"%s\"\n\t\t\t\ttype: \"checkmark\"\n\t\t\t}]\n"
                  "\t\t\tx: 0.0d\n\t\t\ty: 0.0d\n\t\t}" % (intro["icon"], intro["id"], intro["task"]))
    for mob in content["pets"] + content["others"]:
        if "group" in mob:
            lines = {lang: pet_lines(content, mob, lang) for lang in ("en", "pt")}
            sub, task_title = content["groups"][mob["group"]]["sub"], content["task_titles"]["pet"]
        else:
            lines, sub = {lang: other_lines(content, mob, lang) for lang in ("en", "pt")}, mob["sub"]
            task_title = content["task_titles"][mob.get("complete", "tame")]
        if len(lines["en"]) != len(lines["pt"]):
            sys.exit("en/pt line count differs: " + mob["key"])
        add_quest(mob["id"], mob["task"], mob["title"], sub, lines, task_title)
        size = "\t\t\tsize: %sd\n" % mob["size"] if "size" in mob else ""
        quests.append("\t\t{\n\t\t\tid: \"%s\"\n%s\t\t\ttasks: [{\n\t\t\t\tid: \"%s\"\n"
                      "\t\t\t\titem: { count: 1, id: \"%s\" }\n\t\t\t\ttype: \"item\"\n\t\t\t}]\n"
                      "\t\t\tx: %sd\n\t\t\ty: %sd\n\t\t}" % (mob["id"], size, mob["task"], mob["egg"], mob["x"], mob["y"]))

    chapter = ("{\n\tautofocus_id: \"%s\"\n\tdefault_hide_dependency_lines: false\n\tdefault_quest_shape: \"\"\n"
               "\tfilename: \"%s\"\n\tgroup: \"%s\"\n\ticon: {\n\t\tid: \"%s\"\n\t}\n\tid: \"%s\"\n\timages: %s\n"
               "\torder_index: 0\n\tquest_links: [ ]\n\tquests: [\n%s\n\t]\n}\n"
               % (intro["id"], ch["filename"], GROUP, ch["icon"], ch["id"], link_images(ch["filename"], content.get("links", [])),
                  "\n".join(quests)))
    # Minecraft's I18n.get runs String.format on the text: a lone % shows "Format error".
    loc = {lang: {k: v.replace("%", "%%") for k, v in loc[lang].items()} for lang in loc}
    return chapter, snbt_lang, loc


def merge_snbt_lang(path, entries, marker):
    """Drops every entry that points to this chapter's keys, then appends the new ones."""
    lines = path.read_text(encoding="utf-8").rstrip().split("\n")
    if lines[-1] != "}":
        sys.exit("unexpected end of %s" % path)
    kept, entry = [], []
    for line in lines[1:-1]:
        if line.startswith("\t") and not line.startswith("\t\t") and not line.startswith("\t]"):
            kept += [] if marker in "\n".join(entry) else entry
            entry = []
        entry.append(line)
    kept += [] if marker in "\n".join(entry) else entry
    new = ["\t%s: %s" % (key, entries[key]) for key in sorted(entries)]
    path.write_text("\n".join([lines[0]] + kept + new + ["}"]) + "\n", encoding="utf-8")
    return len(lines) - 2 - len(kept), len(new)


def merge_json_lang(path, entries, prefix):
    """Replaces this chapter's keys in place (first old key's position), keeping the rest as is."""
    old = json.loads(path.read_text(encoding="utf-8"))
    out, placed = {}, False
    for key, value in old.items():
        if key.startswith(prefix):
            if not placed:
                out.update(entries)
                placed = True
        else:
            out[key] = value
    if not placed:
        out.update(entries)
    path.write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return len(entries)


def write_js(content):
    text = JS.read_text(encoding="utf-8")
    mobs = content["pets"] + content["others"]
    pairs = [(e, m) for m in mobs for e in [m["entity"]] + m.get("also", [])]
    quests = "".join('    "%s": "%s",\n' % (e, m["id"]) for e, m in pairs)
    interact = "".join('    "%s": true,\n' % e for e, m in pairs if m.get("complete") == "interact")
    block = ("  // BEGIN generated by tools/pack_tools/pet_guide/build_pet_guide.py\n"
             "  const PET_GUIDE_QUESTS = {\n%s  };\n  const INTERACT_ONLY = {\n%s  };\n  // END generated\n"
             % (quests, interact))
    new, count = re.subn(r"  // BEGIN generated.*?  // END generated\n", lambda m: block, text, flags=re.S)
    if count != 1:
        sys.exit("generated block not found in %s" % JS)
    JS.write_text(new, encoding="utf-8")


def write_taming_items(content):
    """Map entity -> taming item of petTaming.js (action bar hint when a wild one is petted)."""
    lines = []
    for data in content["taming"].values():
        items = data["items"]
        if "item" in items:
            value = '{ item: "%s" }' % items["item"]
        else:
            value = '{ lang: "society.husbandry.taming_item.%s" }' % items["tag"].split(":")[1]
        lines += ['    "%s": %s,\n' % (e, value) for e in data["entities"]]
    block = ("  // BEGIN generated by tools/pack_tools/pet_guide/build_pet_guide.py\n"
             "  const TAMING_ITEMS = {\n%s  };\n  // END generated\n" % "".join(lines))
    new, count = re.subn(r"  // BEGIN generated.*?  // END generated\n", lambda m: block,
                         TAMING_JS.read_text(encoding="utf-8"), flags=re.S)
    if count != 1:
        sys.exit("generated block not found in %s" % TAMING_JS)
    TAMING_JS.write_text(new, encoding="utf-8")


def write_auras(content):
    """Map entity -> owner effect of petTraits.js."""
    pairs = [(e, m["aura"]) for m in content["pets"] + content["others"] if "aura" in m
             for e in [m["entity"]] + m.get("also", [])]
    block = ("  // BEGIN generated by tools/pack_tools/pet_guide/build_pet_guide.py\n"
             "  const AURAS = {\n%s  };\n  // END generated\n" % "".join('    "%s": "%s",\n' % p for p in pairs))
    new, count = re.subn(r"  // BEGIN generated.*?  // END generated\n", lambda m: block,
                         TRAITS_JS.read_text(encoding="utf-8"), flags=re.S)
    if count != 1:
        sys.exit("generated block not found in %s" % TRAITS_JS)
    TRAITS_JS.write_text(new, encoding="utf-8")
    return len(pairs)


def write_taming(content):
    """Redomesticate taming definitions (any Mob becomes tameable with the item) for the mobs with
    no taming of their own. Each definition points to an entity tag with optional entries, so an id
    that a mod stops registering never breaks the datapack registry (and the world load)."""
    defs = ROOT / "kubejs/data/society/redomesticate/taming"
    tags = ROOT / "kubejs/data/society/tags/entity_type/tameable"
    for folder in (defs, tags):
        folder.mkdir(parents=True, exist_ok=True)
        for old in folder.glob("*.json"):
            old.unlink()
    boxed = {e for m in content["pets"] + content["others"] for e in [m["entity"]] + m.get("also", [])}
    seen = set()
    for group, data in content["taming"].items():
        dup = seen & set(data["entities"])
        if dup:
            sys.exit("entity in two taming groups: %s" % sorted(dup))
        seen |= set(data["entities"])
        missing = [e for e in data["entities"] if e not in boxed]
        if missing:
            sys.exit("taming entity without a guide box: %s" % missing)
        tag = {"replace": False, "values": [{"id": e, "required": False} for e in data["entities"]]}
        (tags / (group + ".json")).write_text(json.dumps(tag, indent=2) + "\n", encoding="utf-8")
        definition = {"entities": "#society:tameable/" + group, "items": data["items"]}
        (defs / (group + ".json")).write_text(json.dumps(definition, indent=2) + "\n", encoding="utf-8")
    return len(content["taming"]), len(seen)


def write_petting(content):
    """Tag #society:tame_by_petting (farm animals, dogs, cats and small critters: one petting tames
    them, kubejs/startup_scripts/petTaming.js) and the overrides that turn off the Redomesticate
    built-in item taming of those mobs. Mounts and big animals stay out and keep their own taming."""
    tags = ROOT / "kubejs/data/society/tags/entity_type"
    builtin = ROOT / "kubejs/data/redomesticate/redomesticate/taming"
    petting = content["tame_by_petting"]
    boxed = {e for m in content["pets"] + content["others"] for e in [m["entity"]] + m.get("also", [])}
    missing = [e for e in petting if e not in boxed]
    if missing:
        sys.exit("petting entity without a guide box: %s" % missing)
    by_item = {e for data in content["taming"].values() for e in data["entities"]} & set(petting)
    if by_item:
        sys.exit("petting entity also in a taming group: %s" % sorted(by_item))
    if len(set(petting)) != len(petting):
        sys.exit("duplicated petting entity")
    tags.mkdir(parents=True, exist_ok=True)
    tag = {"replace": False, "values": [{"id": e, "required": False} for e in petting]}
    (tags / "tame_by_petting.json").write_text(json.dumps(tag, indent=2) + "\n", encoding="utf-8")
    (tags / "no_taming.json").write_text(json.dumps({"replace": False, "values": []}, indent=2) + "\n", encoding="utf-8")
    builtin.mkdir(parents=True, exist_ok=True)
    for old in builtin.glob("*.json"):
        old.unlink()
    off = []
    for name, data in REDOMESTICATE_BUILTIN.items():
        if data["entity"] not in petting:
            continue
        definition = {"entities": "#society:no_taming", "items": data["items"], "chance": 0.33}
        (builtin / (name + ".json")).write_text(json.dumps(definition, indent=2) + "\n", encoding="utf-8")
        off.append(name)
    return len(petting), off


def write_commands(content):
    """Tag #redomesticate:command_whitelist: the Redomesticate trinary commands (an empty-hand click
    of the owner, not sneaking, cycles follow, stay and wander) for every tameable mob of the guide.
    "command_exclude" keeps out the mobs whose empty-hand click is something else: mounts (riding a
    saddled pig, strider, elephant...), the allay and the Fauna and Orchestra musicians (taking back
    the instrument). Horses are skipped by the mod anyway (AbstractHorse)."""
    tags = ROOT / "kubejs/data/redomesticate/tags/entity_type"
    boxed = [e for m in content["pets"] + content["others"] for e in [m["entity"]] + m.get("also", [])]
    exclude = set(content["command_exclude"])
    unknown = sorted(exclude - set(boxed))
    if unknown:
        sys.exit("command_exclude entity without a guide box: %s" % unknown)
    tameable = set(content["tame_by_petting"]) | {e for d in content["taming"].values() for e in d["entities"]}
    tameable |= set(boxed)
    ids = sorted(tameable - exclude)
    tags.mkdir(parents=True, exist_ok=True)
    tag = {"replace": False, "values": [{"id": e, "required": False} for e in ids]}
    (tags / "command_whitelist.json").write_text(json.dumps(tag, indent=2) + "\n", encoding="utf-8")
    # Same exclusion for the pack's pet wheel (petModeWheel.js): a TamableAnimal mount or musician
    # outside the whitelist must keep its empty-hand click (riding, taking back the instrument).
    own = ROOT / "kubejs/data/society/tags/entity_type"
    own.mkdir(parents=True, exist_ok=True)
    excl = {"replace": False, "values": [{"id": e, "required": False} for e in sorted(exclude)]}
    (own / "pet_mode_exclude.json").write_text(json.dumps(excl, indent=2) + "\n", encoding="utf-8")
    return len(ids)


def set_order():
    changed = []
    for index, name in [*enumerate(TUTORIAL), *enumerate(GUIDES)]:
        path = QUESTS / "chapters" / (name + ".snbt")
        if not path.exists():
            continue
        text = path.read_text(encoding="utf-8")
        new = re.sub(r"^\torder_index: \d+$", "\torder_index: %d" % index, text, count=1, flags=re.M)
        if new != text:
            path.write_text(new, encoding="utf-8")
            changed.append("%s=%d" % (name, index))
    return changed


def main():
    content = json.loads((HERE / "content.json").read_text(encoding="utf-8"))
    if sys.argv[1:2] == ["--new-ids"]:
        taken = other_ids("")
        for _ in range(int(sys.argv[2])):
            new = "%016X" % random.getrandbits(63)
            print(new if new not in taken else "retry")
        return
    check_ids(content)
    chapter, snbt_lang, loc = build(content)
    name = content["chapter"]["filename"]
    out = QUESTS / "chapters" / (name + ".snbt")
    out.write_text(chapter, encoding="utf-8")
    print("chapter:", out.relative_to(ROOT), "quests:", chapter.count("\n\t\t{\n"))
    print("snbt lang (removed, added):", merge_snbt_lang(QUESTS / "lang/en_us.snbt", snbt_lang, "ftbquests.chapter.%s." % name))
    prefix = "ftbquests.chapter.%s." % name
    print("en_us.json keys:", merge_json_lang(LOCALIZER / "en_us.json", loc["en"], prefix))
    print("pt_br.json keys:", merge_json_lang(LOCALIZER / "pt_br.json", loc["pt"], prefix))
    write_js(content)
    print("taming (definitions, mobs):", write_taming(content))
    write_taming_items(content)
    print("auras (mobs):", write_auras(content))
    print("petting (mobs, built-in item taming off):", write_petting(content))
    print("commands (whitelisted mobs):", write_commands(content))
    print("order changed:", set_order() or "none")


if __name__ == "__main__":
    main()
