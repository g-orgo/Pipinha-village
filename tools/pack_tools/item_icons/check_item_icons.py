#!/usr/bin/env python3
"""Checks that every KubeJS item and block item of the pack has a working inventory icon.

KubeJS 2101 ignores `.item((item) => item.modelGenerator(...))` on blocks: the block item model is
always `{"parent": "<ns>:block/<id>"}`. A block model without `display` (earth crystal) then shows
an empty slot. The fix is a static file in kubejs/assets/<ns>/models/item/<id>.json, which loads
above the KubeJS generated assets.

Usage: python3 tools/pack_tools/item_icons/check_item_icons.py [--fix]
  --fix  writes the intended item model for block items whose model KubeJS ignored.
Exit code 1 when an error or a fixable item remains. Does not run the game.
"""
import json, pathlib, subprocess, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[3]
ASSETS = ROOT / "kubejs" / "assets"
VANILLA = ROOT.parents[1] / "Install" / "versions" / "1.21.1" / "1.21.1.jar"
FIX = "--fix" in sys.argv

def split(ref, default_ns="minecraft"):
    ns, _, path = ref.partition(":") if ":" in ref else (default_ns, "", ref)
    return ns, path

# Asset index: "ns/kind/path.ext" -> zip path (jars and vanilla); kubejs/assets is read from disk.
INDEX = {}
for jar in [VANILLA] + sorted((ROOT / "mods").glob("*.jar")):
    try:
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if n.startswith("assets/") and (n.endswith(".json") or n.endswith(".png")):
                    INDEX.setdefault(n[7:], jar)
    except (zipfile.BadZipFile, FileNotFoundError):
        print(f"WARN cannot read {jar.name}")

# Resource packs: the pack's own packs count as part of the pack; a texture that only a
# third-party pack provides is lost when the owner disables that pack.
OWN_PACKS = {"pipinha_overrides.zip", "SocietyCoins.zip"}
PACK_TEX = {}
for zp in sorted((ROOT / "resourcepacks").glob("*.zip*")):
    try:
        with zipfile.ZipFile(zp) as z:
            for n in z.namelist():
                if n.startswith("assets/") and n.endswith(".png"):
                    PACK_TEX.setdefault(n[7:], []).append(zp.name)
    except zipfile.BadZipFile:
        print(f"WARN cannot read {zp.name}")

ZIPS, CACHE = {}, {}

def asset_exists(rel):
    return (ASSETS / rel).is_file() or rel in INDEX

def texture_problem(ref):
    tns, tpath = split(ref)
    rel = f"{tns}/textures/{tpath}.png"
    if asset_exists(rel):
        return None
    packs = PACK_TEX.get(rel, [])
    if any(pk in OWN_PACKS for pk in packs):
        return None
    enabled = [pk for pk in packs if pk.endswith(".zip")]
    if enabled:
        return f"only in resource pack {', '.join(enabled)}: texture {ref}"
    return f"missing texture {ref}" + (f" (only in disabled {', '.join(packs)})" if packs else "")

def read_json(rel):
    f = ASSETS / rel
    if f.is_file():
        return json.loads(f.read_text(encoding="utf-8"))
    if rel in INDEX:
        if rel not in CACHE:
            if INDEX[rel] not in ZIPS:
                ZIPS[INDEX[rel]] = zipfile.ZipFile(INDEX[rel])
            CACHE[rel] = json.loads(ZIPS[INDEX[rel]].read("assets/" + rel))
        return CACHE[rel]
    return None

def read_json_from_jar(rel):
    if rel not in INDEX:
        return {}
    if INDEX[rel] not in ZIPS:
        ZIPS[INDEX[rel]] = zipfile.ZipFile(INDEX[rel])
    return json.loads(ZIPS[INDEX[rel]].read("assets/" + rel))

dump = json.loads(subprocess.run(["node", str(pathlib.Path(__file__).with_name("dump_builders.js")),
                                  str(ROOT / "kubejs" / "startup_scripts")],
                                 capture_output=True, text=True, check=True).stdout)
