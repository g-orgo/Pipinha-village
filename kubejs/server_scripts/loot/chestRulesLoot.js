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
// The roll picks the type first (cosmeticTypes: clothes, accessory or hat), then the mod, then the item, so
// the hundreds of Simple Hats never crowd out the rest; color variants of a piece share one weight. Hat bags
// that town tables roll become a cosmetic of any type too (owner request, 2026-12-24).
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
  // share of each type among the cosmetics
  cosmeticTypes: { clothes: 45, accessory: 35, hat: 20 },
  // real clothes that the armor filter below would refuse or read as combat armor
  cosmeticClothes: [
    "sewingkit:wool_hat", "sewingkit:wool_shirt", "sewingkit:wool_pants", "sewingkit:wool_shoes",
    "faunaandorchestra:baseball_cap", "faunaandorchestra:propeller_hat", "faunaandorchestra:santa_hat",
    "faunaandorchestra:top_hat", "faunaandorchestra:baseball_jacket", "faunaandorchestra:tailcoat",
    "faunaandorchestra:tuxedo", "faunaandorchestra:white_tuxedo", "faunaandorchestra:santa_costume",
    "faunaandorchestra:floral_boots", "faunaandorchestra:fluffy_boots", "faunaandorchestra:glove",
    "kaleidoscope_cookery:straw_hat", "kaleidoscope_cookery:straw_hat_flower", "kaleidoscope_cookery:farmer_chest_plate",
    "kaleidoscope_cookery:farmer_leggings", "kaleidoscope_cookery:farmer_boots",
    "meadow:fur_helmet", "meadow:fur_chestplate", "meadow:fur_leggings", "meadow:fur_boots",
    "etcetera:trader_hood", "etcetera:trader_robe", "etcetera:adventurers_boots", "windswept:snow_boots",
    "windswept:feather_cloak", "wildernature:fur_cloak", "beachparty:trunks", "beachparty:bikini", "beachparty:crocs",
  ],
  // worn on the head, back or body, but neither a hat nor clothes
  cosmeticAccessoryWords: ["glasses", "goggles", "hairband", "wings", "tiara", "elytra", "sponge", "purifier", "itemfinder", "third_eye", "glove"],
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
    ["etcetera:{color}_hat", 3],
    ["kaleidoscope_cookery:straw_hat", 2],
    ["hearthandharvest:farmers_hat", 1],
    ["beachparty:beach_hat", 2],
    ["beachparty:sunglasses", 4],
    ["beachparty:crocs", 4],
    ["beachparty:trunks", 3],
    ["beachparty:bikini", 3],
    ["simplehats:sunglasses", 1],
    ["simplehats:fishing_hat", 1],
    ["faunaandorchestra:baseball_cap", 2],
    ["faunaandorchestra:floral_boots", 4],
    ["candlelight:shirt", 5],
    ["candlelight:formal_shirt", 4],
    ["candlelight:trousers_and_vest", 4],
    ["candlelight:dress", 3],
    ["candlelight:flower_crown", 1],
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

// "hat", "clothes" or "accessory", from the armor slot or the Curios slots of the item.
const chestRulesCosmeticType = (id, armorSlot, curiosSlots) => {
  if (id.startsWith("simplehats:")) return "hat";
  if (CHEST_RULES.cosmeticAccessoryWords.some((word) => id.indexOf(word) >= 0)) return "accessory";
  if (armorSlot) return armorSlot === "head" ? "hat" : "clothes";
  if (curiosSlots.indexOf("head") >= 0) return "hat";
  if (CHEST_RULES.cosmeticClothes.indexOf(id) >= 0) return "clothes";
  return ["body", "back", "feet"].some((k) => curiosSlots.indexOf(k) >= 0) ? "clothes" : "accessory";
};

// The id without its dye color, so the 16 colors of one piece count as one piece.
const chestRulesFamily = (id) => {
  let path = id.split(":")[1];
  let color = null;
  CHEST_RULES.colors.forEach((c) => {
    if (path.startsWith(c + "_") && (!color || c.length > color.length)) color = c;
  });
  return color ? id.split(":")[0] + ":" + path.substring(color.length + 1) : id;
};

