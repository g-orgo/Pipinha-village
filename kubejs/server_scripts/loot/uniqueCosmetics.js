// priority: -19
console.info("[SOCIETY] uniqueCosmetics.js loaded");

// Each wearable comes out of random loot only once per player (owner request, 2026-12-30):
// - a piece the player already found or owns never comes again; a table that rolls it gives a piece the
//   player does not have yet. With every piece found, no cosmetic comes;
// - with a piece of an outfit found, half of the cosmetic rolls go to the missing pieces of the started outfits.
// Wearable = the list of chestRulesLoot.js (Curios and armor slots). Different colors are different pieces.
// Covers chests (chestRulesLoot.js), dig spots, fishing and its boxes, archaeology, vaults, gifts, mob drops,
// hat bags and the quest cosmetic. Shops, crafting and named gifts are the player's choice and are not random.
// "Found" is kept per player, in the persistent data: what loot gave, what entered the inventory by any
// means, what is worn and what sits in a container the player opened. Diagnostic log: [uniqueCosmetics].
const $UniqueParams = Java.loadClass("net.minecraft.world.level.storage.loot.parameters.LootContextParams");
const $UniqueCurios = Java.loadClass("top.theillusivec4.curios.api.CuriosApi");
const $UniqueCosArmor = Java.loadClass("lain.mods.cos.api.CosArmorAPI");
const $UniquePos = Java.loadClass("net.minecraft.core.BlockPos");
const $UniqueItemReward = Java.loadClass("dev.ftb.mods.ftbquests.quest.reward.ItemReward");

const UNIQUE_COSMETICS = {
  debug: true,
  key: "pipinhaCosmeticsFound",
  // share of the cosmetic rolls that go to started outfits
  setChance: 0.5,
  // climate clothes: weight multiplier of the missing pieces of started outfits
  setWeight: 5,
  digSpot: "littlejoys:dig_spot",
  boxTables: ["aquaculture:box/box", "aquaculture:box/lockbox", "aquaculture:box/treasure_chest", "aquaculture:box/neptunes_bounty"],
  // only looks, no powers: dig spots, fishing boxes and quests draw from these
  looksTables: "kubejs/data/society/loot_table/cosmetic/",
  questReward: "4E1B7C93A6D20F58",
  questTypes: { clothes: 55, hat: 25, accessory: 20 },
  // Outfits whose ids do not share a prefix before helmet/chestplate/leggings/boots (those are matched by
  // name). "{color}" makes one outfit per dye color.
  sets: [
    ["etcetera:{color}_sweater", "etcetera:{color}_hat"],
    ["etcetera:trader_hood", "etcetera:trader_robe"],
    ["sewingkit:wool_hat", "sewingkit:wool_shirt", "sewingkit:wool_pants", "sewingkit:wool_shoes"],
    ["kaleidoscope_cookery:straw_hat", "kaleidoscope_cookery:straw_hat_flower", "kaleidoscope_cookery:farmer_chest_plate", "kaleidoscope_cookery:farmer_leggings", "kaleidoscope_cookery:farmer_boots"],
    ["candlelight:cooking_hat", "candlelight:chefs_jacket", "candlelight:chefs_pants", "candlelight:chefs_boots"],
    ["candlelight:necktie", "candlelight:shirt", "candlelight:formal_shirt", "candlelight:trousers_and_vest"],
    ["candlelight:flower_crown", "candlelight:dress"],
    ["brewery:brewfest_hat", "brewery:brewfest_regalia", "brewery:brewfest_trousers", "brewery:brewfest_boots"],
    ["brewery:brewfest_hat_red", "brewery:brewfest_blouse", "brewery:brewfest_dress", "brewery:brewfest_shoes"],
    ["vinery:straw_hat", "vinery:winemaker_apron", "vinery:winemaker_leggings", "vinery:winemaker_boots"],
    ["beachparty:beach_hat", "beachparty:sunglasses", "beachparty:trunks", "beachparty:bikini", "beachparty:crocs", "beachparty:swim_wings"],
    ["faunaandorchestra:baseball_cap", "faunaandorchestra:baseball_jacket"],
    ["faunaandorchestra:santa_hat", "faunaandorchestra:santa_costume"],
    ["faunaandorchestra:top_hat", "faunaandorchestra:tailcoat", "faunaandorchestra:tuxedo", "faunaandorchestra:white_tuxedo"],
    ["parcool:traceur_gloves", "parcool:traceur_boots"],
  ],
};

