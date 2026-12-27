#!/usr/bin/env python3
"""Generates the weekly demand products of the professions system.

Output (idempotent, safe to run any number of times):
  kubejs/data/bountiful/bounty_pools/society/demand_<trade>_<n>.json    one single-item pool per product
  kubejs/data/bountiful/bounty_decrees/society/demand_<trade>_<n>.json  one decree per product
  kubejs/startup_scripts/professions/demand.js                          generated WEEKLY_DEMAND block only

Run: python3 tools/pack_tools/gen_weekly_demand.py
Sell values come from `node tools/pack_tools/sell_values.js`, so the run needs node.
"""
import glob
import json
import os
import re
import subprocess
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
POOLS = os.path.join(ROOT, "kubejs/data/bountiful/bounty_pools/society")
DECREES = os.path.join(ROOT, "kubejs/data/bountiful/bounty_decrees/society")
SHOPS = os.path.join(ROOT, "kubejs/data/society_trading/shops")
REMOVED_SRC = os.path.join(ROOT, "kubejs/startup_scripts/globalRemovedItems.js")
DEMAND_JS = os.path.join(ROOT, "kubejs/startup_scripts/professions/demand.js")

# trade id -> source objectives pool (existing Bountiful pool file, without .json)
SOURCES = {
    "farmer": "farming_objs_shipping",
    "rancher": "husbandry_objs",
    "fisher": "fishing_objs",
    "winemaker": "vinicultura_objs",
    "cook": "cooking_objs",
    "blacksmith": "smithing_objs",
    "scavenger": "scavenger_objs",
}
PRODUCTS_PER_TRADE = 8
BEGIN = "// BEGIN GENERATED WEEKLY_DEMAND (tools/pack_tools/gen_weekly_demand.py)"
END = "// END GENERATED WEEKLY_DEMAND"


def load_sell_values():
    # The node script prints {"trades": {id: [value, attribute]}, ...} as JSON on stdout.
    out = subprocess.run(
        ["node", os.path.join(ROOT, "tools/pack_tools/sell_values.js")],
        cwd=ROOT, capture_output=True, text=True, check=True,
    ).stdout
    return json.loads(out)["trades"]


def load_removed_and_hidden():
    # Reads only the literal arrays of global.removedItems and global.hiddenItems.
    text = open(REMOVED_SRC, encoding="utf8").read()
    found = set()
    for name in ("removedItems", "hiddenItems"):
        match = re.search(r"global\.%s\s*=\s*\[(.*?)\n\];" % name, text, re.S)
        if match:
            body = re.sub(r"//[^\n]*", "", match.group(1))
            found.update(re.findall(r'"([^"]+)"', body))
    return found


def load_shop_offers():
    offered = set()
    for path in glob.glob(os.path.join(SHOPS, "*.json")):
        with open(path, encoding="utf8") as handle:
            for trade in json.load(handle).get("trades", []):
                # villager_catalog.py already leaves the demand products out of its offers.
                if "_full_" in trade["trade_id"]:
                    continue
                offered.add(trade["offer"]["id"])
    return offered


def pool_item_entries(pool_name):
    with open(os.path.join(POOLS, pool_name + ".json"), encoding="utf8") as handle:
        content = json.load(handle)["content"]
    return {key: entry for key, entry in content.items() if entry.get("type") == "minecraft:item"}


def pick_spaced(sorted_ids, count):
    # Evenly spaced indexes over the value-sorted list, first and last included.
    if len(sorted_ids) <= count:
        return list(sorted_ids)
    last = len(sorted_ids) - 1
    return [sorted_ids[round(i * last / (count - 1))] for i in range(count)]


# Trades whose source pool has too few goods of the trade, or odd ones (turtles, skewers): fixed list,
# cheapest first. Values, shops and removed items are still checked.
FIXED_PRODUCTS = {
    "farmer": [
        "society:pickled_carrot", "society:pickled_bellpepper", "society:pickled_eggplant",
        "society:pickled_cauliflower", "society:melon_preserves", "society:onion_preserves",
        "society:strawberry_preserves", "society:pumpkin_preserves",
    ],
    "fisher": [
        "aquaculture:carp", "aquaculture:pink_salmon", "aquaculture:gar", "aquaculture:boulti",
        "aquaculture:tuna", "unusualfishmod:raw_triple_twirl_pleco", "aquaculture:capitaine",
        "aquaculture:pacific_halibut",
    ],
    "blacksmith": [
        "minecraft:copper_block", "minecraft:iron_block", "create:zinc_block", "create:brass_block",
        "minecraft:gold_block", "mapperbase:steel_block", "etcetera:bismuth_block", "oreganized:electrum_block",
    ],
    "scavenger": [
        "betterarcheology:artifact_shards", "minecraft:nautilus_shell", "minecraft:skull_pottery_sherd",
        "betterarcheology:vase", "minecraft:plenty_pottery_sherd", "minecraft:totem_of_undying",
        "minecraft:goat_horn", "betterarcheology:unidentified_artifact",
    ],
}


def fixed_products(trade, values, removed, offered):
    result = []
    for item in FIXED_PRODUCTS[trade]:
        if item not in values or item in removed or item in offered:
            raise SystemExit("%s: %s is not sellable, is removed or is sold by a shop" % (trade, item))
        value = values[item][0]
        low = max(1, round(200 / value))
        entry = {
            "type": "minecraft:item",
            "rarity": "COMMON",
            "content": item,
            "amount": {"min": low, "max": max(low + 1, round(800 / value))},
            "unitWorth": value,
        }
        result.append((item, "fixed:" + trade, "fixed_" + item.replace(":", "_"), entry))
    return result


