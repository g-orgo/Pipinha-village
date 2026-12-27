#!/usr/bin/env python3
"""Writes the profession contact shops (stage-gated).

Shops: grocer, bait_shop, farm_coop, feed_store, vintner, forge_supplies,
expedition_supplies. Each one is gated by
its profession stage and is run by the partner of that profession (global.professionPartners
in townLines.js), as a menu apart from the partner's own shop: on the phone and when talking
to them (gen_profession_dialogs.py). The shop ids are internal and stay as they are.

Pricing: sellable goods use cost = ceil(1.5 * sell_value * count), where
sell_value is the final one (sell_values.js, needs node). Items with a FIXED price
use that price, so FIXED is only for goods the shipping bin does not buy. The coin
request is never worth less than the cost (coin_request in shop_prices.py).

An item that a general shop also sells costs at most (1 - CONTACT_DISCOUNT) of the
cheapest unit price there, never below its best sale value, and asks for the same
second item. A machine no general shop sells is FIXED at 1.5 times its recipe or more.

Run from the instance root. Order matters: run this generator first, then
mercantil_discounts.py, because the generator rewrites the base shop files and
mercantil_discounts.py adds the discounted copies on top of them:
  python3 tools/pack_tools/profession_contacts.py [--ids]
  python3 tools/pack_tools/mercantil_discounts.py
--ids prints the trade_id lists to paste into GROUPS in mercantil_discounts.py.
Idempotent: the shop files are rebuilt from scratch on every run.
"""
import argparse
import json
import math
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from shop_prices import SellValues, coin_request, coin_value

