console.info("[SOCIETY] updateBountyBoard.js loaded");

// The decrees of a bounty board follow the player who opens it: one decree per
// profession the player follows (professionGlobals.js), or the current season's
// decree when the player has no profession. Every decree stack on the board is
// rewritten, including blank ones, so Bountiful never reveals its own decrees
// (mob and village objectives) from nearby villagers.
// 1.21.1: item stacks inside block entity NBT keep their data under "components"
// (not "tag"), and Bountiful 8 stores the decree ids in the
// "bountiful:decree_data" component ({ids: [...]}).
const PROFESSION_DECREES = {
  farmer: "farming",
  rancher: "husbandry",
  fisher: "fishing",
  winemaker: "vinicultura",
  cook: "cooking",
};

const bountyDecreesFor = (player, level) => {
  let ids = [];
  global.getProfessions(player).forEach((id) => {
    if (PROFESSION_DECREES[id] && ids.indexOf(PROFESSION_DECREES[id]) < 0) {
      ids.push(PROFESSION_DECREES[id]);
    }
  });
  if (ids.length === 0) ids.push(global.getSeasonFromLevel(level));
  return ids;
};

// Bounties generated before the native decrees were excluded (kill zombies, mine ores) stay on a
// board until they expire. Every paper whose objectives come from no pool of the pack's decrees is
// marked as expired here, so Bountiful removes it on its next upkeep (every second) and the free
// slot is refilled from the current decrees.
const $BoardItemStack = Java.loadClass("net.minecraft.world.item.ItemStack");
const $BoardBountyInfo = Java.loadClass("io.ejekta.bountiful.components.BountyInfo");
const $BoardDecreeData = Java.loadClass("io.ejekta.bountiful.components.DecreeData");
const $BoardIdSet = Java.loadClass("java.util.LinkedHashSet");
const $BoardContent = Java.loadClass("io.ejekta.bountiful.content.BountifulContent").INSTANCE;
let boardAllowedObjectives = null;

// Rewrites one decree stack in place and returns true when its ids changed.
// 1.21.1: String(stack.id) of a raw NBT compound keeps the quotes, so the old check never matched
// "bountiful:decree" and boards kept the native 'armorer' decree, which config/bountiful excludes.
// Every refill then failed with "REWARDs are empty" and the board stayed empty (2026-12-13).
// Read the entry as an ItemStack (like the bounty papers) and set the typed DecreeData component.
const rewriteDecreeStack = (provider, tag, ids) => {
  let stack = $BoardItemStack.parseOptional(provider, tag);
  let stored, storedIds, same, rank, idSet, data, saved;
  if (stack.isEmpty() || String(stack.id) !== "bountiful:decree") return false;
  stored = stack.get($BoardContent.getDECREE_DATA());
  storedIds = stored ? stored.ids() : null;
  rank = stored ? Number(stored.rank()) : 1;
  same =
    storedIds !== null &&
    storedIds.size() === ids.length &&
    ids.every((id) => storedIds.contains(id));
  if (same) return false;
  idSet = new $BoardIdSet();
  ids.forEach((id) => idSet.add(id));
  data = new $BoardDecreeData(idSet, rank);
  stack.set($BoardContent.getDECREE_DATA(), data);
  saved = stack.save(provider);
  tag.put("components", saved.get("components"));
  return true;
};

const boardAllowedObjectiveSet = () => {
  if (boardAllowedObjectives) return boardAllowedObjectives;
  boardAllowedObjectives = {};
  $BoardContent.getDecrees().forEach((decree) => {
    decree.getAllObjectiveEntries().forEach((entry) => {
      boardAllowedObjectives[String(entry.getContent())] = true;
    });
  });
  return boardAllowedObjectives;
};

// Daily reset, as in the 1.20.1 pack: the first click on a board each in-game day expires every
// paper on it, and BOARD_REFILL_DELAY ticks later (after Bountiful's 5 s expiry sweep) the board's
// "lastUpdated" is moved back so its next upkeep runs the maximum catch-up (21 updates) and fills
// it again from the current decrees. BOARD_UPDATE_TICKS mirrors updateFrequencySecs (45 s) in
// config/bountiful/bountiful.json. The day of each board lives in the server's persistent data.
const BOARD_DAY_KEY = "pipinhaBountyBoardDays";
const BOARD_UPDATE_TICKS = 45 * 20;
const BOARD_REFILL_DELAY = 120;