const uniqueState = { found: {}, fresh: {}, opener: null, sets: null, looks: null, warned: {} };

const uniqueWarn = (where, err) => {
  if (uniqueState.warned[where]) return;
  uniqueState.warned[where] = true;
  console.warn(`[uniqueCosmetics] ${where} failed: ${err}`);
};

const uniqueIsPlayer = (entity) => !!entity && entity.isPlayer() && !entity.isFake();

const uniqueTick = (player) => Number(player.server.getTickCount());

const uniqueCanonical = (id) => (global.canonicalItems && global.canonicalItems[id] ? String(global.canonicalItems[id]) : id);

// { id: true } of everything the player already found.
const uniqueFound = (player) => {
  let uuid = "";
  let out = {};
  if (!player) return out;
  uuid = String(player.uuid);
  if (uniqueState.found[uuid]) return uniqueState.found[uuid];
  String(player.persistentData.getString(UNIQUE_COSMETICS.key) || "").split(";").forEach((id) => {
    if (id.length) out[id] = true;
  });
  uniqueState.found[uuid] = out;
  return out;
};

// Records the pieces; fresh = just rolled, so a second loot modifier on the same roll keeps them.
const uniqueMark = (player, ids, fresh, source) => {
  let found = uniqueFound(player);
  let news = ids.filter((id) => !found[id]);
  let uuid = String(player.uuid);
  let tick = uniqueTick(player);
  if (fresh) {
    if (!uniqueState.fresh[uuid] || uniqueState.fresh[uuid].tick !== tick) uniqueState.fresh[uuid] = { tick: tick, ids: {} };
    ids.forEach((id) => (uniqueState.fresh[uuid].ids[id] = true));
  }
  if (!news.length) return;
  news.forEach((id) => (found[id] = true));
  player.persistentData.putString(UNIQUE_COSMETICS.key, Object.keys(found).join(";"));
  if (UNIQUE_COSMETICS.debug) console.info(`[uniqueCosmetics] ${player.getName().getString()} ${source}: ${news.join(", ")} (${Object.keys(found).length} found)`);
};

const uniqueIsFresh = (player, id) => {
  let fresh = uniqueState.fresh[String(player.uuid)];
  return !!fresh && fresh.tick === uniqueTick(player) && !!fresh.ids[id];
};

// { id: outfit } of the listed outfits.
const uniqueSetIndex = () => {
  let out = {};
  if (uniqueState.sets) return uniqueState.sets;
  UNIQUE_COSMETICS.sets.forEach((pieces, n) => {
    let colors = pieces[0].indexOf("{color}") >= 0 ? CHEST_RULES.colors : [""];
    colors.forEach((c) => pieces.forEach((id) => (out[id.replace("{color}", c)] = `${n}${c}`)));
  });
  uniqueState.sets = out;
  return out;
};

const uniqueSetOf = (id) => {
  let listed = uniqueSetIndex()[id];
  let match = null;
  if (listed) return listed;
  match = /^(.+)_(helmet|chestplate|leggings|boots)$/.exec(id);
  return match ? match[1] : null;
};

// { outfit: true } of the outfits the player has a piece of.
const uniqueStartedSets = (found) => {
  let out = {};
  Object.keys(found).forEach((id) => {
    let set = uniqueSetOf(id);
    if (set) out[set] = true;
  });
  return out;
};

