// priority: -20
console.info("[SOCIETY] chestRulesLoot.js loaded");

// Rules for every loot chest (owner request, 2026-12-16):
// - chests outside the towns get the town essentials they lack: 1 mob drop, 1 food OR 1 drink,
//   warm and cold strings (town chests already get them in sunlitTownsLoot.js, which loads first);
// - every chest may get coins;
// - a player with at least half of a profession tree unlocked gets more coins, a cosmetic and extra
//   mob drops, so these outnumber every other item in the chest.
// Cosmetics (owner request, 2026-12-22): any chest may get one cosmetic (cosmeticChance); the advanced
// player above always gets one. A cosmetic is anything wearable: every item that fits a Curios slot or an
// armor slot (what Cosmetic Armor takes), built once from the item registry (log [chestRules] cosmetics).
// Utility slots (dyes, cards, calendars, hooks...), backpacks and block items stay out (see cosmeticDeny*).
// Combat armor (a set at least as strong as leather) only up to gold, and always enchanted (owner, 2026-12-22).
// The pick goes mod first, then item, so a mod with hundreds of hats does not crowd out the rest;
// rarer items weigh less.
// Clothing (owner request, 2026-12-21): any chest may get one piece of clothing that suits the climate
// where the chest sits (cold biome: warm clothes, hot biome or Nether: light clothes, mild: either).
// Every piece here has a temperature value in kubejs/data/<mod>/legendarysurvivaloverhaul (see conventions).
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
  cosmeticChance: 0.3,
  // extra Simple Hats picks, inside the simplehats group (weights on the same scale as rarityWeight)
  cosmetics: [
    ["simplehats:hatscraps_common", 30],
    ["simplehats:hatscraps_uncommon", 16],
    ["simplehats:hatbag_common", 12],
    ["simplehats:hatbag_uncommon", 6],
    ["simplehats:hatbag_rare", 2],
  ],
  rarityWeight: { common: 10, uncommon: 5, rare: 2, epic: 1 },
  // armor set defense (sum of the 4 pieces): from combatSetDefense up it is combat armor (leather = 7),
  // allowed only up to maxCombatSetDefense (gold = 11), with no toughness or knockback resistance
  combatSetDefense: 7,
  maxCombatSetDefense: 11,
  combatEnchantLevels: [5, 20],
  // Curios slots that are tools or pack utilities, not something worn
  cosmeticDenySlots: ["chat_color", "card", "bank_meter", "calendarslot", "crafting_on_a_stick", "hook", "fish_radar"],
  cosmeticDenyIds: ["minecraft:lantern", "minecraft:soul_lantern", "meadow:oil_lantern", "minecraft:elytra"],
  // backpacks only come from the bonus chest (decision 2026-10-10); creative and debug items never drop
  cosmeticDenyWords: ["backpack", "creative", "debug", "spawn_egg"],
  clothingChance: 0.25,
  advancedClothingChance: 0.5,
  // base biome temperature limits: below cold uses the warm pool, above hot uses the cool pool
  climate: { cold: 0.3, hot: 0.95 },
  colors: ["white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink"],
  // [id, weight]; "{color}" picks one of the dye colors
  warmClothes: [
    ["etcetera:{color}_sweater", 14],
    ["sewingkit:wool_hat", 6],
    ["sewingkit:wool_shirt", 5],
    ["sewingkit:wool_pants", 5],
    ["sewingkit:wool_shoes", 6],
    ["simplehats:beanie", 6],
    ["etcetera:trader_hood", 4],
    ["etcetera:trader_robe", 4],
    ["etcetera:adventurers_boots", 6],
    ["faunaandorchestra:baseball_jacket", 4],
    ["faunaandorchestra:fluffy_boots", 4],
    ["faunaandorchestra:glove", 4],
    ["faunaandorchestra:tailcoat", 2],
    ["windswept:snow_boots", 5],
    ["windswept:feather_cloak", 3],
    ["wildernature:fur_cloak", 2],
  ],
  coolClothes: [
    ["etcetera:{color}_hat", 14],
    ["kaleidoscope_cookery:straw_hat", 6],
    ["hearthandharvest:farmers_hat", 4],
    ["beachparty:beach_hat", 4],
    ["beachparty:sunglasses", 4],
    ["beachparty:crocs", 4],
    ["beachparty:trunks", 3],
    ["beachparty:bikini", 3],
    ["simplehats:sunglasses", 3],
    ["simplehats:fishing_hat", 3],
    ["faunaandorchestra:baseball_cap", 5],
    ["faunaandorchestra:floral_boots", 4],
    ["candlelight:shirt", 5],
    ["candlelight:trousers_and_vest", 4],
    ["candlelight:dress", 3],
    ["candlelight:flower_crown", 3],
    ["brewery:brewfest_blouse", 2],
    ["brewery:brewfest_trousers", 2],
  ],
};

