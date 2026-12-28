#!/usr/bin/env python3
"""Light validator for the NPC shops: run it after touching shops, selectors, dialogs or mods.

  python3 -I tools/pack_tools/check_shops.py            # errors and warnings, exit code 1 on errors
  python3 -I tools/pack_tools/check_shops.py --weak     # also lists ids whose registration is only presumed

It does not open the game. An item counts as registered when a loot table, recipe or tag of an installed
jar cites it and the last session (logs/latest.log) did not complain about it; a model or blockstate alone
is only weak evidence, and a lang key is none (see "shop_unknown_item" in docs/context/erros-comuns.md).

No offer, discounted copies included, may cost less than the best sale of its item: final value after the
rebalance, season bonus and best skill multiplier (shop_prices.py, needs node). Barters compare plain values.
"""
import collections
import io
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from shop_prices import SellValues, coin_value

ROOT = Path(__file__).resolve().parents[2]
KJS = ROOT / "kubejs"
SHOPS = KJS / "data/society_trading/shops"
SELECTORS = KJS / "data/society_trading/selectors"
DIALOGS = KJS / "data/dialog/dialogs"
CLIENT_JAR = ROOT.parents[1] / "Install/versions/1.21.1/1.21.1.jar"
VANILLA_PROFESSIONS = {"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher",
                       "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith"}
ID_RE = re.compile(r'"#?([a-z0-9_.-]+:[a-z0-9_/.-]+)"')
UNKNOWN_RE = re.compile(r"Unknown registry key in minecraft:(?:item|block): '([^']+)'")
# A client refuses a shop over 2 MB of NBT and leaves the world (Placebo sends each shop whole); 10% of slack.
MAX_NBT = 2097152 * 9 // 10
errors, warnings = [], []


def scan_jars():
    strong, weak, textures, professions, mods = set(), set(), set(), set(VANILLA_PROFESSIONS), set()

    def scan(jar):
        for name in jar.namelist():
            if name.startswith("META-INF/jarjar/") and name.endswith(".jar"):
                with zipfile.ZipFile(io.BytesIO(jar.read(name))) as inner:
                    scan(inner)
                continue
            parts = name.split("/")
            if len(parts) < 4:
                continue
            if parts[0] == "assets":
                mods.add(parts[1])
                if name.endswith(".png"):
                    textures.add(f"{parts[1]}:{'/'.join(parts[2:])[:-4]}")
                    if name.startswith(f"assets/{parts[1]}/textures/entity/villager/profession/"):
                        professions.add(parts[-1][:-4])
                elif name.endswith(".json") and parts[2] == "blockstates":
                    weak.add(f"{parts[1]}:{'/'.join(parts[3:])[:-5]}")
                elif name.endswith(".json") and parts[2:4] == ["models", "item"]:
                    weak.add(f"{parts[1]}:{'/'.join(parts[4:])[:-5]}")
            elif parts[0] == "data" and name.endswith(".json") and (
                    parts[2] in ("loot_table", "recipe") or parts[2:4] == ["tags", "item"]):
                strong.update(ID_RE.findall(jar.read(name).decode("utf-8", "ignore")))

    for path in [*sorted((ROOT / "mods").glob("*.jar")), CLIENT_JAR]:
        with zipfile.ZipFile(path) as jar:
            scan(jar)
    # The pack's own datapack (converted recipes, loot tables and item tags) proves ids too.
    for path in (KJS / "data").glob("*/**/*.json"):
        parts = path.relative_to(KJS / "data").parts
        if len(parts) > 2 and (parts[1] in ("loot_table", "recipe") or parts[1:3] == ("tags", "item")):
            strong.update(ID_RE.findall(path.read_text(encoding="utf-8", errors="ignore")))
    return strong, weak, textures, professions, mods


def load(folder):
    out = {}
    for path in sorted(folder.glob("*.json")):
        try:
            out[path.stem] = json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as exc:
            errors.append(f"{path.relative_to(ROOT)}: invalid JSON ({exc})")
    return out


def trades_of(shop):
    yield from shop.get("trades", [])
    for group in shop.get("random_sets", []):
        yield from group["trades"]


def nbt_size(node):
    """What NbtAccounter charges for the value when a client reads the shop sent by the server."""
    if isinstance(node, dict):
        return 48 + sum(64 + 2 * len(key) + nbt_size(value) for key, value in node.items())
    if isinstance(node, list):
        return 36 + 4 * len(node) + sum(map(nbt_size, node))
    return 36 + 2 * len(node) if isinstance(node, str) else 16


