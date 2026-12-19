#!/usr/bin/env python3
"""Generate the building-block catalog of the carpenter shop.

Rewrites only the trades this tool owns (trade_id starting with PREFIX) in
kubejs/data/society_trading/shops/carpenter.json; hand-made trades stay untouched.

  python3 -I tools/pack_tools/carpenter_catalog.py           # dry run, prints the summary
  python3 -I tools/pack_tools/carpenter_catalog.py --write   # rewrites the shop file

Two kinds of trade:
- FIXED: raw material, always on sale. Stairs, slabs, bricks, tiles and the Chipped/Rechiseled/Sawmill
  patterns come out of the base block, so they are not sold one by one.
- DAILY: colored finishes, DAILY_ROLLS of them per day (same random_sets mechanism of the furniture).
After running, check with tools/pack_tools/check_shops.py.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SHOP = ROOT / "kubejs/data/society_trading/shops/carpenter.json"
PREFIX = "carpenter_catalog_"
COUNT = 8
DAILY_ROLLS = 6
COINS = {"spur": 1, "bevel": 8, "sprocket": 16, "cog": 64, "crown": 512, "sun": 4096}
NETHER = "entered_nether"
END = "entered_skull_cavern"  # same gate the shop already uses for End stones

COLORS = ["white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green",
          "cyan", "light_blue", "blue", "purple", "magenta", "pink"]

# (price in (coin, count) for COUNT blocks, stage or None, ids)
STONES = [
    (("bevel", 1), None, "minecraft:stone minecraft:andesite minecraft:diorite minecraft:granite minecraft:tuff "
                         "minecraft:calcite minecraft:dripstone_block minecraft:sand minecraft:red_sand"),
    (("sprocket", 1), None, "quark:jasper quark:limestone quark:shale quark:permafrost windswept:arkose "
                            "atmospheric:dolerite atmospheric:ivory_travertine atmospheric:peach_travertine "
                            "atmospheric:persimmon_travertine atmospheric:saffron_travertine "
                            "biomeswevegone:dacite biomeswevegone:white_dacite biomeswevegone:red_rock "
                            "biomeswevegone:rocky_stone youkaishomecoming:darkstone "
                            "atmospheric:arid_sand atmospheric:red_arid_sand biomesoplenty:white_sand "
                            "biomesoplenty:orange_sand biomesoplenty:black_sand biomeswevegone:white_sand "
                            "biomeswevegone:black_sand biomeswevegone:pink_sand biomeswevegone:blue_sand "
                            "biomeswevegone:purple_sand biomeswevegone:windswept_sand"),
    (("cog", 1), None, "create:asurine create:crimsite create:ochrum create:veridium embellishcraft:marble "
                       "embellishcraft:slate embellishcraft:gneiss embellishcraft:jade embellishcraft:larvikite "
                       "embellishcraft:basalt"),
    (("cog", 2), None, "cluttered:raw_marble cluttered:raw_chalcedony cluttered:deep_raw_chalcedony"),
]
MASONRY = [
    (("sprocket", 2), None, "quark:thatch twigs:bamboo_thatch biomeswevegone:cattail_thatch twigs:gravel_bricks "
                            "supplementaries:checker_block atmospheric:arid_glass"),
    (("sprocket", 3), None, "clayworks:terracotta_bricks quark:shingles twigs:silt_shingles "
                            "windswept:pinecone_shingles embellishcraft:terracotta_rooftiles "
                            "embellishcraft:concrete_tiles meadow:ornate_glass_window "
                            "meadow:artisan_glass_window buildersdelight:laboratory_1"),
    (("cog", 1), None, "youkaishomecoming:sikkui youkaishomecoming:brown_sikkui "
                       "youkaishomecoming:light_yellow_sikkui windswept:snow_bricks windswept:packed_ice_bricks "
                       "autumnity:snail_shell_bricks buzzier_bees:honeycomb_bricks cluttered:wicker_block"),
    (("sprocket", 6), None, "createdeco:blue_bricks createdeco:dean_bricks createdeco:dusk_bricks "
                            "createdeco:pearl_bricks createdeco:scarlet_bricks createdeco:umber_bricks "
                            "createdeco:verdant_bricks embellishcraft:old_bricks embellishcraft:dark_bricks "
                            "embellishcraft:weared_bricks"),
    (("cog", 4), None, "quark:framed_glass buildersdelight:industrial_1 create:industrial_iron_block "
                       "create:weathered_iron_block"),
    (("crown", 1), None, "embellishcraft:iron_beam embellishcraft:rusty_plate embellishcraft:dark_metal_floor "
                         "embellishcraft:light_metal_floor railways:riveted_locometal"),
]
GATED = [
    (("cog", 2), NETHER, "biomesoplenty:brimstone"),
    (("crown", 2), END, "quark:duskbound_block"),
]
# Logs follow the sell value of global.logs: price is at least 1.5x what the bin pays for 8 logs.
LOGS = [
    (("bevel", 5), None, "autumnity:maple_log quark:blossom_log biomesoplenty:dead_log biomesoplenty:fir_log "
                         "biomesoplenty:jacaranda_log biomesoplenty:mahogany_log biomesoplenty:maple_log "
                         "biomesoplenty:palm_log biomesoplenty:pine_log biomesoplenty:redwood_log "
                         "biomesoplenty:willow_log biomeswevegone:aspen_log biomeswevegone:baobab_log "
                         "biomeswevegone:cika_log biomeswevegone:cypress_log biomeswevegone:ebony_log "
                         "biomeswevegone:fir_log biomeswevegone:florus_stem biomeswevegone:holly_log "
                         "biomeswevegone:ironwood_log biomeswevegone:jacaranda_log biomeswevegone:mahogany_log "
                         "biomeswevegone:maple_log biomeswevegone:palm_log biomeswevegone:pine_log "
                         "biomeswevegone:rainbow_eucalyptus_log biomeswevegone:redwood_log "
                         "biomeswevegone:sakura_log biomeswevegone:skyris_log biomeswevegone:white_mangrove_log "
                         "biomeswevegone:willow_log biomeswevegone:witch_hazel_log biomeswevegone:zelkova_log "
                         "atmospheric:aspen_log atmospheric:kousa_log atmospheric:laurel_log "
                         "atmospheric:morado_log atmospheric:rosewood_log atmospheric:yucca_log "
                         "windswept:chestnut_log windswept:holly_log windswept:pine_log meadow:pine_log "
                         "vinery:dark_cherry_log"),
    (("sprocket", 3), None, "quark:azalea_log beachparty:palm_log crabbersdelight:palm_log "
                            "cluttered:crabapple_log cluttered:fluorescent_maple_log cluttered:poplar_log "
                            "cluttered:sycamore_log cluttered:willow_log cluttered:blue_mushroom_log "
                            "cluttered:red_mushroom_log"),
    (("sprocket", 6), None, "biomesoplenty:magic_log biomesoplenty:umbran_log biomeswevegone:spirit_log "
                            "biomeswevegone:blue_enchanted_log biomeswevegone:green_enchanted_log "
                            "atmospheric:grimwood_log quark:ancient_log minecraft:pale_oak_log"),
    (("cog", 3), None, "betterarcheology:rotten_log"),
    (("cog", 3), NETHER, "minecraft:crimson_stem minecraft:warped_stem biomesoplenty:hellbark_log"),
    (("cog", 3), END, "biomesoplenty:empyreal_log"),
]
# (price, id template with {c}, values of {c})
DAILY = [
    (("cog", 1), "kaleidoscopic:{c}_rock", COLORS),
    (("cog", 1), "quark:{c}_shingles", COLORS),
    (("cog", 1), "twigs:{c}_silt_shingles", COLORS),
    (("cog", 1), "clayworks:{c}_terracotta_bricks", COLORS),
    (("cog", 1), "windswept:{c}_pinecone_shingles", COLORS),
    (("cog", 1), "embellishcraft:{c}_tiles", COLORS + ["skyblue", "yellow_grey"]),
    (("cog", 2), "oreganized:{c}_crystal_glass", COLORS),
    (("cog", 6), "quark:{c}_corundum", ["red", "orange", "yellow", "green", "blue", "indigo", "violet", "white",
                                        "black"]),
    (("cog", 1), "cluttered:{c}", ["tiles_green", "tiles_pink", "tiles_purple", "tiles_yellow", "tiles_kitchen",
                                   "tiles_iridescent", "subway_tiles_green", "subway_tiles_pink",
                                   "subway_tiles_purple", "subway_tiles_yellow", "x_tile_blue", "x_tile_gray",
                                   "x_tile_terracotta"]),
]


def trade(item, price, stage):
    coin, count = price
    entry = {
        "offer": {"id": item, "count": COUNT},
        "request": {"id": f"numismatics:{coin}", "count": count},
        "numismatics_cost": COINS[coin] * count,
    }
    if stage:
        entry["stage_required"] = stage
        entry["unlock_description"] = f"jei.society_trading.{stage}"
    entry["trade_id"] = PREFIX + item.replace(":", "_").replace("/", "_")
    return entry


def expand(table):
    return [trade(item, price, stage) for price, stage, ids in table for item in ids.split()]


def index_of(trades, item):
    for i, entry in enumerate(trades):
        if entry["offer"]["id"] == item:
            return i
    raise SystemExit(f"anchor trade {item} not found in {SHOP}")


def main():
    raw = SHOP.read_text(encoding="utf-8")
    shop = json.loads(raw)
    owned = lambda entry: entry.get("trade_id", "").startswith(PREFIX)
    trades = [t for t in shop["trades"] if not owned(t)]
    sold = {t["offer"]["id"] for t in trades}

    # Shop order: raw stone, masonry, locked stones, logs, saplings.
    for anchor, table in (("minecraft:prismarine", STONES + MASONRY), ("minecraft:oak_sapling", GATED + LOGS)):
        block = expand(table)
        at = index_of(trades, anchor)
        trades[at:at] = block
    repeated = sorted(sold & {t["offer"]["id"] for t in trades if owned(t)})
    if repeated:
        raise SystemExit(f"already sold: {repeated}")
    shop["trades"] = trades

    daily = [trade(template.format(c=c), price, None) for price, template, values in DAILY for c in values]
    sets = [s for s in shop["random_sets"] if not all(owned(t) for t in s["trades"])]
    sets.append({"random_style": "per_day", "rolled_count": DAILY_ROLLS, "trades": daily})
    shop["random_sets"] = sets

    fixed = sum(owned(t) for t in trades)
    print(f"fixed trades: {len(trades)} ({fixed} from this tool); daily pool: {len(daily)}, {DAILY_ROLLS} per day")
    if "--write" in sys.argv[1:]:
        text = json.dumps(shop, ensure_ascii=False, indent=2) + "\n"
        # The shop files keep the name on one line.
        text = re.sub(r'"name": \{\s+("translate": "[^"]+")\s+\}', r'"name": {\1}', text, count=1)
        SHOP.write_text(text, encoding="utf-8")
        print(f"wrote {SHOP.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
