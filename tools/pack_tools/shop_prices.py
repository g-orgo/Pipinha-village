"""Pricing rules shared by check_shops.py, mercantil_discounts.py and profession_contacts.py.

Rule (docs/context/conventions.md): a sellable good costs ceil(1.5 * sell value * count). On top of it, no
price may be below what the shipping bin pays in the best case (best_resale), discounts included.
"""
import json
import math
import re
import subprocess
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
COINS = {"numismatics:spur": 1, "numismatics:bevel": 8, "numismatics:sprocket": 16, "numismatics:cog": 64,
         "numismatics:crown": 512, "numismatics:sun": 4096, "numismatics:neptunium_coin": 32768,
         "numismatics:ancient_coin": 262144, "numismatics:prismatic_coin": 16777216}
MARKUP = 1.5
SEASON_BONUS = 1.08
METAL_STAGE_BONUS = 1.25  # industrial_miner, see global.createMetalStageValue
# Highest value each sell multiplier reaches in the skill trees (puffish_skills definitions.json).
SKILLS = ROOT / "kubejs/data/society/puffish_skills/categories"
SKILL_RE = re.compile(r"shippingbin:(\w+)_sell_multiplier base set ([\d.]+)")
SEASON_TAG_RE = re.compile(r"data/sereneseasons/tags/item/\w+_crops\.json$")
ID_RE = re.compile(r'["\']#?([a-z0-9_.-]+:[a-z0-9_/.-]+)["\']')


def js_round(value):
    return math.floor(value + 0.5)


class SellValues:
    """Final shipping bin values, read from the startup scripts through sell_values.js (needs node)."""

    def __init__(self):
        script = Path(__file__).with_name("sell_values.js")
        run = subprocess.run(["node", str(script)], capture_output=True, text=True, timeout=60)
        if run.returncode:
            raise RuntimeError(run.stderr.strip()[:300])
        data = json.loads(run.stdout)
        self.trades = {item: (value, kind) for item, (value, kind) in data["trades"].items()}
        self.metals = set(data["metals"])
        self.multipliers = {}
        for path in SKILLS.glob("*/definitions.json"):
            for kind, value in SKILL_RE.findall(path.read_text(encoding="utf-8")):
                self.multipliers[kind] = max(self.multipliers.get(kind, 1), float(value))
        # Anything a season tag may list: year-round crops are included, which only errs on the safe side.
        tags = (ROOT / "kubejs/server_scripts/tags/handleSeasonTags.js").read_text(encoding="utf-8")
        self.seasonal = set(ID_RE.findall(tags))
        for path in (ROOT / "mods").glob("*.jar"):
            with zipfile.ZipFile(path) as jar:
                for name in jar.namelist():
                    if SEASON_TAG_RE.search(name):
                        self.seasonal.update(ID_RE.findall(jar.read(name).decode("utf-8", "ignore")))

    def base(self, item, count=1):
        """What the bin pays with no bonus; 0 when it does not buy the item."""
        return self.trades.get(item, (0, ""))[0] * count

    def best_resale(self, item, count=1):
        """The most the bin pays: season, best skill multiplier and metal stage. Shop goods have no quality."""
        value, kind = self.trades.get(item, (0, ""))
        if item in self.seasonal:
            value = js_round(value * SEASON_BONUS)
        if item in self.metals:
            value = js_round(value * METAL_STAGE_BONUS)
        # The bin rounds the whole stack, so the fraction counts when several purchases are sold together.
        return math.ceil(round(value * count * self.multipliers.get(kind, 1), 6))

    def price(self, item, count=1):
        return max(math.ceil(MARKUP * self.base(item, count)), self.best_resale(item, count))


def coin_request(cost):
    """Single coin stack worth at least `cost`: the largest coin that overshoots by 10% or less."""
    for coin, value in sorted(COINS.items(), key=lambda entry: -entry[1]):
        count = math.ceil(cost / value)
        if count <= 64 and count * value <= cost * 1.1:
            return {"id": coin, "count": count}
    raise ValueError(f"no coin stack for {cost}")


def coin_value(stacks):
    """Value of the requested stacks in spurs, or None when any of them is not a coin."""
    if any(stack["id"] not in COINS for stack in stacks):
        return None
    return sum(COINS[stack["id"]] * stack.get("count", 1) for stack in stacks)
