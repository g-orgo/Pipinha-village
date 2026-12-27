#!/usr/bin/env python3
"""Mercantil discount trades for the society_trading shops.

For each trade listed in GROUPS, adds one discounted copy per Haggle tier
right after the original (trade_id "<original>_mercantil_<tier>"). The
original trade is never changed, so the Auto Trader keeps offering it.
Visibility (see kubejs/startup_scripts/professions/mercantilGlobals.js):
  stage_required mercantil_<group>_<tier>, stage_removed mercantil_<group>_<tier+1>;
  originals with stage_override <s> get stage_override mercantil_<group>_<tier>_<s>.

A discounted copy never costs less than the best sale of its item (shop_prices.py), so a sellable good
may get less than the full Haggle percentage. Run it again after changing a price or a sell value.

Idempotent: old copies are dropped and rebuilt. Run from the instance root (needs node):
  python3 tools/pack_tools/mercantil_discounts.py [--check]
"""
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from shop_prices import SellValues, coin_value

SHOPS = Path("kubejs/data/society_trading/shops")
# Keep in sync with global.MERCANTIL_DISCOUNTS and MERCANTIL_OVERRIDE_STAGES.
DISCOUNTS = [0.10, 0.15, 0.25]
OVERRIDE_STAGES = {"universal_methods_of_farming"}
# Trades cheaper than this would round to the same price.
MIN_COST = 10
VARIANT_RE = re.compile(r"_mercantil_\d+$")