def select_products(candidates, values):
    # candidates: list of (item id, source key). Returns the chosen list of (item id, source key).
    ordered = sorted(candidates, key=lambda c: (values[c[0]][0], c[0]))
    total = len(ordered)
    trim = int(total * 0.2)
    trimmed = ordered[trim: total - trim] if total - 2 * trim >= PRODUCTS_PER_TRADE else ordered
    chosen = pick_spaced(trimmed, PRODUCTS_PER_TRADE)
    return chosen


def build():
    values = load_sell_values()
    removed = load_removed_and_hidden()
    offered = load_shop_offers()
    report = []
    plan = {}
    for trade, pool_name in SOURCES.items():
        if trade in FIXED_PRODUCTS:
            plan[trade] = fixed_products(trade, values, removed, offered)
            continue
        entries = pool_item_entries(pool_name)
        candidates = []
        for key, entry in entries.items():
            item = entry["content"]
            if item not in values or item in removed or item in offered:
                continue
            candidates.append((item, key))
        chosen = select_products(candidates, values)
        products = [(item, pool_name, key, entries[key]) for item, key in chosen]
        if len(products) < PRODUCTS_PER_TRADE:
            products += complete_from_category(trade, products, entries, values, removed, offered)
        if len(products) < PRODUCTS_PER_TRADE:
            report.append("%s: only %d products" % (trade, len(products)))
        plan[trade] = products
    return plan, report, values


def complete_from_category(trade, products, entries, values, removed, offered):
    # Fills a short trade with sellable items of the same attribute (crop, meat, gem, ...) from global.trades.
    # Their objective amount and unitWorth come from the source pool entry with the closest value.
    attributes = [values[item][1] for item, _p, _k, _e in products] or [values[e["content"]][1] for e in entries.values() if e["content"] in values]
    attribute = max(set(attributes), key=attributes.count)
    taken = {item for item, _p, _k, _e in products}
    pool_entries = [e for e in entries.values() if e["content"] in values]
    extra = []
    pool_items = {e["content"] for e in pool_entries}
    for item, (value, attr) in values.items():
        if attr != attribute or item in taken or item in pool_items or item in removed or item in offered:
            continue
        extra.append((item, value))
    extra.sort(key=lambda pair: (pair[1], pair[0]))
    missing = PRODUCTS_PER_TRADE - len(products)
    trim = int(len(extra) * 0.2)
    trimmed = extra[trim: len(extra) - trim] if len(extra) - 2 * trim >= missing else extra
    picked = pick_spaced(trimmed, missing) if trimmed else []
    result = []
    for item, value in picked:
        neighbour = min(pool_entries, key=lambda e: abs(values[e["content"]][0] - value)) if pool_entries else None
        entry = {
            "type": "minecraft:item",
            "rarity": "COMMON",
            "content": item,
            "amount": dict(neighbour["amount"]) if neighbour else {"min": 1, "max": 4},
            "unitWorth": value,
        }
        result.append((item, "completed:" + trade, "completed_" + item.replace(":", "_"), entry))
    return result


# Share of the board draws: the normal decree of a trade has from 22 (farming) to 345 (cooking) entries
# and the demand contract competes with them by weight. The cap keeps it from filling the seasonal
# boards (about 17 entries) of players without a profession.
DEMAND_WEIGHT = {"farmer": 4, "rancher": 7, "fisher": 9, "winemaker": 9, "cook": 15,
                 "blacksmith": 9, "scavenger": 9}


def write_json_files(plan):
    for path in glob.glob(os.path.join(POOLS, "demand_*.json")) + glob.glob(os.path.join(DECREES, "demand_*.json")):
        os.remove(path)
    for trade, products in plan.items():
        for index, (item, _pool, _key, entry) in enumerate(products, start=1):
            name = "demand_%s_%d" % (trade, index)
            pool = {"content": {name: dict(entry, weightMult=DEMAND_WEIGHT[trade])}}
            decree = {"objectives": [name], "rewards": ["coin_rews"]}
            with open(os.path.join(POOLS, name + ".json"), "w", encoding="utf8") as handle:
                json.dump(pool, handle, indent=2, ensure_ascii=False)
                handle.write("\n")
            with open(os.path.join(DECREES, name + ".json"), "w", encoding="utf8") as handle:
                json.dump(decree, handle, indent=2, ensure_ascii=False)
                handle.write("\n")


def write_demand_js(plan):
    lines = [BEGIN, "global.WEEKLY_DEMAND = {"]
    for trade in SOURCES:
        items = ", ".join('"%s"' % item for item, _p, _k, _e in plan[trade])
        lines.append('  %s: [%s],' % (trade, items))
    lines.append("};")
    lines.append(END)
    block = "\n".join(lines)
    # Only the block between the markers changes; the functions after it are written by hand.
    with open(DEMAND_JS, encoding="utf8") as handle:
        text = handle.read()
    start, end = text.index(BEGIN), text.index(END) + len(END)
    with open(DEMAND_JS, "w", encoding="utf8") as handle:
        handle.write(text[:start] + block + text[end:])


def main():
    plan, report, values = build()
    write_json_files(plan)
    write_demand_js(plan)
    for trade, products in plan.items():
        print("%s: %s" % (trade, ", ".join("%s=%s" % (item, values[item][0]) for item, _p, _k, _e in products)))
    for line in report:
        print("SHORT " + line)
    return 0


if __name__ == "__main__":
    sys.exit(main())