const uniqueInStartedSet = (id, started) => {
  let set = uniqueSetOf(id);
  return !!set && !!started[set];
};

// One cosmetic [id, weight, combat] the player does not have, or null: started outfits first (setChance),
// then type, mod and item. taken = ids already in this loot.
const uniquePick = (groups, typeWeights, found, taken, rnd) => {
  let gearAllowed = rareGearRoll(rnd);
  let started = uniqueStartedSets(found);
  let mates = [];
  let byType = {};
  let types = [];
  let type = null;
  Object.keys(typeWeights).forEach((k) => {
    byType[k] = [];
    (groups[k] || []).forEach((g) => {
      let items = g.items.filter((it) => !found[it[0]] && !taken[it[0]] && (gearAllowed || !it[2]));
      let total = 0;
      if (!items.length) return;
      items.forEach((it) => {
        total += it[1];
        if (!it[2] && uniqueInStartedSet(it[0], started)) mates.push(it);
      });
      byType[k].push({ weight: Math.sqrt(total), items: items });
    });
    if (byType[k].length) types.push(k);
  });
  if (mates.length && rnd.nextFloat() < UNIQUE_COSMETICS.setChance) return chestRulesWeighted(mates, rnd, (it) => it[1]);
  if (!types.length) return null;
  type = chestRulesWeighted(types, rnd, (k) => typeWeights[k]);
  return chestRulesWeighted(chestRulesWeighted(byType[type], rnd, (g) => g.weight).items, rnd, (it) => it[1]);
};

// The society:cosmetic tables in the shape uniquePick reads.
const uniqueLooks = () => {
  let out = {};
  if (uniqueState.looks) return uniqueState.looks;
  ["clothes", "hat", "accessory"].forEach((type) => {
    let items = [];
    let entries = JsonIO.readJson(`${UNIQUE_COSMETICS.looksTables}${type}.json`).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries");
    let entry = null;
    let id = "";
    let i = 0;
    for (i = 0; i < entries.size(); i++) {
      entry = entries.get(i).getAsJsonObject();
      id = String(entry.get("name").getAsString());
      if (Item.exists(id)) items.push([id, entry.has("weight") ? Number(entry.get("weight").getAsInt()) : 1, false]);
    }
    out[type] = [{ items: items }];
  });
  uniqueState.looks = out;
  return out;
};

// Who the loot is for: { player, mark }. mark is false when nobody is opening it (a mob that carries a
// chest, for example): the nearest player's record filters the roll, but the piece only counts when taken.
const uniqueFinder = (context) => {
  let entity = context.getParamOrNull($UniqueParams.THIS_ENTITY);
  let killer = context.getParamOrNull($UniqueParams.LAST_DAMAGE_PLAYER);
  let origin = context.getParamOrNull($UniqueParams.ORIGIN);
  let opener = uniqueState.opener;
  let near = null;
  let players = null;
  if (uniqueIsPlayer(entity)) return { player: entity, mark: true };
  if (entity && typeof entity.getPlayerOwner === "function" && uniqueIsPlayer(entity.getPlayerOwner())) return { player: entity.getPlayerOwner(), mark: true };
  if (uniqueIsPlayer(killer)) return { player: killer, mark: true };
  if (!entity && !origin && opener && opener.tick === uniqueTick(opener.player)) return { player: opener.player, mark: true };
  if (origin) {
    origin = $UniquePos.containing(origin);
    near = context.getLevel()["getNearestPlayer(double,double,double,double,boolean)"](origin.getX(), origin.getY(), origin.getZ(), -1, false);
  }
  if (!uniqueIsPlayer(near)) {
    players = context.getLevel().getServer().getPlayerList().getPlayers();
    near = players.size() ? players.get(0) : null;
  }
  return { player: near, mark: false };
};

