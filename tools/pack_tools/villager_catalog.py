#!/usr/bin/env python3
"""Completes the villager shops with the full range of each trade: Ace sells every tree, the Barkeeper every
dish and drink, and the others the gaps of their own trade.

  python3 -I tools/pack_tools/villager_catalog.py           # dry run, prints the summary
  python3 -I tools/pack_tools/villager_catalog.py --write   # rewrites the shop files

Owns only the trades whose trade_id starts with "<shop>_full_"; hand-made trades stay untouched.
An id that is not registered makes society_trading drop the whole shop, so every item needs strong evidence.
Run it again after changing a price, a food registry or a mod, then check_shops.py.
"""
import json
import math
import re
import subprocess
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_shops
import gen_weekly_demand
from shop_prices import SellValues, coin_request

ROOT = Path(__file__).resolve().parents[2]
SHOPS = ROOT / "kubejs/data/society_trading/shops"
POOLS = ROOT / "kubejs/data/bountiful/bounty_pools/society"
STARTUP = ROOT / "kubejs/startup_scripts"
ID_RE = re.compile(r'"([a-z0-9_.-]+:[a-z0-9_/.-]+)"')
CAFE_BONUS = 1.5  # the cafe pays 50% over the sell value
NETHER, CAVERN = "entered_nether", "entered_skull_cavern"

SAPLING = re.compile(r"(_sapling|_seedling|_propagule|_sprout)$")
NOT_SAPLING = re.compile(r"^(botania|chipped|decocraft\w*):|:(sprout|dead_sapling|magic_peanut|bamboo_sapling)$|cattail")
# Sold by the Prize Machine alone, as a tip tells the player.
PRIZE_ONLY = {"pamhc2trees:passionfruit_sapling"}
FUNGI = {"minecraft:crimson_fungus", "minecraft:warped_fungus"}
SAPLING_SOURCES = ["market", "wise_oak", "wandering_baker", "trader"]
SAPLING_TIERS = [  # first match wins: pattern, cost, stage
    (r"empyreal", 512, CAVERN),
    (r"hellbark|crimson|warped", 512, NETHER),
    (r"magic|umbran|spirit|enchanted|origin|rainbow|pale_oak|ancient|grimwood", 512, None),
    (r"blossom|flowering|sakura|jacaranda|_maple|silver|(red|orange|yellow|brown|blue|white|indigo)_", 64, None),
    (r"", 16, None),
]

# global.cooking also prices ingredients, containers and leftovers that nobody eats.
NOT_FOOD = re.compile(r"(_crate|_bag|_seeds?|_kernels|_pips|_hook|_carton|_block|pie_crust|_mason_jar|_bait|_flower)$"
                      r"|dough|:raw_|uncooked_|unripe_|steamer_|crushed_raw|^(ftbstuff|paraglider|rehooked):")
NOT_FOOD_IDS = set("""minecraft:bone_meal minecraft:glass_bottle minecraft:green_dye minecraft:mycelium
    minecraft:pitcher_pod minecraft:potion minecraft:rotten_flesh minecraft:water_bucket meadow:firewood
    meadow:rennet kaleidoscope_cookery:empty_cup kaleidoscope_cookery:caterpillar kaleidoscope_tavern:barrel
    kaleidoscope_tavern:molotov kaleidoscope_tavern:vinegar kaleidoscope_tavern:signature_cocktail
    herbalbrews:flask herbalbrews:tea_blossom vintagedelight:ghost_charcoal
    society:dried_tubabacco_leaf society:tubasmoke_stick vintagedelight:organic_mash youkaishomecoming:saucer minersdelight:water_cup""".split())

# Cited by recipes and with a model, but these drinks are fluids only: no such item (log of 2026-12-25).
NOT_ITEMS = set("farmersrespite:apple_cider farmersrespite:hot_cocoa farmersrespite:melon_juice".split())