def check_dialogs(shops, selectors):
    ids = set()
    for path in DIALOGS.rglob("*.json"):
        try:
            dialog = json.loads(path.read_text(encoding="utf-8"))
        except json.JSONDecodeError as exc:
            errors.append(f"{path.relative_to(ROOT)}: invalid JSON ({exc})")
            continue
        ids.add(dialog["id"])
        entries = {e["id"] for e in dialog["entries"]}
        # SVDialog 1.6 reads "commands" and silently ignores any other key, so the shop never opens.
        for part in [p for e in dialog["entries"] for p in [e, *(e.get("options") or [])]]:
            if "command" in part:
                errors.append(f"dialog {dialog['id']}: key 'command' is ignored by SVDialog 1.6, use 'commands'")
        if "_chatter_" in dialog["id"] and not dialog["id"].startswith(("wise_oak_", "gnome_")):
            last = [e for e in dialog["entries"] if e.get("text")][-1]
            if not last.get("commands") and not any(o.get("commands") for o in last.get("options") or []):
                errors.append(f"dialog {dialog['id']}: daily chatter ends without opening a shop")
        for entry in dialog["entries"]:
            commands = [(c, False) for c in entry.get("commands") or []]
            for option in entry.get("options") or []:
                commands += [(c, True) for c in option.get("commands") or []]
                if option.get("target") not in entries:
                    errors.append(f"dialog {dialog['id']}: option target {option.get('target')} does not exist")
            for command, is_option in commands:
                words = command.split()
                if words[0] in ("openshop", "openselector"):
                    known = shops if words[0] == "openshop" else selectors
                    if is_option:
                        errors.append(f"dialog {dialog['id']}: an option must use dialogshop, not {words[0]}")
                elif words[0] == "dialogshop":
                    known = shops if words[1] == "shop" else selectors
                else:
                    continue
                if words[-1] not in known:
                    errors.append(f"dialog {dialog['id']}: '{command}' opens something that does not exist")
    source = (KJS / "server_scripts/npcs/npcInteraction.js").read_text(encoding="utf-8")
    table = re.findall(r"^\s*(\w+): \{ chatterLengths: \[([^\]]+)\], giftResponseLengths: \{([^}]+)\}", source, re.M)
    if not table:
        errors.append("npcInteraction.js: dialogLengths table not found")
    for npc, chatter, gifts in table:
        wanted = [f"{npc}_intro"]
        for heart, count in enumerate(chatter.split(",")):
            wanted += [f"{npc}_chatter_friendship{heart}_{i}" for i in range(int(float(count)))]
        for gift, count in re.findall(r"(\w+): ([\d.]+)", gifts):
            wanted += [f"{npc}_gift_{gift}_{i}" for i in range(int(float(count)))]
        errors.extend(f"npcInteraction.js: dialog {w} does not exist" for w in wanted if w not in ids)
        if npc not in shops:
            errors.append(f"npcInteraction.js: NPC {npc} has no shop")