// Swaps every wearable of the loot that the player already found, and hat bags when swapBags, for a piece
// they do not have. Returns the ids of the cosmetics now in the loot.
const uniqueSweep = global.timed("uniqueCosmetics", (context, loot, who, groups, typeWeights, swapBags) => {
  let level = context.getLevel();
  let rnd = context.getRandom();
  let found = uniqueFound(who.player);
  let taken = {};
  let out = [];
  let changed = false;
  let swaps = [];
  let stacks = [];
  let i = 0;
  for (i = 0; i < loot.size(); i++) stacks.push(loot.get(i));
  stacks.forEach((stack) => {
    let id = uniqueCanonical(String(stack.getId()));
    let bag = id.startsWith("simplehats:hatbag_");
    let entry = bag ? null : chestRulesWearable(id, level);
    let pick = null;
    // combat armor follows rareGearLoot.js
    if (bag ? !swapBags : !entry || entry[2]) {
      out.push(stack);
      return;
    }
    if (!bag && !taken[id] && (!found[id] || (who.player && uniqueIsFresh(who.player, id)))) {
      if (stack.getCount() > 1) stack.setCount(1);
      taken[id] = true;
      out.push(stack);
      return;
    }
    changed = true;
    pick = uniquePick(groups(), typeWeights, found, taken, rnd);
    swaps.push(`${id} -> ${pick ? pick[0] : "nothing"}`);
    if (!pick) return;
    taken[pick[0]] = true;
    out.push(chestRulesCosmeticStack(context, rnd, pick));
  });
  if (changed) {
    loot.clear();
    out.forEach((s) => loot.addItem(s));
    if (UNIQUE_COSMETICS.debug) console.info(`[uniqueCosmetics] swapped ${swaps.join(", ")}`);
  }
  if (who.mark && Object.keys(taken).length) uniqueMark(who.player, Object.keys(taken), true, "loot");
  return Object.keys(taken);
});

LootJS.modifiers((e) => {
  let sweep = (groups) => (context, loot) => {
    try {
      uniqueSweep(context, loot, uniqueFinder(context), groups || (() => chestRulesCosmeticGroups(context.getLevel())), CHEST_RULES.cosmeticTypes, false);
    } catch (err) {
      console.error(`[uniqueCosmetics] loot failed: ${err}`);
    }
  };
  // chests are swept by chestRulesLoot.js
  [LootType.FISHING, LootType.ARCHAEOLOGY, LootType.VAULT, LootType.GIFT, LootType.ENTITY].forEach((type) => {
    e.addTableModifier(type).customAction(sweep(null));
  });
  e.addBlockModifier(UNIQUE_COSMETICS.digSpot).customAction(sweep(uniqueLooks));
  UNIQUE_COSMETICS.boxTables.forEach((table) => {
    e.addTableModifier(table).customAction(sweep(uniqueLooks));
  });
});

// Hat bags and fishing boxes roll without telling who opened them.
ItemEvents.rightClicked((e) => {
  let id = String(e.item.id);
  if (!id.startsWith("simplehats:hatbag_") && !id.startsWith("aquaculture:")) return;
  if (e.level.isClientSide()) return;
  uniqueState.opener = { player: e.player, tick: uniqueTick(e.player), bag: id.startsWith("simplehats:") };
});

// The hat a bag drops when opened.
EntityEvents.spawned("minecraft:item", (e) => {
  let opener = uniqueState.opener;
  let id = "";
  let found = null;
  let groups = null;
  let pick = null;
  if (!opener || !opener.bag) return;
  try {
    if (opener.tick !== uniqueTick(opener.player)) {
      uniqueState.opener = null;
      return;
    }
    id = String(e.entity.getItem().getId());
    if (!id.startsWith("simplehats:") || id.startsWith("simplehats:hatbag_") || !chestRulesWearable(id, e.level)) return;
    found = uniqueFound(opener.player);
    if (found[id]) {
      groups = chestRulesCosmeticGroups(e.level);
      // another hat of the mod, or any cosmetic once every hat was found
      pick = uniquePick({ hat: groups.hat.filter((g) => g.ns === "simplehats") }, { hat: 1 }, found, {}, e.level.getRandom());
      if (!pick) pick = uniquePick(groups, CHEST_RULES.cosmeticTypes, found, {}, e.level.getRandom());
      if (!pick) {
        e.cancel();
        return;
      }
      id = pick[0];
      e.entity.setItem(pick[2] ? rareGearEnchant(Item.of(id, 1), e.level.getRandom(), e.level) : Item.of(id, 1));
    }
    uniqueMark(opener.player, [id], false, "hat bag");
  } catch (err) {
    console.error(`[uniqueCosmetics] hat bag failed: ${err}`);
  }
});