# No recipe, tag or loot table cites them, but the item registry class of their mod does (read on 2026-12-25).
READ_IN_CODE = set("""minersdelight:baked_cod_stew_cup minersdelight:bat_soup_cup minersdelight:beef_stew_cup
    minersdelight:beetroot_soup_cup minersdelight:cave_soup_cup minersdelight:chicken_soup_cup
    minersdelight:fish_stew_cup minersdelight:insect_stew_cup minersdelight:mushroom_stew_cup
    minersdelight:noodle_soup_cup minersdelight:onion_soup_cup minersdelight:pumpkin_soup_cup
    minersdelight:rabbit_stew_cup minersdelight:vegetable_soup_cup faunaandorchestra:fortune_cookie
    kaleidoscope_tavern:watermelon_juice untitledduckmod:goose_spawn_egg wildernature:minisheep_spawn_egg
    meadow:highland_wooly_cow_spawn_egg wildernature:deer_spawn_egg meadow:water_buffalo_spawn_egg
    wildernature:bison_spawn_egg autumnity:turkey_spawn_egg buzzier_bees:moobloom_spawn_egg""".split())

SPRING, SUMMER, AUTUMN = (tuple(f"{part}_{name}" for part in ("early", "mid", "late"))
                          for name in ("spring", "summer", "autumn"))
# shop -> (item, cost, stage or None, seasons or ()). The cost only rises when the price rule asks for more.
EXTRAS = {
    "blacksmith": [
        ("minecraft:charcoal", 16, None, ()), ("oreganized:lead_ingot", 128, None, ()),
        ("oreganized:silver_ingot", 128, None, ()), ("etcetera:bismuth_ingot", 128, None, ()),
        ("oreganized:electrum_ingot", 512, None, ()), ("mapperbase:steel_ingot", 512, None, ()),
        ("minecraft:anvil", 2048, None, ()), ("minecraft:smithing_table", 256, None, ()),
        ("minecraft:grindstone", 128, None, ()), ("minecraft:blast_furnace", 512, None, ())],
    "fisher": [
        ("aquaculture:bobber", 256, None, ()), ("aquaculture:fishing_line", 64, None, ()),
        ("crabbersdelight:crab_trap", 512, None, ()), ("smallships:dockyard", 512, None, ()),
        ("smallships:cotton_sails", 256, None, ()), ("smallships:copper_plating", 256, None, ()),
        ("smallships:iron_scantlings", 1024, None, ())],
    "guild": [
        ("comforts:sleeping_bag_white", 512, None, ()), ("meadow:climbing_rope", 256, None, ()),
        ("gag:escape_rope", 512, None, ()), ("crittersandcompanions:grappling_hook", 4096, None, ()),
        ("smallships:cannon", 2048, None, ()), ("smallships:cannon_ball", 64, None, ())],
    "market": [
        ("farmersrespite:tea_seeds", 12, None, SPRING + SUMMER + AUTUMN),
        ("kaleidoscope_cookery:chili_seed", 12, None, SUMMER + AUTUMN),
        ("hearthandharvest:sunflower_seeds", 12, None, SUMMER),
        ("hearthandharvest:cotton_seeds", 12, None, ()), ("atmospheric:aloe_kernels", 12, None, ()),
        ("biomeswevegone:pale_pumpkin_seeds", 32, None, AUTUMN)],
    "shepherd": [
        ("minecraft:hay_block", 16, None, ()), ("untitledduckmod:goose_spawn_egg", 4096, None, ()),
        ("autumnity:turkey_spawn_egg", 4096, None, ()), ("wildernature:minisheep_spawn_egg", 8192, None, ()),
        ("meadow:highland_wooly_cow_spawn_egg", 8192, None, ()), ("wildernature:deer_spawn_egg", 8192, None, ()),
        ("meadow:water_buffalo_spawn_egg", 16384, None, ()), ("wildernature:bison_spawn_egg", 16384, None, ()),
        ("minecraft:mooshroom_spawn_egg", 32768, None, ()), ("buzzier_bees:moobloom_spawn_egg", 32768, None, ())],
    "witch": [
        ("minecraft:brewing_stand", 1024, None, ()), ("minecraft:cauldron", 512, None, ()),
        ("minecraft:nether_wart", 256, NETHER, ())],
}


