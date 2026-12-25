#!/usr/bin/env python3
"""Furniture, decoration and seasonal goods of the shops: the Carpenter's home section and the Shepherd's wardrobe.

  python3 -I tools/pack_tools/home_catalog.py           # dry run, prints the summary
  python3 -I tools/pack_tools/home_catalog.py --write   # rewrites carpenter.json and shepherd.json

Owns only the trades whose trade_id starts with "<shop>_home_"; everything else stays untouched. The goods are in
home_goods.json: "fixed" is always on sale, each "daily" set rolls `rolled` offers a day out of `pool`, and a "seasons"
key keeps the goods on sale in that season only. The pool takes the variants of every good in turns, because a shop
over 2 MB of NBT disconnects whoever joins the world (check_shops.py measures it).
In the ids, {c} runs over the dye colors, {w} over the woods and {n} over 1 to 14; combinations that do not exist are left out.

An id that is not registered makes society_trading drop the whole shop, so an item only goes in with proof: a loot
table or crafting recipe that the game loaded and the last session (logs/latest.log) did not complain about.
Run it again after a mod enters or leaves, then mercantil_discounts.py --check and check_shops.py.
"""
import io
import itertools
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_shops
from shop_prices import coin_request
from villager_catalog import Catalog

ROOT = Path(__file__).resolve().parents[2]
SHOPS = ROOT / "kubejs/data/society_trading/shops"
GOODS = Path(__file__).with_name("home_goods.json")
COLORS = """white light_gray gray black brown red orange yellow lime green cyan light_blue blue purple magenta
    pink""".split()
WOODS = "oak spruce birch jungle acacia dark_oak mangrove cherry bamboo crimson warped".split()
# Clothes with no loot table or plain recipe: the item class of their mod registers them (read on 2026-12-25).
READ_IN_CODE = set("""faunaandorchestra:santa_hat faunaandorchestra:santa_costume faunaandorchestra:baseball_cap
    crabbersdelight:coconut_helmet etcetera:trader_hood""".split())
CONDITIONS = ("neoforge:conditions", "fabric:load_conditions")


def loot_items(node):
    if isinstance(node, dict):
        if node.get("type") in ("minecraft:item", "item") and isinstance(node.get("name"), str):
            yield node["name"]
        for value in node.values():
            yield from loot_items(value)
    elif isinstance(node, list):
        for value in node:
            yield from loot_items(value)


def proven_items():
    """Ids cited by loot tables and vanilla-type recipes that load with no condition."""
    found = set(READ_IN_CODE)

    def read(kind, text):
        try:
            data = json.loads(text)
        except ValueError:
            return
        if not isinstance(data, dict) or any(key in data for key in CONDITIONS):
            return
        if kind == "loot_table":
            found.update(loot_items(data))
        elif str(data.get("type", "")).startswith("minecraft:") and isinstance(data.get("result"), dict):
            found.add(data["result"].get("id"))

    def scan(jar):
        for name in jar.namelist():
            parts = name.split("/")
            if name.startswith("META-INF/jarjar/") and name.endswith(".jar"):
                scan(zipfile.ZipFile(io.BytesIO(jar.read(name))))
            elif len(parts) > 3 and parts[0] == "data" and parts[2] in ("loot_table", "recipe") and name.endswith(".json"):
                read(parts[2], jar.read(name))

    for path in (ROOT / "mods").glob("*.jar"):
        with zipfile.ZipFile(path) as jar:
            scan(jar)
    for path in (ROOT / "kubejs/data").glob("*/loot_table/**/*.json"):
        read("loot_table", path.read_text(encoding="utf-8"))
    return found


def expand(template):
    axes = [(key, values) for key, values in (("c", COLORS), ("w", WOODS), ("n", range(1, 15))) if f"{{{key}}}" in template]
    for combo in itertools.product(*(values for _, values in axes)):
        yield template.format(**dict(zip((key for key, _ in axes), combo)))


def in_turns(rows, size):
    """`size` trades, one of each good at a time, each good starting at a different color or wood."""
    shifted = [good[i % len(good):] + good[:i % len(good)] for i, good in enumerate(rows)]
    turns = itertools.chain.from_iterable(itertools.zip_longest(*shifted))
    return list(itertools.islice((trade for trade in turns if trade), size))


def sub_seasons(group):
    return [f"{part}_{name}" for name in group.get("seasons", []) for part in ("early", "mid", "late")]


def build(shop, data, goods, catalog, proven):
    prefix = f"{shop}_home_"
    owned = lambda trade: trade.get("trade_id", "").startswith(prefix)
    data["trades"] = [t for t in data["trades"] if not owned(t)]
    data["random_sets"] = [s for s in data.get("random_sets", []) if not all(owned(t) for t in s["trades"])]
    used = {t["offer"]["id"] for t in check_shops.trades_of(data)}
    problems = []

    def trades(group):
        """One list of trades per good."""
        for row in group["goods"]:
            cost, count, stage = row["cost"], row.get("count", 1), row.get("stage")
            for template in row["ids"].split():
                items = list(expand(template))
                fresh = [i for i in items if i not in used and i in proven and not catalog.refusal(i)]
                if not fresh:
                    why = "already sold" if any(i in used for i in items) else catalog.refusal(items[0]) or "no proof"
                    problems.append(f"{template} ({why})")
                good = []
                for item in fresh:
                    used.add(item)
                    price = max(cost, catalog.values.price(item, count))
                    trade = {"offer": {"id": item, "count": count}, "request": coin_request(price),
                             "numismatics_cost": price}
                    if stage:
                        trade.update(stage_required=stage, unlock_description=f"jei.society_trading.{stage}")
                    good.append({**trade, "trade_id": prefix + re.sub("[:/]", "_", item)})
                if good:
                    yield good

    for group in goods["fixed"]:
        rows = list(itertools.chain.from_iterable(trades(group)))
        if group.get("seasons"):
            rows = [{**trade, "seasons_required": sub_seasons(group)} for trade in rows]
        data["trades"] += rows
        print(f"{shop}: {group['name']}: {len(rows)} always on sale")
    for group in goods["daily"]:
        rows = in_turns(list(trades(group)), group["pool"])
        if len(rows) < group["rolled"]:
            problems.append(f"{group['name']}: only {len(rows)} goods for {group['rolled']} a day")
        limits = {"seasons_required": sub_seasons(group)} if group.get("seasons") else {}
        data["random_sets"].append({"random_style": "per_day", "rolled_count": group["rolled"], **limits, "trades": rows})
        print(f"{shop}: {group['name']}: {group['rolled']} a day out of {len(rows)}")
    return problems


def main():
    catalog, proven, problems = Catalog(), proven_items(), []
    for shop, goods in json.loads(GOODS.read_text(encoding="utf-8")).items():
        path = SHOPS / f"{shop}.json"
        raw = path.read_text(encoding="utf-8")
        data = json.loads(raw)
        problems += build(shop, data, goods, catalog, proven)
        text = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
        if '"name": {"translate"' in raw:  # some shop files keep the name on one line
            text = re.sub(r'"name": \{\s+("translate": "[^"]+")\s+\}', r'"name": {\1}', text, count=1)
        if "--write" in sys.argv[1:] and not problems:
            path.write_text(text, encoding="utf-8")
    for line in problems:
        print("PROBLEM", line)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
