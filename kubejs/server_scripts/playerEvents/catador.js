console.info("[SOCIETY] catador.js loaded");

// Catador tree (society:catador), shared by every profession.
// XP:
//   - first open of each loot container (Lootr stat lootr:looted_stat), given by
//     the puffish increase_stat source in categories/catador/experience.json;
//   - stepping into a chunk nobody has spent time around yet (CATADOR_CHUNK_XP);
//   - entering a structure the player had never been in (CATADOR_STRUCTURE_XP).
// A chunk counts as new while its inhabited time (ticks with a player within
// 128 blocks, kept by vanilla in the chunk data) is below
// CATADOR_NEW_CHUNK_TICKS. Rewarding it raises the inhabited time to that
// value, so each chunk pays once for the whole world. Discovered structures are
// kept per player in persistentData (CATADOR_STRUCTURES_KEY).
// Perks (stages from the tree nodes):
//   catador_rummage_<1..3>   chance of an extra portion of one item when a loot
//                            container is opened for the first time;
//   catador_keen_nose_<1|2>  better loot: chance of doubling the most valuable stack of a loot
//                            container opened for the first time (owner request, 2026-12-19).
// The Specialty, the talent and the pairs of the Scavenger profession are in
// startup_scripts/professions/talentsScavenger.js (global.scavengerLoot).

const CATADOR_TREE = "catador";
const CATADOR_CHECK_TICKS = 40;
const CATADOR_NEW_CHUNK_TICKS = 2400;
const CATADOR_CHUNK_XP = 3;
const CATADOR_STRUCTURE_XP = 50;
const CATADOR_RUMMAGE_CHANCE = [0.2, 0.35, 0.5];
const CATADOR_KEEN_NOSE_CHANCE = [0.25, 0.5];
const $CatadorResourceLocation = Java.loadClass("net.minecraft.resources.ResourceLocation");
const CATADOR_LOOTED_STAT = $CatadorResourceLocation.fromNamespaceAndPath("lootr", "looted_stat");
const CATADOR_LOOTED_KEY = "catadorLooted";
const CATADOR_STRUCTURES_KEY = "catadorStructures";
const CATADOR_PLAYER_SLOTS = 36;
const $CatadorRegistries = Java.loadClass("net.minecraft.core.registries.Registries");

const catadorPerkChance = (player, perk, chances) => {
  for (let tier = chances.length; tier > 0; tier--) {
    if (player.stages.has(`catador_${perk}_${tier}`)) return chances[tier - 1];
  }
  return 0;
};

// Sell value of the whole stack; 0 for items the pack does not price.
const catadorStackValue = (stack) => {
  let trade = global.trades.get(String(stack.id));
  let value = trade ? Number(trade.value) : 0;
  return isNaN(value) ? 0 : value * stack.getCount();
};

// The custom stat registry looks values up by identity, so a new ResourceLocation equal to the
// Lootr id has no key (NPE in Stat.buildName). Use the instance Lootr registered.
const $CatadorBuiltInRegistries = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
const catadorLootedStatId = () => $CatadorBuiltInRegistries.CUSTOM_STAT.get(CATADOR_LOOTED_STAT);

const catadorLootedCount = (player) => {
  let id = catadorLootedStatId();
  return id ? player.stats.get(id) : 0;
};

// Container slots with and without items, without the player's own slots.
const catadorLootSlots = (menu) => {
  let found = { filled: [], empty: [] };
  let size = menu.slots.size() - CATADOR_PLAYER_SLOTS;
  for (let i = 0; i < size; i++) {
    let slot = menu.slots.get(i);
    if (slot.hasItem()) found.filled.push(slot);
    else found.empty.push(slot);
  }
  return found;
};

// Puts count more of the item into an empty slot of the container, or into the player's
// inventory when it is full.
const catadorAddLoot = (player, menu, slots, source, count) => {
  let bonus = source.copy();
  bonus.setCount(count);
  let target = slots.empty.find((slot) => slot.mayPlace(bonus));
  if (target) target.set(bonus);
  else player.give(bonus);
  menu.broadcastChanges();
};

// Wearables come only once per player (loot/uniqueCosmetics.js), so they are never doubled.
const catadorCanDouble = (player, stack) => typeof chestRulesWearable !== "function" || !chestRulesWearable(String(stack.getId()), player.level);

// Extra portion: half (rounded up) of a random stack.
const catadorRummage = (player, menu) => {
  let slots = catadorLootSlots(menu);
  let sources = slots.filled.filter((slot) => catadorCanDouble(player, slot.getItem()));
  if (sources.length === 0) return;
  let source = sources[Math.floor(Math.random() * sources.length)].getItem();
  catadorAddLoot(player, menu, slots, source, Math.max(1, Math.ceil(source.getCount() / 2)));
};