SHOPS = Path("kubejs/data/society_trading/shops")
CONTACT_DISCOUNT = 0.25
# custom_model_data of the society:villager item of each partner, shown in JEI/EMI.
VILLAGER_MODELS = {"blacksmith": 2, "carpenter": 3, "fisher": 4, "shepherd": 7, "trader": 8}
SEASONS = {
    "Sp": ["early_spring", "mid_spring", "late_spring"],
    "Su": ["early_summer", "mid_summer", "late_summer"],
    "Au": ["early_autumn", "mid_autumn", "late_autumn"],
    "Wi": ["early_winter", "mid_winter", "late_winter"],
}
# Entry: (item, count, season code or None for all year, fixed cost or None for value-priced).
ALL = None
SHOP_SPECS = {
    "grocer": {
        "name": "shop.society_trading.grocer",
        "npc": "trader",
        "stage": "profession_cook",
        "entries": [
            ("minecraft:egg", 8, ALL, None), ("society:milk", 4, ALL, None),
            ("kaleidoscope_cookery:flour", 4, ALL, None), ("kaleidoscope_cookery:rice", 8, ALL, None),
            ("farm_and_charm:butter", 2, ALL, None),
            ("minecraft:beef", 2, ALL, None), ("minecraft:porkchop", 2, ALL, None),
            ("minecraft:chicken", 2, ALL, None), ("minecraft:mutton", 2, ALL, None),
            ("minecraft:cod", 2, ALL, None),
            ("kaleidoscope_cookery:tomato", 4, "SpSuAu", None),
            ("veggiesdelight:turnip", 4, "Sp", None), ("farm_and_charm:strawberry", 4, "Sp", None),
            ("farm_and_charm:onion", 4, "Sp", None), ("veggiesdelight:cauliflower", 4, "Sp", None),
            ("kaleidoscope_cookery:lettuce", 4, "Sp", None), ("minecraft:carrot", 4, "SpAu", None),
            ("minecraft:potato", 4, "Sp", None), ("veggiesdelight:garlic", 4, "Sp", None),
            ("vintagedelight:cucumber", 4, "Sp", None), ("society:blueberry", 4, "Su", None),
            ("minecraft:wheat", 4, "SuAu", None), ("veggiesdelight:bellpepper", 4, "Su", None),
            ("minecraft:melon_slice", 8, "Su", None), ("culturaldelights:corn_cob", 4, "SuAu", None),
            ("farm_and_charm:oat", 4, "Su", None), ("society:eggplant", 4, "Au", None),
            ("society:cranberry", 4, "Au", None), ("farm_and_charm:barley", 8, "AuWi", None),
            ("minecraft:beetroot", 4, "Au", None), ("minecraft:pumpkin", 1, "Au", None),
            ("farmersdelight:cabbage", 2, "AuWi", None), ("veggiesdelight:sweet_potato", 4, "Au", None),
            ("snowyspirit:ginger", 4, "Wi", None),
            ("minecraft:sugar", 16, ALL, None), ("meadow:alpine_salt", 8, ALL, None),
            ("minecraft:glass_bottle", 8, ALL, None), ("bakery:jar", 8, ALL, None),
            ("farmersdelight:cooking_pot", 1, ALL, 640), ("kaleidoscope_cookery:pot", 1, ALL, 704),
            ("kaleidoscope_cookery:stockpot", 1, ALL, 512),
            ("solonion:lunchbag", 1, ALL, None), ("solonion:lunchbox", 1, ALL, None),
        ],
    },
    "bait_shop": {
        "name": "shop.society_trading.bait_shop",
        "npc": "fisher",
        "stage": "profession_fisher",
        "entries": [
            ("aquaculture:worm", 16, ALL, 256), ("aquaculture:minnow", 4, ALL, None),
            ("aquaculture:leech", 1, ALL, None), ("crabbersdelight:crab_trap_bait", 16, ALL, 96),
            ("aquaculture:fishing_line", 4, ALL, 64),
            ("minecraft:fishing_rod", 1, ALL, None), ("crabbersdelight:crab_trap", 1, ALL, None),
            ("aquaculture:worm_farm", 1, ALL, None), ("aquaculture:tackle_box", 1, ALL, None),
            ("society:fish_radar", 1, ALL, None), ("society:fish_pond", 1, ALL, None),
            ("society:fish_smoker", 1, ALL, None),
        ],
    },
    "farm_coop": {
        "name": "shop.society_trading.farm_coop",
        "npc": "shepherd",
        "stage": "profession_farmer",
        "entries": [
            ("sunrisegardening:weak_fertilizer", 8, ALL, 512),
            ("sunrisegardening:low_quality_fertilizer", 8, ALL, 512),
            ("sunrisegardening:hydrating_fertilizer", 8, ALL, 256),
            ("sunrisegardening:strong_fertilizer", 1, ALL, 192),
            ("sunrisegardening:deluxe_hydrating_fertilizer", 1, ALL, 512),
            ("minecraft:bone_meal", 16, ALL, None),
            ("society:preserves_jar", 1, ALL, 768), ("society:seed_maker", 1, ALL, 4608),
            ("society:dehydrator", 1, ALL, None), ("farm_and_charm:pitchfork", 1, ALL, None),
            ("create:mechanical_harvester", 1, ALL, None),
        ],
    },
    "feed_store": {
        "name": "shop.society_trading.feed_store",
        "npc": "shepherd",
        "stage": "profession_rancher",
        "entries": [
            ("society:animal_feed", 16, ALL, 256), ("society:animal_feed", 64, ALL, 1024),
            ("minecraft:hay_block", 1, ALL, None), ("minecraft:wheat", 16, ALL, None),
            ("kaleidoscope_cookery:millstone", 1, ALL, 96),
            ("society:milk_pail", 1, ALL, None), ("society:magic_shears", 1, ALL, None),
            ("society:miracle_potion", 1, ALL, None), ("society:mood_scanner", 1, ALL, None),
            ("society:feeding_trough", 1, ALL, None), ("society:loom", 1, ALL, 192),
            ("society:cheese_press", 1, ALL, 512), ("society:mayonnaise_machine", 1, ALL, 896),
        ],
    },
    "vintner": {
        "name": "shop.society_trading.vintner",
        "npc": "carpenter",
        "stage": "profession_winemaker",
        "entries": [
            # 160: with Haggle, the Wandering Winemaker sells these two for 192 in coins.
            ("vinery:red_grape_seeds", 1, "SpAu", 160), ("vinery:white_grape_seeds", 1, "SpAu", 160),
            ("vinery:savanna_grape_seeds_red", 1, "SpSu", 512),
            ("vinery:savanna_grape_seeds_white", 1, "SpSu", 512),
            ("vinery:jungle_grape_seeds_red", 1, "Su", 512),
            ("vinery:jungle_grape_seeds_white", 1, "Su", 512),
            ("vinery:taiga_grape_seeds_red", 1, "Wi", 512),
            ("vinery:taiga_grape_seeds_white", 1, "Wi", 512),
            ("vinery:red_grape", 8, "SpAu", None), ("vinery:white_grape", 8, "SpAu", None),
            ("vinery:savanna_grapes_red", 8, "SpSu", None), ("vinery:savanna_grapes_white", 8, "SpSu", None),
            ("vinery:jungle_grapes_red", 8, "Su", None), ("vinery:jungle_grapes_white", 8, "Su", None),
            ("vinery:taiga_grapes_red", 8, "Wi", None), ("vinery:taiga_grapes_white", 8, "Wi", None),
            ("society:wine_keg", 1, ALL, 2560),
            ("society:aging_cask", 1, ALL, 8192),
        ],
    },
    "forge_supplies": {
        "name": "shop.society_trading.forge_supplies",
        "npc": "blacksmith",
        "stage": "profession_blacksmith",
        "entries": [
            # Metals are FIXED at Aiden's own price, so only the contact discount applies. At 1.5 times the sell
            # value, ingots pressed into blocks would sell for more than they cost.
            ("minecraft:coal", 16, ALL, 256), ("minecraft:copper_ingot", 16, ALL, 256),
            ("minecraft:iron_ingot", 8, ALL, 512), ("create:zinc_ingot", 8, ALL, 1024),
            ("minecraft:gold_ingot", 4, ALL, 1024), ("minecraft:redstone", 16, ALL, 256),
            ("society:geode_buster", 16, ALL, 256),
            ("society:iron_upgrade_smithing_template", 1, ALL, 512),
            ("society:gold_upgrade_smithing_template", 1, ALL, 4096),
            ("society:diamond_upgrade_smithing_template", 1, ALL, 8192),
            ("minecraft:smithing_table", 1, ALL, 256), ("minecraft:blast_furnace", 1, ALL, 512),
            ("minecraft:anvil", 1, ALL, 2048),
        ],
    },
    "expedition_supplies": {
        "name": "shop.society_trading.expedition_supplies",
        "npc": "fisher",
        "stage": "profession_scavenger",
        "entries": [
            ("minecraft:torch", 32, ALL, 64), ("minecraft:lantern", 4, ALL, 128),
            ("minecraft:ladder", 16, ALL, 64), ("supplementaries:rope", 16, ALL, 64),
            ("minecraft:lead", 1, ALL, 64), ("minecraft:map", 1, ALL, 64),
            ("minecraft:compass", 1, ALL, 256), ("minecraft:spyglass", 1, ALL, 128),
            ("minecraft:brush", 1, ALL, 64), ("minecraft:bundle", 1, ALL, 16),
            ("minecraft:name_tag", 1, ALL, 256), ("sophisticatedbackpacks:backpack", 1, ALL, 1024),
        ],
    },
}


