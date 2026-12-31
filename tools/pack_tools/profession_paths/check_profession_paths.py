#!/usr/bin/env python3
"""Reads the final quest files and plays chapters II to IV as each profession.

Run from the instance root: python3 -I tools/pack_tools/profession_paths/check_profession_paths.py [OLD_CHAPTERS_DIR]
With OLD_CHAPTERS_DIR it also checks that no old quest lost its tasks or rewards.
Visibility and completion follow Quest.isVisible / checkDependencies of FTB Quests 2101.1.38.
"""
import glob
import json
import math
import re
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1] / "questport"))
from snbt import loads  # noqa: E402

SPEC = json.loads((HERE / "paths.json").read_text(encoding="utf-8"))
CHAPTERS = "config/ftbquests/quests/chapters"
OWN = re.compile(r"6B0([234])0([1-8])0{8}(\w\w)")
errors = []


def load(folder):
    out = {}
    for path in sorted(glob.glob(folder + "/*.snbt")):
        for q in loads(Path(path).read_text(encoding="utf-8"))["quests"]:
            if q["id"] in out:
                errors.append("duplicate id " + q["id"])
            out[q["id"]] = dict(q, file=Path(path).stem)
    return out


def yes(q, name):
    return str(q.get(name)).lower() == "true"


def num(v):
    return float(str(v).rstrip("dL"))


Q = load(CHAPTERS)
DEPS = {i: [d for d in q.get("dependencies", []) if d in Q] for i, q in Q.items()}
for i, q in Q.items():
    for d in q.get("dependencies", []):
        if d not in Q and OWN.match(i):
            errors.append("%s depends on missing %s" % (i, d))
FILES = {c["file"]: ch for ch, c in SPEC["chapters"].items()}
IDS = {ch: [i for i, q in Q.items() if FILES.get(q["file"]) == ch] for ch in "234"}
BRANCH = {i: p for ch, c in SPEC["chapters"].items() for p, s in c["branches"].items() for i in IDS[ch] if i[:4] in s and not OWN.match(i)}
NAMES = {p["n"]: name for name, p in SPEC["professions"].items()}
BRANCH.update({i: NAMES[int(m[2])] for i in Q if (m := OWN.match(i)) and m[2] != "8"})
END = {ch: "6B0%s080000000004" % ch for ch in "234"}


def needs(q, test):
    deps, least = DEPS[q["id"]], int(num(q.get("min_required_dependencies", 0)))
    hits = sum(map(test, deps))
    if least:
        return hits >= least
    return hits > 0 if q.get("dependency_requirement") == "one_completed" else hits == len(deps)


def visible(i, done, memo):
    if i not in memo:
        q, memo[i] = Q[i], False
        if yes(q, "invisible") and i not in done:
            return False
        if not DEPS[i]:
            memo[i] = True
        elif yes(q, "hide_until_deps_complete"):
            memo[i] = needs(q, done.__contains__)
        elif yes(q, "hide_until_deps_visible"):
            memo[i] = needs(q, lambda d: visible(d, done, memo))
        else:
            memo[i] = any(visible(d, done, memo) for d in DEPS[i])
    return memo[i]


def play(profs, skip=None):
    """Everything outside II to IV is taken as done; returns what gets completed and every quest ever seen."""
    inside = {i for ch in "234" for i in IDS[ch]}
    done, seen = set(Q) - inside, set()
    while True:
        memo, new = {}, set()
        for i in inside:
            shown = visible(i, done, memo)
            if shown:
                seen.add(i)
            if i in done or i == skip or not needs(Q[i], done.__contains__):
                continue
            stages = {t["stage"] for t in Q[i]["tasks"] if t["type"] == "gamestage" and str(t["stage"]).startswith("profession_")}
            if stages:
                if all(s == "profession_chosen" or s[11:] in profs for s in stages):
                    new.add(i)
            elif shown:
                new.add(i)
        if not new:
            return done, seen
        done |= new


state = {}


def cycle(i):
    state[i] = 1
    for d in DEPS[i]:
        if state.get(d) == 1:
            errors.append("cycle at %s -> %s" % (i, d))
        elif d not in state:
            cycle(d)
    state[i] = 2


for i in Q:
    if i not in state:
        cycle(i)