// The cosmetic of the quests (config/ftbquests/quests/reward_tables/quest_cosmetic.snbt).
FTBQuestsEvents.customReward(UNIQUE_COSMETICS.questReward, (e) => {
  let player = e.player;
  let rnd = player.getRandom();
  let found = uniqueFound(player);
  let pick = uniquePick(uniqueLooks(), UNIQUE_COSMETICS.questTypes, found, {}, rnd);
  if (!pick) pick = uniquePick(chestRulesCosmeticGroups(player.level), UNIQUE_COSMETICS.questTypes, found, {}, rnd);
  if (!pick) return;
  // through the mod's own item reward, for the same toast
  new $UniqueItemReward(0, e.reward.getQuest(), chestRulesCosmeticStack({ getLevel: () => player.level }, rnd, pick), 1).claim(player, e.notify);
  uniqueMark(player, [pick[0]], false, "quest");
});

// Whatever enters the inventory counts as found.
PlayerEvents.inventoryChanged((e) => {
  let id = "";
  if (!e.item || e.item.isEmpty()) return;
  id = uniqueCanonical(String(e.item.id));
  if (uniqueFound(e.player)[id]) return;
  if (chestRulesWearable(id, e.player.level)) uniqueMark(e.player, [id], false, "inventory");
});

const uniqueMarkStacks = (player, stacks, source) => {
  let ids = {};
  stacks.forEach((stack) => {
    let id = "";
    if (!stack || stack.isEmpty()) return;
    id = uniqueCanonical(String(stack.getId()));
    if (chestRulesWearable(id, player.level)) ids[id] = true;
  });
  uniqueMark(player, Object.keys(ids), false, source);
};

// Wardrobes and chests filled before this rule existed count once opened.
PlayerEvents.inventoryOpened((e) => {
  let stacks = [];
  try {
    // market listings and other display slots cannot be picked up
    e.inventoryContainer.slots.forEach((slot) => {
      if (slot.hasItem() && slot.mayPickup(e.player)) stacks.push(slot.getItem());
    });
    uniqueMarkStacks(e.player, stacks, "container");
  } catch (err) {
    uniqueWarn("container scan", err);
  }
});

const uniqueHandlerStacks = (handler) => {
  let out = [];
  let i = 0;
  for (i = 0; i < handler.getSlots(); i++) out.push(handler.getStackInSlot(i));
  return out;
};

// What is already worn in Curios and Cosmetic Armor.
PlayerEvents.loggedIn((e) => {
  let player = e.player;
  let inv = null;
  let stacks = [];
  delete uniqueState.found[String(player.uuid)];
  try {
    inv = $UniqueCurios.getCuriosInventory(player);
    if (inv.isPresent()) {
      inv.get().getCurios().values().forEach((handler) => {
        stacks = stacks.concat(uniqueHandlerStacks(handler.getStacks()), uniqueHandlerStacks(handler.getCosmeticStacks()));
      });
    }
    stacks = stacks.concat(uniqueHandlerStacks($UniqueCosArmor.getCAStacks(player.uuid)));
  } catch (err) {
    uniqueWarn("worn scan", err);
  }
  uniqueMarkStacks(player, stacks, "worn");
});