for f in dump["failed"]:
    print(f"WARN script not evaluated, its registrations are unchecked: {f['file']} ({f['error']})")

def gen_model(g):
    m = {"parent": g["parent"]} if g["parent"] else {}
    if g["textures"]:
        m["textures"] = dict(g["textures"])
    return m

GENERATED = {}   # "ns/models/path.json" -> model built by KubeJS (internal or after_mods)
CHECKS = []      # (item id, intended model or None, kind)
skipped = []     # block kinds whose generated models this script does not reproduce
for b in dump["blocks"]:
    ns, path = split(b["id"])
    key = f"{ns}/models/block/{path}.json"
    if b["kind"] == "cardinal":
        side = b["textures"].get("side", b["baseTexture"] or f"{ns}:block/{path}")
        tex = {"side": side, "front": b["textures"].get("front", f"{ns}:block/{path}_front"),
               "particle": b["textures"].get("particle", side), "top": b["textures"].get("top", side)}
        GENERATED[key] = {"parent": b["parentModel"] or "minecraft:block/orientable", "textures": tex}
        if b["id"] in dump["cardinalParents"]:
            GENERATED[key] = {"parent": dump["cardinalParents"][b["id"]]}
    elif b["kind"] not in (None, "crop"):
        skipped.append(b["id"])
        continue
    elif b["gen"]:
        GENERATED[key] = gen_model(b["gen"])
    elif b["parentModel"]:
        GENERATED[key] = {"parent": b["parentModel"], **({"textures": b["textures"]} if b["textures"] else {})}
    elif b["kind"] is None and b["textures"]:
        GENERATED[key] = {"parent": "minecraft:block/cube", "textures": dict(b["textures"])}
    elif b["kind"] is None:
        GENERATED[key] = {"parent": "minecraft:block/cube_all", "textures": {"all": b["baseTexture"] or f"{ns}:block/{path}"}}
    if b["noItem"] or b["kind"] == "crop":
        continue
    GENERATED[f"{ns}/models/item/{path}.json"] = {"parent": f"{ns}:block/{path}"}
    item = b["item"] or {}
    CHECKS.append((b["id"], gen_model(item["gen"]) if item.get("gen") else None, "block"))
for it in dump["items"]:
    ns, path = split(it["id"])
    if it["gen"]:
        m = gen_model(it["gen"])
    else:
        m = {"parent": it["parentModel"] or "minecraft:item/generated",
             "textures": it["textures"] or {"layer0": it["baseTexture"] or f"{ns}:item/{path}"}}
    GENERATED[f"{ns}/models/item/{path}.json"] = m
    CHECKS.append((it["id"], None, "item"))

def load_model(ref):
    ns, path = split(ref)
    rel = f"{ns}/models/{path}.json"
    if (ASSETS / rel).is_file():
        return read_json(rel)
    return GENERATED.get(rel) or read_json(rel)

def inspect(model):
    """Walks the parent chain like the vanilla model baker. Returns (problems, has_display).
    Only textures the icon really uses are checked: the faces of the nearest model with
    elements, or layerN when the chain ends in builtin/generated."""
    problems, textures, faces, display, seen = [], {}, None, False, set()
    generated, m = False, model
    while m is not None:
        for k, v in (m.get("textures") or {}).items():
            textures.setdefault(k, v)
        if faces is None and m.get("elements"):
            faces = {f.get("texture", "") for el in m["elements"] for f in (el.get("faces") or {}).values()}
        display = display or "display" in m
        parent = m.get("parent")
        if not parent or parent.split(":")[-1].startswith("builtin/") or parent in seen:
            generated = bool(parent and parent.endswith("builtin/generated"))
            display = display or bool(parent and "builtin/" in parent)
            break
        seen.add(parent)
        m = load_model(parent)
        if m is None:
            problems.append(f"missing parent model {parent}")
    used = {f[1:] for f in faces or () if f.startswith("#")}
    if generated:
        used |= {k for k in textures if k.startswith("layer")}
    for name in sorted(used):
        v, hops = textures.get(name), 0
        while v and v.startswith("#") and hops < 8:
            v, hops = textures.get(v[1:]), hops + 1
        if v is None or v.startswith("#"):
            problems.append(f"texture variable #{name} undefined")
            continue
        tp = texture_problem(v)
        if tp:
            problems.append(tp)
    return sorted(set(problems)), display