for prof in SPEC["professions"]:
    done, seen = play({prof})
    errors += ["%s never ends chapter %s" % (prof, ch) for ch in "234" if END[ch] not in done]
    errors += ["%s sees %s of %s" % (prof, i, BRANCH[i]) for i in sorted(seen) if BRANCH.get(i, prof) != prof]
    line = []
    for ch in "234":
        counted = [i for i in IDS[ch] if BRANCH.get(i, prof) == prof and not yes(Q[i], "optional") and i not in END.values()]
        line.append("%d+%d" % (sum(i not in BRANCH for i in counted) - 1, sum(i in BRANCH for i in counted) - 2))
        for i in counted:
            if i not in done:
                errors.append("%s cannot complete %s" % (prof, i))
            got = play({prof}, skip=i)[0]
            if END[ch] in got:
                errors.append("%s can skip %s in chapter %s" % (prof, i, ch))
        after = play({prof}, skip=END[ch])[0]
        errors += ["%s opens before the end of %s" % (i, ch) for later in "34" if later > ch for i in IDS[later] if i in after]
    print("%-10s shared+own quests in II, III, IV: %s" % (prof, ", ".join(line)))
if play({"farmer", "cook"}, skip=END["2"])[0] & {END["3"]} or END["4"] not in play({"farmer", "cook"})[0]:
    errors.append("two professions break the order")

for ch in "234":
    spots = [(i, num(Q[i]["x"]), num(Q[i]["y"]), num(Q[i].get("size", 1)) or 1) for i in IDS[ch]]
    for k, (a, x, y, s) in enumerate(spots):
        errors += ["%s over %s" % (a, b) for b, x2, y2, s2 in spots[k + 1:] if max(abs(x - x2), abs(y - y2)) < (s + s2) / 2 - 0.01]
    at = {i: (x, y) for i, x, y, _ in spots}
    for i in IDS[ch]:
        for d in [] if yes(Q[i], "hide_dependency_lines") else DEPS[i]:
            if d in at and not yes(Q[d], "hide_dependent_lines") and math.dist(at[i], at[d]) > 7:
                errors.append("line too long: %s to %s" % (d, i))

names = set()
for source in [*glob.glob("mods/*.jar"), *glob.glob("kubejs/assets/*/lang/*.json")]:
    if source.endswith(".jar"):
        with zipfile.ZipFile(source) as jar:
            texts = [jar.read(n).decode("utf-8", "ignore") for n in jar.namelist() if re.match(r"assets/\w+/lang/en_us\.json$", n)]
    else:
        texts = [Path(source).read_text(encoding="utf-8")]
    for text in texts:
        names |= {"%s:%s" % m for m in re.findall(r'"(?:item|block)\.(\w+)\.(\w+)"', text)}
snbt = Path("config/ftbquests/quests/lang/en_us.snbt").read_text(encoding="utf-8")
langs = [json.loads(Path("kubejs/assets/ftbquestlocalizer/lang/%s.json" % c).read_text(encoding="utf-8")) for c in ("en_us", "pt_br")]
for i in filter(OWN.match, Q):
    q = Q[i]
    for item in set(re.findall(r"(?<!_tag\()\b([a-z_]+:[a-z_0-9]+)\b", json.dumps([q["tasks"], q.get("icon")]))):
        if not item.startswith(("minecraft:", "ftbfiltersystem:")) and item not in names:
            errors.append("%s uses unknown item %s" % (i, item))
    entries = re.findall(r"^\t(?:quest\.%s|task\.6C%s)\.\w+: (\[\n(?:\t\t.*\n)*\t\]|.*)\n" % (i, i[2:]), snbt, re.M)
    keys = re.findall(r"\{(ftbquests\.[^}]+)\}", " ".join(entries))
    errors += ["%s without description" % i] if not any("description" in k for k in keys) else []
    errors += ["missing text " + k for k in keys for lang in langs if lang.get(k, "-") == "-"]
if len(sys.argv) > 1:
    now = dict(Q)
    for i, q in load(sys.argv[1]).items():
        if i not in now or any(q.get(k) != now[i].get(k) for k in ("tasks", "rewards", "icon")):
            errors.append("old quest changed: " + i)
print("\n".join(errors[:60]) or "OK: %d quests" % len(Q))
sys.exit(bool(errors))