class Catalog:
    def __init__(self):
        self.strong, self.weak, *_ = check_shops.scan_jars()
        log = ROOT / "logs/latest.log"
        self.unknown = set(check_shops.UNKNOWN_RE.findall(log.read_text(errors="ignore"))) if log.exists() else set()
        self.startup = "\n".join(p.read_text(encoding="utf-8") for p in STARTUP.rglob("*.js"))
        run = subprocess.run(["node", str(Path(__file__).with_name("sell_values.js"))],
                             capture_output=True, text=True, check=True)
        data = json.loads(run.stdout)
        self.meals, self.values = data["meals"], SellValues()
        demand = (STARTUP / "professions/demand.js").read_text(encoding="utf-8")
        self.barred = {"removed": gen_weekly_demand.load_removed_and_hidden(), "duplicate": set(data["duplicates"]),
                       "weekly demand": set(ID_RE.findall(demand.split("// END GENERATED")[0]))}
        self.bounty = Counter()
        for path in POOLS.glob("*_objs*.json"):
            for entry in json.loads(path.read_text(encoding="utf-8"))["content"].values():
                item = str(entry.get("content"))
                self.bounty[item] = max(self.bounty[item], math.ceil(entry.get("unitWorth", 0)))

    def refusal(self, item):
        """Why the item cannot be sold, or None."""
        for reason, ids in self.barred.items():
            if item in ids:
                return reason
        # The pack's own items: a literal id, a name in one of the lists that create them, or a pickled vegetable.
        own = item.startswith("society:") and (f'create("{item}"' in self.startup or f'"{item[8:]}"' in self.startup
                                               or item.startswith("society:pickled_"))
        # Jars cite items of absent mods in tags and recipes, so a model of the item is asked for as well.
        known = own or (item in self.weak and (item in self.strong or item in READ_IN_CODE))
        return None if known and item not in self.unknown | NOT_ITEMS else "not registered"

    def cost(self, item, floor=0, food=False):
        cafe = math.ceil(CAFE_BONUS * self.values.best_resale(item)) if food else 0
        return max(floor, self.values.price(item), self.bounty[item], cafe)

    def trade(self, shop, item, floor=0, stage=None, seasons=(), food=False):
        cost = self.cost(item, floor, food)
        entry = {"offer": {"id": item, "count": 1}, "request": coin_request(cost), "numismatics_cost": cost}
        if food:
            entry["limit"] = 4
        if seasons:
            entry.update(seasons_required=list(seasons), stage_override="universal_methods_of_farming")
        if stage:
            entry.update(stage_required=stage, unlock_description=f"jei.society_trading.{stage}")
        return {**entry, "trade_id": f"{shop}_full_{re.sub('[:/]', '_', item)}"}

    def saplings(self, shops):
        universe = {i for i in self.strong | self.weak if SAPLING.search(i) and "potted" not in i} | FUNGI
        copies = {}
        for source in reversed(SAPLING_SOURCES):
            for trade in shops[source]["trades"]:
                if "_mercantil_" not in trade["trade_id"]:
                    copies[trade["offer"]["id"]] = trade
        for item in sorted(universe - PRIZE_ONLY):
            if NOT_SAPLING.search(item):
                continue
            if item in copies:
                yield item, {**copies[item], "trade_id": f"carpenter_full_{item.replace(':', '_')}"}
            else:
                _, cost, stage = next(tier for tier in SAPLING_TIERS if re.search(tier[0], item))
                yield item, self.trade("carpenter", item, cost, stage)

    def food(self):
        for item in dict.fromkeys(item for group in self.meals for item in sorted(group)):
            if not NOT_FOOD.search(item) and item not in NOT_FOOD_IDS:
                yield item, self.trade("barkeeper", item, food=True)


def main():
    catalog = Catalog()
    shops = {path.stem: json.loads(path.read_text(encoding="utf-8")) for path in SHOPS.glob("*.json")}
    offers = {"carpenter": catalog.saplings(shops), "barkeeper": catalog.food()}
    for shop, rows in EXTRAS.items():
        offers[shop] = [(item, catalog.trade(shop, item, cost, stage, seasons)) for item, cost, stage, seasons in rows]
    for shop, trades in offers.items():
        data = shops[shop]
        kept = [t for t in data["trades"] if not t["trade_id"].startswith(f"{shop}_full_")]
        sold = {t["offer"]["id"] for t in kept}
        added, skipped = [], {}
        for item, trade in trades:
            reason = "already sold" if item in sold else catalog.refusal(item)
            if reason:
                skipped.setdefault(reason, []).append(item)
            else:
                added.append(trade)
        data["trades"] = kept + added
        costs = sorted(t.get("numismatics_cost", 0) for t in added)
        print(f"{shop}: +{len(added)} trades, cost {costs[0]} / {costs[len(costs) // 2]} / {costs[-1]}")
        for reason, items in skipped.items():
            print(f"  {reason}: {len(items)}" + ("" if shop == "barkeeper" else f" {' '.join(items)}"))
        if "--write" in sys.argv:
            path = SHOPS / f"{shop}.json"
            path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
