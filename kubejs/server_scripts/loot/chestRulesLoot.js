// priority: -20
console.info("[SOCIETY] chestRulesLoot.js loaded");

// Rules for every loot chest (owner request, 2026-12-16):
// - chests outside the towns get the town essentials they lack: 1 mob drop, 1 food OR 1 drink,
//   warm and cold strings (town chests already get them in sunlitTownsLoot.js, which loads first);
// - every chest may get coins;
// - a player with at least half of a profession tree unlocked gets more coins, a cosmetic and extra
//   mob drops, so these outnumber every other item in the chest.
// Pools come from sunlitTownsLoot.js (shared server script scope). Diagnostic log: [chestRules].
const $ChestRulesParams = Java.loadClass("net.minecraft.world.level.storage.loot.parameters.LootContextParams");
const $ChestRulesPos = Java.loadClass("net.minecraft.core.BlockPos");
const $ChestRulesRL = Java.loadClass("net.minecraft.resources.ResourceLocation");
const $ChestRulesSkills = Java.loadClass("net.puffish.skillsmod.api.SkillsAPI");
const $ChestRulesComponents = Java.loadClass("net.minecraft.core.component.DataComponents");

const CHEST_RULES = {
  debug: true,
  skip: ["minecraft:chests/spawn_bonus_chest"],
  minSize: 9,
  coinChance: 0.6,
  coins: [6, 32],
  advancedCoins: [24, 96],
  advancedRatio: 0.5,
  coinValues: [["numismatics:cog", 64], ["numismatics:sprocket", 16], ["numismatics:bevel", 8], ["numismatics:spur", 1]],
  cosmetics: [
    ["simplehats:hatscraps_common", 45],
    ["simplehats:hatscraps_uncommon", 25],
    ["simplehats:hatbag_common", 18],
    ["simplehats:hatbag_uncommon", 9],
    ["simplehats:hatbag_rare", 3],
  ],
};

const chestRulesInt = (rnd, lo, hi) => (hi <= lo ? lo : lo + rnd.nextInt(hi - lo + 1));

const chestRulesIds = (pool) => {
  let out = {};
  if (pool) pool.list.forEach((it) => (out[it[0]] = true));
  return out;
};

// Highest share of unlocked skills among the trees of the player's professions (0 to 1).
const chestRulesTreeRatio = (player) => {
  let best = 0;
  global.getProfessions(player).forEach((id) => {
    let opt = $ChestRulesSkills.getCategory($ChestRulesRL.parse("society:" + global.professions[id].tree));
    let total = 0;
    let done = 0;
    if (!opt.isPresent()) return;
    total = Number(opt.get().streamSkills().count());
    done = Number(opt.get().streamUnlockedSkills(player).count());
    if (total > 0 && done / total > best) best = done / total;
  });
  return best;
};

const chestRulesSize = (context) => {
  let size = 27;
  let origin = context.getParamOrNull($ChestRulesParams.ORIGIN);
  let be = null;
  if (!origin) return size;
  be = context.getLevel().getBlockEntity($ChestRulesPos.containing(origin));
  if (be && be.getContainerSize) size = be.getContainerSize();
  return size;
};