// Better loot: doubles the most valuable stack. Gear and relics do not stack, so they are skipped.
const catadorKeenNose = (player, menu) => {
  let slots = catadorLootSlots(menu);
  let best = null;
  let bestValue = 0;
  slots.filled.forEach((slot) => {
    let stack = slot.getItem();
    let value = stack.getMaxStackSize() > 1 && catadorCanDouble(player, stack) ? catadorStackValue(stack) : 0;
    if (value <= bestValue) return;
    best = stack;
    bestValue = value;
  });
  if (best) catadorAddLoot(player, menu, slots, best, best.getCount());
};

PlayerEvents.loggedIn((e) => {
  let player = e.player;
  if (!player || player.isFake()) return;
  // Baseline so loot opened before this tree existed does not count.
  if (!player.persistentData.contains(CATADOR_LOOTED_KEY)) {
    player.persistentData.putInt(CATADOR_LOOTED_KEY, catadorLootedCount(player));
  }
});

// Lootr raises the stat before it opens the menu, so a higher value here means
// this container was just looted for the first time by this player.
PlayerEvents.inventoryOpened((e) => {
  let player = e.player;
  if (!player || player.isFake()) return;
  try {
    let looted = catadorLootedCount(player);
    let known = player.persistentData.getInt(CATADOR_LOOTED_KEY);
    if (looted <= known) return;
    player.persistentData.putInt(CATADOR_LOOTED_KEY, looted);
    if (Math.random() < catadorPerkChance(player, "keen_nose", CATADOR_KEEN_NOSE_CHANCE)) {
      catadorKeenNose(player, e.inventoryContainer);
    }
    if (Math.random() < catadorPerkChance(player, "rummage", CATADOR_RUMMAGE_CHANCE)) {
      catadorRummage(player, e.inventoryContainer);
    }
    if (global.rollSpecialty(player, "catador", "find_extra")) catadorRummage(player, e.inventoryContainer);
    global.scavengerLoot(player, e.inventoryContainer, catadorLootSlots(e.inventoryContainer).filled.map((slot) => slot.getItem()));
  } catch (err) {
    console.error(`[catador] loot perk failed: ${err}`);
  }
});

// Mastery stays out (last argument of giveExperience), so the profession boost is applied here.
const catadorXp = (player, xp) => global.professionBoostedXp(player, CATADOR_TREE, xp);

const catadorCheckChunk = (server, player, level, pos) => {
  let chunk = level.getChunkAt(pos);
  if (chunk.getInhabitedTime() >= CATADOR_NEW_CHUNK_TICKS) return;
  chunk.setInhabitedTime(CATADOR_NEW_CHUNK_TICKS);
  chunk.setUnsaved(true);
  global.giveExperience(server, player, CATADOR_TREE, catadorXp(player, CATADOR_CHUNK_XP), true);
};

const catadorCheckStructures = (server, player, level, pos) => {
  let manager = level.structureManager();
  let found = manager.getAllStructuresAt(pos);
  if (found.isEmpty()) return;
  let registry = level.registryAccess().registryOrThrow($CatadorRegistries.STRUCTURE);
  let known = player.persistentData.getCompound(CATADOR_STRUCTURES_KEY);
  let added = 0;
  let it = found.keySet().iterator();
  while (it.hasNext()) {
    let structure = it.next();
    let start = manager["getStructureWithPieceAt(net.minecraft.core.BlockPos,net.minecraft.world.level.levelgen.structure.Structure)"](pos, structure);
    if (!start || !start.isValid()) continue;
    let chunkPos = start.getChunkPos();
    let key = `${level.dimension}|${registry.getKey(structure)}|${chunkPos.x},${chunkPos.z}`;
    if (known.contains(key)) continue;
    known.putBoolean(key, true);
    added++;
  }
  if (added === 0) return;
  player.persistentData.put(CATADOR_STRUCTURES_KEY, known);
  global.giveExperience(server, player, CATADOR_TREE, catadorXp(player, CATADOR_STRUCTURE_XP * added), true);
};

PlayerEvents.tick((e) => {
  let player = e.player;
  if (!player || player.isFake() || player.isSpectator()) return;
  if (global.playerTicks(player) % CATADOR_CHECK_TICKS != 0) return;
  let server = e.server;
  let level = player.level;
  let pos = player.blockPosition();
  try {
    catadorCheckChunk(server, player, level, pos);
    catadorCheckStructures(server, player, level, pos);
  } catch (err) {
    console.error(`[catador] exploration check failed: ${err}`);
  }
});