def seasons_for(code):
    return [s for pair in re.findall(r"..", code) for s in SEASONS[pair]]


def general_trades():
    """Cheapest coin trade of each item in the shops open to every player."""
    best = {}
    for path in SHOPS.glob("*.json"):
        if path.stem in SHOP_SPECS:
            continue
        for trade in json.loads(path.read_text(encoding="utf-8"))["trades"]:
            offer = trade["offer"]
            if "_mercantil_" in trade.get("trade_id", "") or offer.get("components"):
                continue
            prices = [p for p in (trade.get("numismatics_cost"), coin_value([trade["request"]])) if p]
            if not prices:
                continue
            unit = min(prices) / offer.get("count", 1)
            if offer["id"] not in best or unit < best[offer["id"]][0]:
                best[offer["id"]] = (unit, trade)
    return best


def old_trades(shop_id):
    path = SHOPS / f"{shop_id}.json"
    if not path.exists():
        return {}
    return {t["trade_id"]: t for t in json.loads(path.read_text(encoding="utf-8"))["trades"]}


def build_trades(shop_id, entries, values, general):
    trades = []
    old = old_trades(shop_id)
    for item, count, code, fixed in entries:
        trade_id = f"{shop_id}_{item.split(':', 1)[1]}_x{count}"
        prices = [fixed] if fixed is not None else [values.price(item, count)] if values.base(item) else []
        extra = None
        if item in general:
            unit, source = general[item]
            prices.append(math.ceil(unit * count * (1 - CONTACT_DISCOUNT)))
            extra = source.get("second_request")
            if extra and count != 1:
                sys.exit(f"{item} asks for a second item, sell it one at a time")
        if not prices:
            sys.exit(f"missing price for {item}")
        cost = max(min(prices), values.best_resale(item, count))
        trade = {"offer": {"id": item, "count": count}}
        # Coins already in the file stay while the price is the same.
        same = old.get(trade_id, {}).get("numismatics_cost") == cost
        trade["request"] = old[trade_id]["request"] if same else coin_request(cost)
        if extra:
            trade["second_request"] = extra
        trade["numismatics_cost"] = cost
        if code is not None:
            trade["seasons_required"] = seasons_for(code)
        trade["trade_id"] = trade_id
        trades.append(trade)
    ids = [t["trade_id"] for t in trades]
    if len(ids) != len(set(ids)):
        sys.exit(f"duplicate trade_id in {shop_id}")
    return trades


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--ids", action="store_true", help="print trade_id lists for GROUPS")
    args = parser.parse_args()

    values = SellValues()
    general = general_trades()
    for shop_id, spec in SHOP_SPECS.items():
        trades = build_trades(shop_id, spec["entries"], values, general)
        shop = {
            "shop_id": shop_id,
            "name": {"translate": spec["name"]},
            "texture": f"dialog:textures/portraits/{spec['npc']}",
            "jei_catalyst": {
                "id": "society:villager",
                "components": {
                    "minecraft:custom_data": {"type": spec["npc"]},
                    "minecraft:custom_model_data": VILLAGER_MODELS[spec["npc"]],
                },
            },
            "stage_required": spec["stage"],
            "selector_weight": -94,
            "trades": trades,
        }
        path = SHOPS / f"{shop_id}.json"
        path.write_text(json.dumps(shop, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"{shop_id}: {len(trades)} trades")
        if args.ids:
            print("  " + ", ".join(f'"{t["trade_id"]}"' for t in trades))


if __name__ == "__main__":
    main()