def main():
    strong, weak, textures, professions, mods = scan_jars()
    log_path = ROOT / "logs/latest.log"
    log = log_path.read_text(encoding="utf-8", errors="ignore") if log_path.exists() else ""
    unknown = set(UNKNOWN_RE.findall(log))
    startup = "\n".join(p.read_text(encoding="utf-8") for p in (KJS / "startup_scripts").rglob("*.js"))
    removed = set(re.findall(r'["\']([a-z0-9_.-]+:[a-z0-9_/.-]+)["\']',
                             (KJS / "startup_scripts/globalRemovedItems.js").read_text(encoding="utf-8")))
    try:
        values = SellValues()
    except (OSError, RuntimeError, ValueError) as exc:
        values = None
        errors.append(f"sell values not read, resale profit not checked: {exc}")
    textures |= {f"{p.relative_to(KJS / 'assets').parts[0]}:"
                 f"{'/'.join(p.relative_to(KJS / 'assets').parts[1:])[:-4]}"
                 for p in (KJS / "assets").rglob("*.png")}
    weak |= {f"{p.relative_to(KJS / 'assets').parts[0]}:{p.stem}"
             for p in (KJS / "assets").glob("*/models/item/*.json")}
    # KubeJS items created from a template: `society:${type}_wallpaper` and the like.
    templates = [re.compile("[a-z0-9_]+".join(re.escape(part) for part in re.split(r"\$\{[^}]*\}", text)))
                 for text in set(re.findall(r"`(society:[^`]*\$\{[^`]*)`", startup))]
    shops, selectors = load(SHOPS), load(SELECTORS)
    presumed, seen, by_profession = set(), {}, collections.defaultdict(list)
    cheap = collections.defaultdict(list)

    def item(where, stack, what):
        item_id = stack.get("id")
        if item_id in unknown:
            errors.append(f"{where}: {what} {item_id} is not registered (logs/latest.log)")
        elif item_id in strong:
            pass
        elif item_id in weak or item_id.split(":")[1] in startup or any(t.fullmatch(item_id) for t in templates):
            presumed.add(item_id)
        else:
            errors.append(f"{where}: {what} {item_id} not found in any installed mod")
        for key in ("custom_name", "item_name"):
            text = stack.get("components", {}).get(f"minecraft:{key}")
            if text is not None and not isinstance(text, str):
                errors.append(f"{where}: {what} {item_id} has {key} as an object, it must be a JSON string")

    for stem, shop in shops.items():
        if shop.get("shop_id") != stem:
            errors.append(f"{stem}: shop_id {shop.get('shop_id')} differs from the file name used by openshop")
        if not isinstance(shop.get("name"), dict):
            errors.append(f"{stem}: name must be an object ({{\"translate\": ...}})")
        if nbt_size(shop) > MAX_NBT:
            errors.append(f"{stem}: {nbt_size(shop) // 1024} KB of NBT, over the {MAX_NBT // 1024} KB a client can read")
        if shop.get("texture") not in textures:
            errors.append(f"{stem}: texture {shop.get('texture')} does not exist")
        if shop.get("villager_profession"):
            by_profession[shop["villager_profession"]].append(stem)
        if shop.get("entity") and shop["entity"].split(":")[0] not in mods:
            warnings.append(f"{stem}: entity {shop['entity']} belongs to a mod that is not installed")
        for offer in trades_of(shop):
            where = offer.get("trade_id") or f"{stem} {offer['offer'].get('id')}"
            if offer.get("trade_id"):
                if offer["trade_id"] in seen:
                    errors.append(f"trade_id {offer['trade_id']} repeated in {seen[offer['trade_id']]} and {stem}")
                seen[offer["trade_id"]] = stem
            item(where, offer["offer"], "offer")
            requests = [offer[k] for k in ("request", "second_request") if k in offer]
            for request in requests:
                item(where, request, "request")
                if request.get("count", 1) > 64:
                    errors.append(f"{where}: asks for {request['count']} of {request['id']}, over one stack")
            if offer["offer"].get("id") in removed:
                (errors if stem == "carpenter" else warnings).append(f"{where}: sells an item the pack removed or hides")
            cost, coins = offer.get("numismatics_cost"), coin_value(requests)
            if cost and coins and not 0.5 < cost / coins < 2:
                errors.append(f"{where}: coins are worth {coins} but numismatics_cost is {cost}")
            if values is None:
                continue
            sold, count = offer["offer"].get("id"), offer["offer"].get("count", 1)
            if coins is None:
                paid = sum(coin_value([r]) or values.base(r["id"], r.get("count", 1)) for r in requests)
                resale = values.base(sold, count)
            else:
                paid, resale = min(cost or coins, coins), values.best_resale(sold, count)
            if resale > paid:
                cheap[stem].append(f"{where} {paid}->{resale}")

    for name, selector in selectors.items():
        errors.extend(f"selector {name}: shop {s} does not exist" for s in selector["shop_ids"] if s not in shops)
    for profession, owners in by_profession.items():
        if profession not in professions:
            errors.append(f"{owners}: villager profession {profession} does not exist in the installed mods")
        if len(owners) > 1:
            errors.append(f"profession {profession} is shared by {owners}: only one of them ever opens")
    check_dialogs(shops, selectors)
    for stem, offers in cheap.items():
        errors.append(f"{stem}: {len(offers)} offers cost less than the best sale value: {', '.join(offers[:4])}")

    registered = re.findall(r"Registered (\d+) shops", log)
    active = sum(1 for s in shops.values() if not s.get("neoforge:conditions"))
    if registered and int(registered[-1]) < active:
        errors.append(f"last session registered {registered[-1]} shops, expected at least {active}")

    if "--weak" in sys.argv[1:]:
        print("presumed ids:", " ".join(sorted(presumed)))
    for line in warnings:
        print("WARN ", line)
    for line in errors:
        print("ERROR", line)
    print(f"{len(shops)} shops, {len(seen)} trades, {len(presumed)} ids only presumed, "
          f"{len(warnings)} warnings, {len(errors)} errors")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
