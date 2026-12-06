#!/usr/bin/env python3
"""Split the Bountiful pools by profession (run once from the instance root).

The board decrees follow the player's profession (updateBountyBoard.js):
farmer -> farming, rancher -> husbandry, fisher -> fishing,
winemaker -> vinicultura, cook -> cooking; no profession -> current season.

This script keeps each profession pool on theme:
- farming_objs_shipping keeps only crops and fruit;
- its animal products go to husbandry_objs, together with the mayonnaise,
  cheese, merino wool and truffle oil entries of artisan_objs;
- its crustaceans go to fishing_objs (its fish are already there);
- its dish, tea and coffee entries go to cooking_objs;
- the drinks of artisan_objs (wine, beer, whiskey, cider, mead) form
  vinicultura_objs;
- the "fish up anything" criteria leaves farming_objs (fishing_obj_catch
  already has it and is attached to the fishing decree).
artisan_objs is left as is. Running it twice changes nothing.
"""
import json
from pathlib import Path

POOLS = Path("kubejs/data/bountiful/bounty_pools/society")

HUSBANDRY_SHIPPING = {
    "society:milk", "society:sheep_milk", "society:large_milk",
    "society:large_sheep_milk", "society:fine_wool", "society:truffle",
}
FISHING_SHIPPING = {
    "crabbersdelight:clawster", "crabbersdelight:clam",
    "crabbersdelight:shrimp", "crabbersdelight:crab",
}
COOKING_SHIPPING = {
    "#society:dish", "herbalbrews:rooibos_tea", "herbalbrews:hibiscus_tea",
    "herbalbrews:lavender_tea", "herbalbrews:yerba_mate_tea",
    "farmersrespite:coffee", "herbalbrews:milk_coffee",
    "herbalbrews:green_tea", "herbalbrews:black_tea",
    "kaleidoscope_cookery:oolong", "society:espresso",
}
HUSBANDRY_ARTISAN_MARKERS = ("mayonnaise", "cheese", "merino_wool", "truffle_oil")
NON_DRINK_ARTISAN = {
    "society:battery", "society:canvas", "society:oak_resin",
    "society:maple_syrup", "society:mystic_syrup", "society:pine_tar",
    "society:sap", "society:rubber", "society:oil", "society:coconut_oil",
    "botania:mana_string", "botania:manaweave_cloth",
}


def load(name):
    path = POOLS / f"{name}.json"
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"content": {}}


def save(name, data):
    path = POOLS / f"{name}.json"
    indent = "\t" if path.exists() and path.read_text(encoding="utf-8").startswith("{\n\t") else 2
    path.write_text(json.dumps(data, indent=indent, ensure_ascii=False) + "\n", encoding="utf-8")


def renamed(prefix, key):
    return prefix + "_" + key.split("_", 1)[1] if "_" in key else f"{prefix}_{key}"


def main():
    shipping = load("farming_objs_shipping")
    artisan = load("artisan_objs")
    farming = load("farming_objs")
    fishing = load("fishing_objs")
    cooking = load("cooking_objs")
    husbandry = load("husbandry_objs")
    vinicultura = load("vinicultura_objs")

    kept = {}
    for key, entry in shipping["content"].items():
        item = str(entry["content"])
        if item in HUSBANDRY_SHIPPING:
            husbandry["content"].setdefault(renamed("husbandry", key), entry)
        elif item in FISHING_SHIPPING:
            fishing["content"].setdefault(renamed("fishing", key), entry)
        elif item in COOKING_SHIPPING:
            cooking["content"].setdefault(renamed("cooking", key), entry)
        elif item in {str(e["content"]) for e in fishing["content"].values()}:
            continue  # the fishing pool already asks for this fish
        else:
            kept[key] = entry
    shipping["content"] = kept

    for key, entry in artisan["content"].items():
        item = str(entry["content"])
        if any(marker in item for marker in HUSBANDRY_ARTISAN_MARKERS):
            husbandry["content"].setdefault(renamed("husbandry", key), entry)
        elif item not in NON_DRINK_ARTISAN:
            vinicultura["content"].setdefault(renamed("vinicultura", key), entry)

    farming["content"].pop("obj_catch_anything", None)

    save("farming_objs_shipping", shipping)
    save("farming_objs", farming)
    save("fishing_objs", fishing)
    save("cooking_objs", cooking)
    save("husbandry_objs", husbandry)
    save("vinicultura_objs", vinicultura)
    for name, data in (("farming_objs_shipping", shipping), ("husbandry_objs", husbandry),
                       ("vinicultura_objs", vinicultura), ("fishing_objs", fishing),
                       ("cooking_objs", cooking), ("farming_objs", farming)):
        print(f"{name}: {len(data['content'])} entries")


if __name__ == "__main__":
    main()