const $ChestRulesRegistries = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
const $ChestRulesCurios = Java.loadClass("top.theillusivec4.curios.api.CuriosApi");
const $ChestRulesEquipable = Java.loadClass("net.minecraft.world.item.Equipable");
const $ChestRulesArmorItem = Java.loadClass("net.minecraft.world.item.ArmorItem");
const $ChestRulesBlockItem = Java.loadClass("net.minecraft.world.item.BlockItem");
const $ChestRulesEnch = Java.loadClass("net.minecraft.world.item.enchantment.EnchantmentHelper");
const $ChestRulesOptional = Java.loadClass("java.util.Optional");
let chestRulesCosmeticCache = null;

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

// Armor slot an item goes in (what Cosmetic Armor accepts), or null.
const chestRulesArmorSlot = (stack) => {
  let slot = null;
  let eq = null;
  try {
    slot = stack.getEquipmentSlot();
  } catch (err) {}
  if (!slot) {
    eq = $ChestRulesEquipable.get(stack);
    if (eq) slot = eq.getEquipmentSlot();
  }
  if (!slot || ["head", "chest", "legs", "feet"].indexOf(String(slot.getName())) < 0) return null;
  return slot;
};

// Weight of one wearable item, by rarity.
const chestRulesCosmeticWeight = (stack) => CHEST_RULES.rarityWeight[String(stack.getRarity()).toLowerCase()] || 1;

// "cloth" (not combat armor), "combat" (combat armor up to gold: drops enchanted) or "deny".
const chestRulesArmorKind = (stack) => {
  let item = stack.getItem();
  let mat = null;
  let sum = 0;
  let tough = 0;
  let kb = 0;
  if (!(item instanceof $ChestRulesArmorItem)) return "cloth";
  try {
    mat = item.getMaterial().value();
    mat.defense().values().forEach((v) => (sum += Number(v)));
    tough = Number(mat.toughness());
    kb = Number(mat.knockbackResistance());
  } catch (err) {
    // unknown material: judge by this piece alone (a gold chestplate has 5)
    sum = Number(item.getDefense()) * 2;
    tough = Number(item.getToughness());
  }
  if (sum < CHEST_RULES.combatSetDefense && tough <= 0 && kb <= 0) return "cloth";
  if (sum <= CHEST_RULES.maxCombatSetDefense && tough <= 0 && kb <= 0) return "combat";
  return "deny";
};

// Every wearable item, grouped by mod: [{ ns, total, weight, items: [[id, w], ...] }]. Built once.
const chestRulesCosmeticGroups = (level) => {
  let t0 = Date.now();
  let byNs = {};
  let groups = [];
  let count = 0;
  let kind = null;
  let addTo = (id, w, ench) => {
    let ns = id.split(":")[0];
    if (!byNs[ns]) byNs[ns] = { ns: ns, total: 0, weight: 0, items: [] };
    byNs[ns].items.push([id, w, !!ench]);
    byNs[ns].total += w;
  };
  if (chestRulesCosmeticCache) return chestRulesCosmeticCache;
  $ChestRulesRegistries.ITEM.keySet().forEach((rl) => {
    let id = String(rl);
    let stack = null;
    let slots = null;
    let ok = false;
    if (CHEST_RULES.cosmeticDenyIds.indexOf(id) >= 0) return;
    if (CHEST_RULES.cosmeticDenyWords.some((word) => id.indexOf(word) >= 0)) return;
    try {
      stack = Item.of(id);
      if (stack.isEmpty()) return;
      slots = $ChestRulesCurios["getItemStackSlots(net.minecraft.world.item.ItemStack,net.minecraft.world.level.Level)"](stack, level);
      slots.keySet().forEach((k) => {
        if (CHEST_RULES.cosmeticDenySlots.indexOf(String(k)) < 0) ok = true;
      });
      if (!ok && !(stack.getItem() instanceof $ChestRulesBlockItem) && chestRulesArmorSlot(stack)) ok = true;
      if (!ok) return;
      kind = chestRulesArmorKind(stack);
      if (kind === "deny") return;
      addTo(id, chestRulesCosmeticWeight(stack), kind === "combat");
      count++;
    } catch (err) {}
  });
  CHEST_RULES.cosmetics.forEach((c) => {
    if (Item.exists(c[0])) addTo(c[0], c[1]);
  });
  Object.keys(byNs).forEach((ns) => {
    byNs[ns].weight = Math.sqrt(byNs[ns].total);
    groups.push(byNs[ns]);
  });
  chestRulesCosmeticCache = groups;
  console.info(`[chestRules] cosmetics: ${count} wearable items from ${groups.length} mods in ${Date.now() - t0} ms (${groups.map((g) => g.ns + "=" + g.items.length).join(", ")})`);
  return groups;
};

