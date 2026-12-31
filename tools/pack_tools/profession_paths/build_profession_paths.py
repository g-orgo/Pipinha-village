#!/usr/bin/env python3
"""One shared trunk plus one quest tree per profession in chapters II, III and IV.

Run from the instance root: python3 -I tools/pack_tools/profession_paths/build_profession_paths.py
then quest_snacks.py, gen_quest_voices.py and check_profession_paths.py. Idempotent.
paths.json holds the split and the new quests; quests it does not list are trunk (required from everyone).
layout.json holds the position of every branch quest, next to the trunk quest it needs. no_lines hides the lines a gate
sends out, or the lines any other quest receives, where they would cross the chapter.
"""
import json
import re
from pathlib import Path

HERE = Path(__file__).parent
QUESTS = Path("config/ftbquests/quests")
LOC = "kubejs/assets/ftbquestlocalizer/lang/%s.json"
SPEC, TEXT, LAYOUT = (json.loads((HERE / n).read_text(encoding="utf-8")) for n in ("paths.json", "path_texts.json", "layout.json"))
PROFS = SPEC["professions"]
OWN = re.compile(r"6B0[234]0[1-8]0{8}")
START_LOCK = """679F77E46148B5D1 77E2AE3656E32182 34FCF481CDFD3380 459BA5CC983CFAB9 287FFC7E15278504 28029230D7FD63D6
7D1394F6356086D0 23C02B36014CC450 382DC5EBB8C7C19E 3E08F21BA8F69499 318022FDED8803BD 2F61A7C4D90B3E58
5A3C91E07D264BF8 0056C1BBCA79C58A""".split()
COGS = {"2": 1, "3": 2, "4": 4}


def nid(ch, n, nn):
    return "6B0%s0%s00000000%s" % (ch, n, nn)


def field(block, name, value):
    """Sets (or removes, with None) a top-level field, keeping the alphabetical order of the file."""
    pat = re.compile(r"^\t\t\t%s: (?:\[\n(?:\t\t\t\t.*\n)*\t\t\t\]|.*)\n" % name, re.M)
    block = pat.sub("", block, count=1)
    if value is None:
        return block
    new = "\t\t\t%s: %s\n" % (name, value)
    for m in re.finditer(r"^\t\t\t([a-z_]+): ", block, re.M):
        if m[1] > name:
            return block[:m.start()] + new + block[m.start():]
    return block[:block.rindex("\t\t}")] + new + "\t\t}\n"


def dep_list(ids):
    return '["%s"]' % ids[0] if len(ids) == 1 else "[\n%s\t\t\t]" % "".join('\t\t\t\t"%s"\n' % i for i in ids)


def deps_of(block):
    m = re.search(r"^\t\t\tdependencies: \[(.*?)\]", block, re.M | re.S)
    return re.findall(r'"([0-9A-F]{16})"', m[1]) if m else []


def read(path):
    text = path.read_text(encoding="utf-8")
    head, rest = text.split("\tquests: [\n", 1)
    blocks = {re.search(r'^\t\t\tid: "(\w+)"', b, re.M)[1]: b for b in re.findall(r"^\t\t\{\n.*?^\t\t\}\n", rest, re.M | re.S)}
    return head, {i: b for i, b in blocks.items() if not OWN.match(i)}


def place(block, spot):
    return field(field(block, "x", "%sd" % float(spot[0])), "y", "%sd" % float(spot[1]))


def new_quest(qid, task, rewards, **fields):
    block = '\t\t{\n\t\t\tid: "%s"\n%s\t\t\ttasks: [{\n%s\t\t\t}]\n\t\t}\n' % (qid, rewards, task)
    for name, value in fields.items():
        block = field(block, name, value)
    return block


def stage_task(qid, stage):
    return '\t\t\t\tid: "6C%s"\n\t\t\t\tstage: "%s"\n\t\t\t\ttype: "gamestage"\n' % (qid[2:], stage)


def coins(qid, count):
    many = "\t\t\t\tcount: %d\n" % count if count > 1 else ""
    return '\t\t\trewards: [{\n%s\t\t\t\tid: "6D%s"\n\t\t\t\titem: { count: 1, id: "numismatics:cog" }\n\t\t\t\ttype: "item"\n\t\t\t}]\n' % (many, qid[2:])


def icon(item):
    return '{\n\t\t\t\tid: "%s"\n\t\t\t}' % item


def leaves(ids, deps):
    used = {d for i in ids for d in deps[i]}
    return [i for i in ids if i not in used]