const chestRulesApply = (context, loot) => {
  let table = "";
  let rnd = context.getRandom();
  let size = 0;
  let pools = typeof sunlitLootPools === "function" ? sunlitLootPools() : null;
  let mobIds = null;
  let snackIds = null;
  let strings = typeof SUNLIT_LOOT_CFG === "object" ? SUNLIT_LOOT_CFG.strings : [];
  let used = {};
  let has = { mob: false, snack: false, warm: false, cold: false };
  let added = [];
  let player = context.getParamOrNull($ChestRulesParams.THIS_ENTITY);
  let advanced = false;
  let ratio = 0;
  let value = 0;
  let pref = 0;
  let others = 0;
  let guard = 0;
  let total = 0;
  let r = 0;
  let s = null;
  let i = 0;
  let add = null;
  try {
    table = String(context.getQueriedLootTableId());
  } catch (err) {}
  if (CHEST_RULES.skip.indexOf(table) >= 0) return;
  size = chestRulesSize(context);
  if (size < CHEST_RULES.minSize) return;
  mobIds = chestRulesIds(pools && pools.mob);
  snackIds = chestRulesIds(pools && pools.food);
  Object.keys(chestRulesIds(pools && pools.drink)).forEach((k) => (snackIds[k] = true));
  for (i = 0; i < loot.size(); i++) {
    s = loot.get(i);
    used[String(s.getId())] = true;
    if (mobIds[String(s.getId())]) has.mob = true;
    if (snackIds[String(s.getId())] || s.get($ChestRulesComponents.FOOD) != null) has.snack = true;
  }
  has.warm = !!used[strings[0]];
  has.cold = !!used[strings[1]];

  add = (stack) => {
    let id = stack ? String(stack.getId()) : "";
    let canon = global.canonicalItems ? global.canonicalItems[id] : null;
    if (!stack || stack.isEmpty() || loot.size() >= size) return;
    if (canon && Item.exists(canon)) stack = Item.of(canon, stack.getCount());
    used[String(stack.getId())] = true;
    loot.addItem(stack);
    added.push(`${stack.getCount()}x ${stack.getId()}`);
  };

  // essentials outside the towns (town chests already follow the rule)
  if (pools && !table.startsWith("sunlit:chests/")) {
    if (!has.mob) add(sunlitLootDistinct(pools.mob, rnd, 3, used));
    if (!has.snack) add(sunlitLootDistinct(rnd.nextFloat() < 0.5 ? pools.food : pools.drink, rnd, 2, used));
    if (!has.warm && strings[0] && Item.exists(strings[0])) add(Item.of(strings[0], chestRulesInt(rnd, 1, 2)));
    if (!has.cold && strings[1] && Item.exists(strings[1])) add(Item.of(strings[1], chestRulesInt(rnd, 1, 2)));
  }

  if (player && player.isPlayer() && !player.isFake()) {
    ratio = chestRulesTreeRatio(player);
    advanced = ratio >= CHEST_RULES.advancedRatio;
  }

  // coins (always for an advanced player), broken into the pack's coins
  if (advanced || rnd.nextFloat() < CHEST_RULES.coinChance) {
    value = advanced ? chestRulesInt(rnd, CHEST_RULES.advancedCoins[0], CHEST_RULES.advancedCoins[1]) : chestRulesInt(rnd, CHEST_RULES.coins[0], CHEST_RULES.coins[1]);
    CHEST_RULES.coinValues.forEach((c) => {
      let n = Math.floor(value / c[1]);
      if (n > 0 && Item.exists(c[0])) add(Item.of(c[0], n));
      value -= n * c[1];
    });
  }

  if (advanced) {
    total = 0;
    CHEST_RULES.cosmetics.forEach((c) => (total += c[1]));
    r = rnd.nextInt(total);
    CHEST_RULES.cosmetics.some((c) => {
      r -= c[1];
      if (r < 0 && Item.exists(c[0])) add(Item.of(c[0], 1));
      return r < 0;
    });
    // extra mob drops until coins, cosmetics and mob drops outnumber everything else
    for (i = 0; i < loot.size(); i++) {
      s = loot.get(i);
      if (mobIds[String(s.getId())] || String(s.getId()).startsWith("numismatics:") || String(s.getId()).startsWith("simplehats:")) pref++;
      else others++;
    }
    guard = 0;
    while (pools && (pref <= others || guard < 2) && loot.size() < size && guard++ < 12) {
      s = sunlitLootDistinct(pools.mob, rnd, 3, used);
      if (!s || s.isEmpty()) break;
      add(s);
      pref++;
    }
  }

  if (CHEST_RULES.debug) {
    console.info(`[chestRules] ${table} size=${size} player=${player && player.isPlayer() ? player.getName().getString() : "-"} ratio=${ratio.toFixed(2)} pools=${!!pools} +${added.join(", ")}`);
  }
};

LootJS.modifiers((e) => {
  e.addTableModifier(LootType.CHEST).customAction((context, loot) => {
    try {
      chestRulesApply(context, loot);
    } catch (err) {
      console.error(`[chestRules] failed: ${err}`);
    }
  });
});