// Returns how many papers were expired (all of them when expireAll, else only the foreign ones);
// edits the bounty_inv item tags in place.
const expireForeignBounties = (level, items, expireAll) => {
  let allowed = boardAllowedObjectiveSet();
  let provider = level.registryAccess();
  let expired = 0;
  let index, tag, stack, objs, info, foreign, saved;
  for (index = 0; index < items.length; index++) {
    tag = items[index];
    stack = $BoardItemStack.parseOptional(provider, tag);
    if (stack.isEmpty() || String(stack.id) !== "bountiful:bounty") continue;
    objs = stack.get($BoardContent.getBOUNTY_OBJS());
    info = stack.get($BoardContent.getBOUNTY_INFO());
    if (!objs || !info) continue;
    foreign = !!expireAll;
    objs.forEach((entry) => {
      if (!allowed[String(entry.getContent())]) foreign = true;
    });
    if (!foreign) continue;
    stack.set($BoardContent.getBOUNTY_INFO(), new $BoardBountyInfo(info.rarity(), 0, 0, info.timePickedUp(), null, null, info.targetRatio()));
    saved = stack.save(provider);
    tag.put("components", saved.get("components"));
    expired++;
  }
  return expired;
};

BlockEvents.rightClicked("bountiful:bountyboard", (e) => {
  let level = e.level;
  let block = e.block;
  let player = e.player;
  let blockNbt, inv, decrees, ids, index;
  let hasChanged = false;
  let decreesChanged = false;
  let refresh = false;
  let expiredCount = 0;
  let server = e.server;
  let day = 0;
  let boardKey = "";
  let boardDays = null;
  let resetToday = false;
  if (!player) return;
  blockNbt = block.getEntityData();
  inv = blockNbt ? blockNbt.decree_inv : null;
  if (!inv || !inv.Items) return;
  decrees = inv.Items;
  ids = bountyDecreesFor(player, level);
  for (index = 0; index < decrees.length; index++) {
    try {
      if (rewriteDecreeStack(level.registryAccess(), decrees[index], ids)) {
        decreesChanged = true;
        hasChanged = true;
      }
    } catch (err) {
      console.error(`[bountyboard] decree rewrite failed: ${err}`);
    }
  }
  if (decreesChanged) {
    console.info(`[bountyboard] decree set to ${ids.join(",")} at ${block.x},${block.y},${block.z}`);
  }
  day = Number(global.getDay(level));
  boardKey = `${level.dimension}|${block.x},${block.y},${block.z}`;
  boardDays = server.persistentData.getCompound(BOARD_DAY_KEY);
  resetToday = Number(boardDays.getInt(boardKey)) !== day;
  // A decree change starts a fresh set of papers right away: the old ones come from the previous
  // decree (or from the removed native decrees) and would never refill.
  refresh = resetToday || decreesChanged;
  if (refresh) {
    boardDays.putInt(boardKey, day);
    server.persistentData.put(BOARD_DAY_KEY, boardDays);
  }
  if (blockNbt.bounty_inv && blockNbt.bounty_inv.Items) {
    try {
      expiredCount = expireForeignBounties(level, blockNbt.bounty_inv.Items, refresh);
    } catch (err) {
      console.error(`[bountyboard] foreign bounty cleanup failed: ${err}`);
    }
    if (expiredCount > 0) {
      let reason = resetToday ? "daily reset" : "decree change";
      console.info(`[bountyboard] expired ${expiredCount} bounties (${reason}, day ${day}) at ${block.x},${block.y},${block.z}`);
      hasChanged = true;
    }
  }
  if (refresh) {
    server.scheduleInTicks(BOARD_REFILL_DELAY, () => {
      let nbt = null;
      if (String(block.id) !== "bountiful:bountyboard") return;
      nbt = block.getEntityData();
      if (!nbt) return;
      nbt.putLong("lastUpdated", Number(level.getLevelData().getGameTime()) - 21 * BOARD_UPDATE_TICKS);
      global.setBlockEntityData(block, nbt);
      console.info(`[bountyboard] refill scheduled at ${block.x},${block.y},${block.z}`);
    });
  }
  if (hasChanged) {
    global.setBlockEntityData(block, blockNbt);
  }
});