def main():
    lang, desc, gates = {"en_us": {}, "pt_br": {}}, {}, []
    files = {ch: QUESTS / "chapters" / (c["file"] + ".snbt") for ch, c in SPEC["chapters"].items()}
    data = {ch: read(p) for ch, p in files.items()}
    for ch, c in SPEC["chapters"].items():
        for short, src in c.get("moved_in", {}).items():
            for i in [i for i in data[src][1] if i.startswith(short)]:
                data[ch][1][i] = data[src][1].pop(i)
    old = {i: b for _, blocks in data.values() for i, b in blocks.items()}
    old_deps = {i: [d for d in deps_of(b) if d not in START_LOCK and not OWN.match(d)] for i, b in old.items()}
    where, chapter = {}, {i: ch for ch, (_, blocks) in data.items() for i in blocks}

    def full(short, ch):
        found = [i for i in data[ch][1] if i.startswith(short)]
        assert len(found) == 1, (short, ch, found)
        return found[0]
    for ch, c in SPEC["chapters"].items():
        where.update({full(s, ch): p for p, shorts in c["branches"].items() for s in shorts})
    optional = {ch: {full(s, ch) for s in c.get("optional", [])} for ch, c in SPEC["chapters"].items()}

    def remap(i, own, seen=()):
        out = []
        for d in old_deps[i]:
            if d not in old or where.get(d) in (None, own):
                out.append(d)
            else:
                out += remap(d, own)
        return list(dict.fromkeys(out))
    for ch, c in SPEC["chapters"].items():
        head, blocks = data[ch]
        lock = START_LOCK if ch == "2" else [nid(int(ch) - 1, 8, "04")]
        prefix = "ftbquests.chapter.%s.quest" % c["file"]

        def say(qid, title=None, task=None, lines=(["-"], ["-"])):
            for k, code in enumerate(lang):
                loc = lang[code]
                if title:
                    loc["%s%s.title" % (prefix, qid)] = title[k]
                if task:
                    loc["%s%s.task.%d.title" % (prefix, qid, int("6C" + qid[2:], 16))] = task[k]
                for n, line in enumerate(lines[k]):
                    loc["%s%s.description%d" % (prefix, qid, n + 1)] = line.replace("%", "%%")
            refs = ['"{%s%s.description%d}"' % (prefix, qid, n + 1) for n in range(len(lines[0]))]
            desc["quest.%s.quest_desc" % qid] = "[\n\t\t%s\n\t]" % '\n\t\t""\n\t\t'.join(refs)
            if title:
                desc["quest.%s.title" % qid] = '"{%s%s.title}"' % (prefix, qid)
            if task:
                key = "%s%s.task.%d.title" % (prefix, qid, int("6C" + qid[2:], 16))
                desc["task.6C%s.title" % qid[2:]] = '"{%s}"' % key
        trunk = [i for i in blocks if i not in where and i not in optional[ch]]
        for i in trunk + sorted(optional[ch]):
            blocks[i] = field(blocks[i], "dependencies", dep_list(remap(i, None) or lock))
            if i in optional[ch]:
                blocks[i] = field(blocks[i], "optional", "true")
        trunk_deps = {i: deps_of(blocks[i]) for i in trunk}
        spots, closers = LAYOUT[ch], []
        for short, spot in spots["trunk"].items():
            if short not in ("end", "hub"):
                blocks[full(short, ch)] = place(blocks[full(short, ch)], spot)
        for prof, p in PROFS.items():
            gate, closer = nid(ch, p["n"], "01"), nid(ch, p["n"], "02")
            ids = [full(s, ch) for s in c["branches"][prof]]
            deps = {gate: []}
            for i in ids:
                got = remap(i, prof)
                own = [d for d in got if d in ids]
                if "min_required_dependencies" in blocks[i]:
                    got = own or got
                    if len(got) == 1:
                        blocks[i] = field(blocks[i], "min_required_dependencies", None)
                    assert "min_required_dependencies" not in blocks[i] or own, i
                deps[i] = got if own else [gate] + got
                outside = [d for d in deps[i] if d not in ids and d != gate]
                blocks[i] = field(blocks[i], "hide_until_deps_visible", "true" if outside else None)
                blocks[i] = field(field(blocks[i], "invisible", None), "dependencies", dep_list(deps[i]))
            for q in c["new"].get(prof, []):
                i = nid(ch, p["n"], q["nn"])
                ids.append(i)
                deps[i] = [nid(ch, p["n"], a) if len(a) == 2 else full(a, ch) for a in q.get("after", [])] or [gate]
                item = '{ count: 1, id: "%s" }' % q["item"] if "item" in q else (
                    '{ components: { "ftbfiltersystem:filter": "%s" }, count: 1, id: "ftbfiltersystem:smart_filter" }' % q["filter"])
                count = "\t\t\t\tcount: %dL\n" % q["count"] if q.get("count", 1) > 1 else ""
                task = '%s\t\t\t\tid: "6C%s"\n\t\t\t\titem: %s\n\t\t\t\ttype: "item"\n' % (count, i[2:], item)
                blocks[i] = new_quest(i, task, coins(i, COGS[ch]), dependencies=dep_list(deps[i]),
                                      icon=icon(q["icon"]) if "icon" in q else None)
                say(i, q.get("title"), q.get("task"))
            ends = leaves(ids, deps)
            look = {"icon": icon(p["icon"]), "shape": '"octagon"', "size": "1.5d"}
            blocks[gate] = new_quest(gate, stage_task(gate, "profession_" + prof), "", dependencies=dep_list(lock), invisible="true", **look)
            blocks[closer] = new_quest(closer, stage_task(closer, "profession_" + prof), coins(closer, 2 * COGS[ch]), dependencies=dep_list(ends), **look)
            say(gate, p["title"], p["title"])
            say(closer, TEXT["done_title"][prof], p["title"])
            for qid, key in ((gate, "gate"), (closer, "done")):
                gates.append("= %s %s\n%s | %s\n" % (qid, p["npc"], *TEXT[key][prof]))
            closers.append(closer)
            names = {i: "gate" if i == gate else "done" if i == closer else i[-2:] if OWN.match(i) else i[:4] for i in [gate, *ids, closer]}
            assert set(names.values()) == set(spots[prof]), (ch, prof, set(names.values()) ^ set(spots[prof]))
            for i, name in names.items():
                hidden = "true" if "%s %s" % (prof, name) in spots["no_lines"] else None
                blocks[i] = field(blocks[i], "hide_dependent_lines" if i == gate else "hide_dependency_lines", hidden)
                blocks[i] = place(blocks[i], spots[prof][name])
        hub, end = nid(ch, 8, "03"), nid(ch, 8, "04")
        look = {"icon": icon("minecraft:writable_book"), "hide_dependency_lines": "true"}
        blocks[hub] = new_quest(hub, stage_task(hub, "profession_chosen"), "", dependencies=dep_list(closers),
                                dependency_requirement='"one_completed"', invisible="true", **look)
        blocks[end] = new_quest(end, stage_task(end, "profession_chosen"), coins(end, 4 * COGS[ch]),
                                dependencies=dep_list([hub] + leaves(trunk, trunk_deps)), shape='"gear"', size="2.0d", **look)
        blocks[hub], blocks[end] = place(blocks[hub], spots["trunk"]["hub"]), place(blocks[end], spots["trunk"]["end"])
        say(hub, SPEC_HUB, c["end_title"], TEXT["end"][ch])
        say(end, c["end_title"], c["end_title"], TEXT["end"][ch])
        files[ch].write_text(head + "\tquests: [\n" + "".join(blocks.values()) + "\t]\n}\n", encoding="utf-8")
    write_texts(lang, desc)
    Path("tools/pack_tools/quest_voices/profession_gates.txt").write_text("\n".join(gates), encoding="utf-8")


def write_texts(lang, desc):
    ours = re.compile(r"^\t(?:quest|task)\.6[BC]0[234]0[1-8]0{8}\w\w\.\w+: (?:\[\n(?:\t\t.*\n)*\t\]|.*)\n", re.M)
    path = QUESTS / "lang/en_us.snbt"
    text = ours.sub("", path.read_text(encoding="utf-8")).rstrip()
    assert text.endswith("\n}")
    path.write_text(text[:-1] + "".join("\t%s: %s\n" % kv for kv in sorted(desc.items())) + "}\n", encoding="utf-8")
    for code, entries in lang.items():
        path = Path(LOC % code)
        raw = path.read_text(encoding="utf-8")
        kept = {k: v for k, v in json.loads(raw).items() if not re.search(r"\.quest6B0[234]0[1-8]0{8}", k)}
        path.write_text(json.dumps({**kept, **entries}, ensure_ascii=False, indent=2) + ("\n" if raw.endswith("\n") else ""), encoding="utf-8")


SPEC_HUB = ["Path Complete", "Caminho Completo"]

if __name__ == "__main__":
    main()