GROUPS = {
    "farming": {
        "market": [
            "market_flax_seeds", "market_bellpepper_seeds", "market_cranberry_seed",
            "market_lychee_sapling", "market_banana_sapling", "market_peach_sapling",
            "market_dark_cherry_sapling", "market_palm_sapling", "market_apple_tree_sapling",
            "market_rice", "market_cactus", "market_sugar_cane",
            "minecraft:farmer_hydrating_fertilizer_for_sprocket",
            "minecraft:farmer_low_quality_fertilizer_for_cog",
            "minecraft:farmer_weak_fertilizer_for_cog",
            "minecraft:farmer_pitchfork_for_sun", "farmer_dehydrator_for_sun",
        ],
        "farm_coop": [
            "farm_coop_weak_fertilizer_x8", "farm_coop_low_quality_fertilizer_x8",
            "farm_coop_hydrating_fertilizer_x8", "farm_coop_strong_fertilizer_x1",
            "farm_coop_deluxe_hydrating_fertilizer_x1", "farm_coop_bone_meal_x16",
            "farm_coop_preserves_jar_x1", "farm_coop_seed_maker_x1", "farm_coop_dehydrator_x1",
            "farm_coop_pitchfork_x1", "farm_coop_mechanical_harvester_x1",
        ],
    },
    "husbandry": {
        "shepherd": [
            "minecraft:shepherd_animal_feed_for_sprocket", "shepherd_feeding_trough_for_bevel",
            "shepherd_milk_pail_for_cog", "shepherd_magic_shears_for_crown",
            "shepherd_mood_scanner", "shepherd_chicken_spawn_egg_for_crown",
            "shepherd_cow_spawn_egg_for_crown", "shepherd_sheep_spawn_egg_for_crown",
            "shepherd_duck_sack_for_crown", "shepherd_rabbit_spawn_egg_for_sun",
            "shepherd_pig_spawn_egg_for_sun", "shepherd_goat_spawn_egg_for_sun",
        ],
        "feed_store": [
            "feed_store_animal_feed_x16", "feed_store_animal_feed_x64",
            "feed_store_hay_block_x1", "feed_store_wheat_x16",
            "feed_store_millstone_x1", "feed_store_milk_pail_x1",
            "feed_store_magic_shears_x1", "feed_store_mood_scanner_x1", "feed_store_feeding_trough_x1",
            "feed_store_loom_x1", "feed_store_cheese_press_x1", "feed_store_mayonnaise_machine_x1",
        ],
    },
    "breeding": {
        "shepherd": ["shepherd_miracle_potion_for_cog"],
        "feed_store": ["feed_store_miracle_potion_x1"],
    },
    "fishing": {
        "fisher": [
            "fisherman_worm_for_sprocket", "fisherman_fishing_rod_for_crown",
            "fisherman_lava_fishing_rod_rod_for_sun", "fisherman_fish_radar_for_crown",
            "fisherman_fish_pond_for_sun", "fisherman_fish_smoker_for_neptunium_coin",
            "fisherman_light_hook_for_cog_and_sprocket", "fisherman_heavy_hook_for_cog_and_sprocket",
            "fisherman_redstone_hook_for_cog_and_sprocket", "fisherman_gold_hook_for_crown",
            "fisherman_iron_hook_for_cog", "fisherman_diamond_hook_for_crown",
            "fisherman_trap_bobber_for_crown", "fisherman_cork_bobber_for_crown",
            "fisherman_sonar_bobber_for_crown", "fisherman_treasure_bobber_for_sun",
            "fisherman_quality_bobber_for_sun", "fisherman_double_hook_for_crown",
            "fisherman_tackle_box_for_sun", "fisherman_worm_farm_for_crown",
        ],
        "bait_shop": [
            "bait_shop_worm_x16", "bait_shop_minnow_x4", "bait_shop_leech_x1",
            "bait_shop_crab_trap_bait_x16", "bait_shop_fishing_line_x4",
            "bait_shop_fishing_rod_x1", "bait_shop_crab_trap_x1", "bait_shop_worm_farm_x1",
            "bait_shop_tackle_box_x1", "bait_shop_fish_radar_x1", "bait_shop_fish_pond_x1",
            "bait_shop_fish_smoker_x1",
        ],
    },
    "wine": {
        "wandering_winemaker": [
            "wandering_winemaker_red_grape_seeds", "wandering_winemaker_white_grape_seeds",
            "wandering_winemaker_taiga_grape_seeds_red", "wandering_winemaker_taiga_grape_seeds_white",
            "wandering_winemaker_savanna_grape_seeds_red", "wandering_winemaker_savanna_grape_seeds_white",
            "wandering_winemaker_jungle_grape_seeds_red", "wandering_winemaker_jungle_grape_seeds_white",
        ],
        "vintner": [
            "vintner_red_grape_seeds_x1", "vintner_white_grape_seeds_x1",
            "vintner_savanna_grape_seeds_red_x1", "vintner_savanna_grape_seeds_white_x1",
            "vintner_jungle_grape_seeds_red_x1", "vintner_jungle_grape_seeds_white_x1",
            "vintner_taiga_grape_seeds_red_x1", "vintner_taiga_grape_seeds_white_x1",
            "vintner_red_grape_x8", "vintner_white_grape_x8", "vintner_savanna_grapes_red_x8",
            "vintner_savanna_grapes_white_x8", "vintner_jungle_grapes_red_x8",
            "vintner_jungle_grapes_white_x8", "vintner_taiga_grapes_red_x8",
            "vintner_taiga_grapes_white_x8", "vintner_wine_keg_x1", "vintner_aging_cask_x1",
        ],
    },
    "kitchen": {
        "market": [
            "minecraft:farmer_sugar_for_sprocket", "minecraft:farmer_glass_bottle_for_sprocket",
            "meadow:farmer_alpine_salt_for_cog",
        ],
        "barkeeper": [
            "barkeeper_lunchbag_for_cog", "barkeeper_lunchbox_for_sun",
            "barkeeper_golden_lunchbox_for_sun",
        ],
        "grocer": [
            "grocer_egg_x8", "grocer_milk_x4", "grocer_flour_x4", "grocer_rice_x8",
            "grocer_butter_x2", "grocer_beef_x2",
            "grocer_porkchop_x2", "grocer_chicken_x2", "grocer_mutton_x2", "grocer_cod_x2",
            "grocer_tomato_x4", "grocer_turnip_x4", "grocer_strawberry_x4", "grocer_onion_x4",
            "grocer_cauliflower_x4", "grocer_lettuce_x4", "grocer_carrot_x4",
            "grocer_potato_x4", "grocer_garlic_x4", "grocer_cucumber_x4",
            "grocer_blueberry_x4", "grocer_wheat_x4", "grocer_bellpepper_x4",
            "grocer_melon_slice_x8", "grocer_corn_cob_x4", "grocer_oat_x4",
            "grocer_eggplant_x4", "grocer_cranberry_x4", "grocer_barley_x8",
            "grocer_beetroot_x4", "grocer_pumpkin_x1", "grocer_cabbage_x2",
            "grocer_sweet_potato_x4", "grocer_ginger_x4",
            "grocer_sugar_x16", "grocer_alpine_salt_x8", "grocer_glass_bottle_x8", "grocer_jar_x8",
            "grocer_cooking_pot_x1", "grocer_pot_x1", "grocer_stockpot_x1",
            "grocer_lunchbag_x1", "grocer_lunchbox_x1",
        ],
    },
    # Left out: coal, copper and redstone, whose best resale is already close to the price.
    "smithing": {
        "blacksmith": [
            "blacksmith_iron_ingot_for_cog", "blacksmith_zinc_ingot_for_cog", "blacksmith_gold_ingot_for_cog",
            "blacksmith_geode_buster_for_sprocket", "blacksmith_brown_toolbox_for_cog",
            "blacksmith_iron_upgrade_smithing_template_for_sun",
            "blacksmith_gold_upgrade_smithing_template_for_sun",
            "blacksmith_diamond_upgrade_smithing_template_for_sun",
        ],
        "forge_supplies": [
            "forge_supplies_iron_ingot_x8", "forge_supplies_zinc_ingot_x8", "forge_supplies_gold_ingot_x4",
            "forge_supplies_geode_buster_x16", "forge_supplies_iron_upgrade_smithing_template_x1",
            "forge_supplies_gold_upgrade_smithing_template_x1",
            "forge_supplies_diamond_upgrade_smithing_template_x1", "forge_supplies_smithing_table_x1",
            "forge_supplies_blast_furnace_x1", "forge_supplies_anvil_x1",
        ],
    },
    "scavenging": {
        "expedition_supplies": [
            "expedition_supplies_torch_x32", "expedition_supplies_lantern_x4", "expedition_supplies_ladder_x16",
            "expedition_supplies_rope_x16", "expedition_supplies_lead_x1", "expedition_supplies_map_x1",
            "expedition_supplies_compass_x1", "expedition_supplies_spyglass_x1", "expedition_supplies_brush_x1",
            "expedition_supplies_bundle_x1", "expedition_supplies_name_tag_x1", "expedition_supplies_backpack_x1",
        ],
    },
}
BLOCKING_KEYS = ("stage_required", "stage_removed", "limit")