// One random cosmetic [id, enchant], mod first and then item, or null.
const chestRulesCosmetic = (context, rnd) => {
  let groups = chestRulesCosmeticGroups(context.getLevel());
  let total = 0;
  let r = 0;
  let group = null;
  if (!groups.length) return null;
  groups.forEach((g) => (total += g.weight));
  r = rnd.nextFloat() * total;
  groups.some((g) => {
    r -= g.weight;
    group = g;
    return r < 0;
  });
  r = rnd.nextFloat() * group.total;
  total = null;
  group.items.some((it) => {
    r -= it[1];
    total = it;
    return r < 0;
  });
  return total;
};

const chestRulesPick = (list, rnd) => {
  let total = 0;
  let r = 0;
  let id = null;
  list.forEach((c) => (total += c[1]));
  r = rnd.nextInt(total);
  list.some((c) => {
    r -= c[1];
    if (r < 0) id = c[0];
    return r < 0;
  });
  if (id && id.indexOf("{color}") >= 0) id = id.replace("{color}", CHEST_RULES.colors[rnd.nextInt(CHEST_RULES.colors.length)]);
  return id;
};

// "warm", "cool" or "mild", from the base temperature of the biome where the chest sits.
const chestRulesClimate = (context) => {
  let origin = context.getParamOrNull($ChestRulesParams.ORIGIN);
  let level = context.getLevel();
  let temp = 0.8;
  if (String(level.dimension) === "minecraft:the_nether") return "cool";
  if (origin) temp = Number(level.getBiome($ChestRulesPos.containing(origin)).value().getBaseTemperature());
  if (temp < CHEST_RULES.climate.cold) return "warm";
  if (temp > CHEST_RULES.climate.hot) return "cool";
  return "mild";
};

const chestRulesClothing = (context, rnd) => {
  let climate = "mild";
  let id = null;
  let tries = 0;
  try {
    climate = chestRulesClimate(context);
  } catch (err) {
    console.error(`[chestRules] climate check failed, mild clothes: ${err}`);
  }
  while (tries++ < 6) {
    if (climate === "warm") id = chestRulesPick(CHEST_RULES.warmClothes, rnd);
    else if (climate === "cool") id = chestRulesPick(CHEST_RULES.coolClothes, rnd);
    else id = chestRulesPick(rnd.nextFloat() < 0.5 ? CHEST_RULES.warmClothes : CHEST_RULES.coolClothes, rnd);
    if (id && Item.exists(id)) return [id, climate];
  }
  return [null, climate];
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
  let clothing = [null, "-"];
  let clothingIds = {};
  let cosmetic = null;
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

  // one piece of clothing that suits the chest's climate
  if (rnd.nextFloat() < (advanced ? CHEST_RULES.advancedClothingChance : CHEST_RULES.clothingChance)) {
    clothing = chestRulesClothing(context, rnd);
    if (clothing[0] && !used[clothing[0]]) {
      add(Item.of(clothing[0], 1));
      clothingIds[clothing[0]] = true;
    }
  }

  // one cosmetic (always for an advanced player)
  if (advanced || rnd.nextFloat() < CHEST_RULES.cosmeticChance) {
    cosmetic = chestRulesCosmetic(context, rnd);
    if (cosmetic && !used[cosmetic[0]]) {
      s = Item.of(cosmetic[0], 1);
      if (cosmetic[2]) s = $ChestRulesEnch.enchantItem(rnd, s, chestRulesInt(rnd, CHEST_RULES.combatEnchantLevels[0], CHEST_RULES.combatEnchantLevels[1]), context.getLevel().registryAccess(), $ChestRulesOptional.empty());
      add(s);
      clothingIds[cosmetic[0]] = true;
    }
  }

  if (advanced) {
    // extra mob drops until coins, cosmetics and mob drops outnumber everything else
    for (i = 0; i < loot.size(); i++) {
      s = loot.get(i);
      if (mobIds[String(s.getId())] || String(s.getId()).startsWith("numismatics:") || String(s.getId()).startsWith("simplehats:") || clothingIds[String(s.getId())]) pref++;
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
    console.info(`[chestRules] ${table} size=${size} player=${player && player.isPlayer() ? player.getName().getString() : "-"} ratio=${ratio.toFixed(2)} climate=${clothing[1]} pools=${!!pools} +${added.join(", ")}`);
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