// Every wearable item: { type: [{ ns, total, weight, items: [[id, w, enchant], ...] }] }. Built once.
const chestRulesCosmeticGroups = (level) => {
  let t0 = Date.now();
  let found = [];
  let families = {};
  let byType = { clothes: {}, accessory: {}, hat: {} };
  let groups = {};
  let failed = 0;
  let summary = [];
  if (chestRulesCosmeticCache) return chestRulesCosmeticCache;
  $ChestRulesRegistries.ITEM.keySet().forEach((rl) => {
    let id = String(rl);
    let stack = null;
    let slots = [];
    let armor = null;
    let kind = "cloth";
    let family = null;
    let listed = CHEST_RULES.cosmeticClothes.indexOf(id) >= 0;
    if (CHEST_RULES.cosmeticDenyIds.indexOf(id) >= 0) return;
    if (CHEST_RULES.cosmeticDenyWords.some((word) => id.indexOf(word) >= 0)) return;
    if (global.removedItems.indexOf(id) >= 0 || (global.canonicalItems && global.canonicalItems[id])) return;
    try {
      stack = Item.of(id);
      if (stack.isEmpty()) return;
      $ChestRulesCurios["getItemStackSlots(net.minecraft.world.item.ItemStack,net.minecraft.world.level.Level)"](stack, level).keySet().forEach((k) => {
        if (CHEST_RULES.cosmeticDenySlots.indexOf(String(k)) < 0) slots.push(String(k));
      });
      if (!(stack.getItem() instanceof $ChestRulesBlockItem)) armor = chestRulesArmorSlot(stack);
      if (armor) armor = String(armor.getName());
      if (!slots.length && !armor && !listed) return;
      if (!listed) kind = chestRulesArmorKind(stack);
      if (kind === "deny") return;
      family = chestRulesFamily(id);
      families[family] = (families[family] || 0) + 1;
      found.push([id, chestRulesCosmeticWeight(stack), kind === "combat", chestRulesCosmeticType(id, armor, slots), family]);
    } catch (err) {
      if (!failed++) console.error(`[chestRules] cosmetic check failed for ${id}: ${err}`);
    }
  });
  CHEST_RULES.cosmetics.forEach((c) => {
    if (Item.exists(c[0])) found.push([c[0], c[1], false, "hat", null]);
  });
  found.forEach((f) => {
    let ns = f[0].split(":")[0];
    let w = f[4] ? f[1] / families[f[4]] : f[1];
    let mods = byType[f[3]];
    if (!mods[ns]) mods[ns] = { ns: ns, total: 0, weight: 0, items: [] };
    mods[ns].items.push([f[0], w, f[2]]);
    mods[ns].total += w;
  });
  Object.keys(byType).forEach((type) => {
    groups[type] = Object.keys(byType[type]).map((ns) => byType[type][ns]);
    groups[type].forEach((g) => (g.weight = Math.sqrt(g.total)));
    summary.push(`${type}: ${groups[type].map((g) => g.ns + "=" + g.items.length).join(", ")}`);
  });
  chestRulesCosmeticCache = groups;
  console.info(`[chestRules] cosmetics: ${found.length} wearable items in ${Date.now() - t0} ms, ${failed} failed (${summary.join("; ")})`);
  return groups;
};

// One entry of a list, by weight.
const chestRulesWeighted = (list, rnd, weightOf) => {
  let total = 0;
  let r = 0;
  let out = null;
  list.forEach((it) => (total += weightOf(it)));
  r = rnd.nextFloat() * total;
  list.some((it) => {
    r -= weightOf(it);
    out = it;
    return r < 0;
  });
  return out;
};

// One random cosmetic [id, weight, enchant], type first, then mod, then item, or null.
const chestRulesCosmetic = (context, rnd) => {
  let groups = chestRulesCosmeticGroups(context.getLevel());
  let types = Object.keys(groups).filter((type) => groups[type].length > 0);
  let type = null;
  if (!types.length) return null;
  type = chestRulesWeighted(types, rnd, (k) => CHEST_RULES.cosmeticTypes[k]);
  return chestRulesWeighted(chestRulesWeighted(groups[type], rnd, (g) => g.weight).items, rnd, (it) => it[1]);
};

const chestRulesCosmeticStack = (context, rnd, cosmetic) => {
  let s = Item.of(cosmetic[0], 1);
  if (!cosmetic[2]) return s;
  return $ChestRulesEnch.enchantItem(rnd, s, chestRulesInt(rnd, CHEST_RULES.combatEnchantLevels[0], CHEST_RULES.combatEnchantLevels[1]), context.getLevel().registryAccess(), $ChestRulesOptional.empty());
};

// Swaps each Simple Hats bag the table rolled for a cosmetic of any type. Returns the new ids.
const chestRulesSwapHatBags = (context, rnd, loot) => {
  let stacks = [];
  let ids = [];
  let i = 0;
  for (i = 0; i < loot.size(); i++) stacks.push(loot.get(i));
  if (!stacks.some((s) => String(s.getId()).startsWith("simplehats:hatbag_"))) return ids;
  stacks = stacks.map((s) => {
    let cosmetic = String(s.getId()).startsWith("simplehats:hatbag_") ? chestRulesCosmetic(context, rnd) : null;
    if (!cosmetic) return s;
    ids.push(cosmetic[0]);
    return chestRulesCosmeticStack(context, rnd, cosmetic);
  });
  loot.clear();
  stacks.forEach((s) => loot.addItem(s));
  return ids;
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
  chestRulesSwapHatBags(context, rnd, loot).forEach((id) => {
    clothingIds[id] = true;
    added.push(`hatbag -> ${id}`);
  });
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
      add(chestRulesCosmeticStack(context, rnd, cosmetic));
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