def stacks(trade):
    return [trade[key] for key in ("request", "second_request") if key in trade]


def keep_discounted_coins(copy, old, full_price, floor):
    """A copy whose coins were also discounted by hand keeps them while they still match its account price."""
    coins = coin_value(stacks(old)) if old else None
    if coins is None or not floor <= coins < full_price or abs(coins - copy["numismatics_cost"]) > copy["numismatics_cost"] * 0.1:
        return
    for key in ("request", "second_request"):
        copy.pop(key, None)
        if key in old:
            copy[key] = old[key]


def variants(trade, group, values, old_copies):
    out = []
    cost = trade["numismatics_cost"]
    offer = trade["offer"]
    floor = min(cost, values.best_resale(offer["id"], offer.get("count", 1)))
    override = trade.get("stage_override")
    for index, discount in enumerate(DISCOUNTS):
        tier = index + 1
        v = json.loads(json.dumps(trade))
        v["numismatics_cost"] = max(1, floor, int(cost * (1 - discount) + 0.5))
        v["trade_id"] = f"{trade['trade_id']}_mercantil_{tier}"
        keep_discounted_coins(v, old_copies.get(v["trade_id"]), coin_value(stacks(trade)) or 0, floor)
        v["stage_required"] = f"mercantil_{group}_{tier}"
        if tier < len(DISCOUNTS):
            v["stage_removed"] = f"mercantil_{group}_{tier + 1}"
        if override:
            v["stage_override"] = f"mercantil_{group}_{tier}_{override}"
        v["unlock_description"] = f"jei.society_trading.mercantil_discount_{tier}"
        out.append(v)
    return out