def flatten(m, hops=0):
    """Follows models that only name a parent, so equivalent chains compare equal."""
    while m and set(m) == {"parent"} and hops < 8:
        nxt = load_model(m["parent"])
        if nxt is None:
            break
        m, hops = nxt, hops + 1
    return m

# Problems that are not regressions of the pack: Blockbench "#missing" faces shipped by mods (same
# in 1.20.1) and parents that Every Compat generates at runtime.
def severity(p):
    if p.startswith("only in resource pack") or p == "texture variable #missing undefined" \
            or p.startswith("missing parent model everycomp:"):
        return "warn"
    return "error"

def is_stub(existing, ns):
    return existing is not None and set(existing) == {"parent"} and str(existing["parent"]).startswith(f"{ns}:block/")

counts = {"error": 0, "fixable": 0, "fixed": 0, "warn": 0, "manual": 0}
for item_id, intended, kind in CHECKS:
    ns, path = split(item_id)
    rel = f"{ns}/models/item/{path}.json"
    effective = load_model(f"{ns}:item/{path}")
    existing = read_json(rel) if (ASSETS / rel).is_file() else None
    # A hand-written item model in kubejs/assets is kept on purpose; it is still inspected below.
    if intended and flatten(effective) != flatten(intended) and (existing is None or is_stub(existing, ns)):
        bad = [p for p in inspect(intended)[0] if severity(p) == "error"]
        if bad:
            counts["manual"] += 1
            print(f"MANUAL {item_id}: intended item model is broken too ({'; '.join(bad)})")
        elif FIX:
            (ASSETS / rel).parent.mkdir(parents=True, exist_ok=True)
            (ASSETS / rel).write_text(json.dumps(intended, indent=2) + "\n", encoding="utf-8")
            counts["fixed"] += 1
            print(f"FIXED {item_id}: wrote kubejs/assets/{rel}")
            effective = intended
        else:
            counts["fixable"] += 1
            print(f"FIXABLE {item_id}: KubeJS ignores the item model, shows {effective.get('parent')}")
    problems, display = inspect(effective)
    for p in problems:
        sev = severity(p)
        counts[sev] += 1
        print(f"{sev.upper()} {item_id}: {p}")
    if kind == "block" and not problems and not display:
        counts["warn"] += 1
        print(f"WARN {item_id}: item model has no display transform, the icon may be empty or tiny")

# Static item models in kubejs/assets that no registration covers (other namespaces, overrides).
covered = {f"{split(i)[0]}/models/item/{split(i)[1]}.json" for i, _, _ in CHECKS}
for f in sorted(ASSETS.glob("*/models/item/**/*.json")):
    rel = f.relative_to(ASSETS).as_posix()
    if rel in covered or rel not in INDEX:
        continue  # registered above, or no mod ships this item (override of a removed item)
    try:
        problems, _ = inspect(json.loads(f.read_text(encoding="utf-8")))
    except json.JSONDecodeError as exc:
        problems = [f"invalid JSON ({exc})"]
    own_problems, _ = inspect(read_json_from_jar(rel))
    for p in problems:
        sev = "warn" if severity(p) == "warn" or p in own_problems else "error"
        counts[sev] += 1
        print(f"{sev.upper()} kubejs/assets/{rel}: {p}" + (" (the mod's own model has it too)" if p in own_problems else ""))

if skipped:
    print(f"INFO not checked (block kind not modelled here): {', '.join(skipped)}")
print(f"checked {len(CHECKS)} registered items; " + ", ".join(f"{k} {v}" for k, v in counts.items()))
sys.exit(1 if counts["error"] or counts["fixable"] else 0)