def render(obj, indent, compact):
    if not compact:
        return json.dumps(obj, indent=2, ensure_ascii=False).replace("\n", "\n" + indent)
    inner = indent + "  "
    lines = []
    for key, value in obj.items():
        if isinstance(value, dict):
            body = ", ".join(f"{json.dumps(k)}: {json.dumps(x, ensure_ascii=False)}" for k, x in value.items())
            text = "{ " + body + " }"
        else:
            text = json.dumps(value, ensure_ascii=False)
        lines.append(f"{inner}{json.dumps(key)}: {text}")
    return "{\n" + ",\n".join(lines) + "\n" + indent + "}"


def process(shop, targets, values):
    path = SHOPS / f"{shop}.json"
    text = path.read_text(encoding="utf-8")
    start = text.index('"trades"')
    pos = text.index("[", start) + 1
    decoder = json.JSONDecoder()
    elements = []
    while True:
        while text[pos] in " \t\r\n,":
            pos += 1
        if text[pos] == "]":
            break
        obj, end = decoder.raw_decode(text, pos)
        elements.append((text[pos:end], obj))
        pos = end
    array_end = pos
    first = text.index("{", text.index("[", start))
    indent = text[text.rindex("\n", 0, first) + 1:first]
    old_copies = {obj["trade_id"]: obj for _, obj in elements if VARIANT_RE.search(obj.get("trade_id", ""))}
    found = set()
    pieces = []
    added = 0
    for raw, obj in elements:
        trade_id = obj.get("trade_id", "")
        if VARIANT_RE.search(trade_id):
            continue
        pieces.append(raw)
        if trade_id in targets:
            group = targets[trade_id]
            found.add(trade_id)
            bad = [k for k in BLOCKING_KEYS if k in obj]
            if bad or not obj.get("numismatics_cost") or obj["numismatics_cost"] < MIN_COST:
                raise SystemExit(f"{shop}/{trade_id}: cannot be discounted ({bad or 'cost'})")
            if obj.get("stage_override") and obj["stage_override"] not in OVERRIDE_STAGES:
                raise SystemExit(f"{shop}/{trade_id}: unknown stage_override {obj['stage_override']}")
            compact = '"offer": {\n' not in raw
            for v in variants(obj, group, values, old_copies):
                pieces.append(render(v, indent, compact))
                added += 1
    missing = set(targets) - found
    if missing:
        raise SystemExit(f"{shop}: trade ids not found: {sorted(missing)}")
    head = text[: text.index("[", start) + 1]
    tail_ws = text[text.rindex("}", 0, array_end) + 1:array_end]
    new = head + "\n" + indent + (",\n" + indent).join(pieces) + tail_ws + text[array_end:]
    json.loads(new)
    return path, text, new, added


def main():
    check = "--check" in sys.argv
    per_shop = {}
    for group, shops in GROUPS.items():
        for shop, ids in shops.items():
            for trade_id in ids:
                per_shop.setdefault(shop, {})[trade_id] = group
    changed = []
    values = SellValues()
    for shop, targets in sorted(per_shop.items()):
        path, old, new, added = process(shop, targets, values)
        print(f"{shop}: {len(targets)} trades, {added} discounted copies")
        if json.loads(new) != json.loads(old):  # key order alone is not a change
            changed.append(path)
            if not check:
                path.write_text(new, encoding="utf-8")
    if check and changed:
        raise SystemExit(f"out of date: {[str(p) for p in changed]}")


if __name__ == "__main__":
    main()
