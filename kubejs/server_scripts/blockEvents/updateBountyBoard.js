console.info("[SOCIETY] updateBountyBoard.js loaded");

// The decrees of a bounty board follow the player who opens it: one decree per
// profession the player follows (professionGlobals.js), or the current season's
// decree when the player has no profession. Every decree stack on the board is
// rewritten, including blank ones, so Bountiful never reveals its own decrees
// (mob and village objectives) from nearby villagers.
// Bountiful 8 keeps the ids in the item's "bountiful:decree_data" component, seen in NBT as
// components -> "bountiful:decree_data" -> { ids: ["farming"] } (1.21.1 item NBT uses
// "components", not "tag"). The tag is read and written directly: String(stack.id) of a raw
// NBT tag keeps the quotes ("bountiful:decree"), and ItemStack#set converts JS values to JSON,
// which fails for the Java DecreeData ("Unsure how to convert 'DecreeData(...)' to JSON!",
// 2026-12-14). Only "ids" is replaced, so the decree rank survives.
const PROFESSION_DECREES = {
  farmer: "farming",
  rancher: "husbandry",
  fisher: "fishing",
  winemaker: "vinicultura",
  cook: "cooking",
  blacksmith: "smithing",
  scavenger: "scavenging",
};

const bountyDecreesFor = (player, level) => {
  let ids = [];
  global.getProfessions(player).forEach((id) => {
    if (PROFESSION_DECREES[id] && ids.indexOf(PROFESSION_DECREES[id]) < 0) {
      ids.push(PROFESSION_DECREES[id]);
    }
  });
  if (ids.length === 0) ids.push(global.getSeasonFromLevel(level));
  // Demand of the week (startup_scripts/professions/demand.js): the id changes once a week, so the
  // "decree changed" path below refreshes the board on the first click of the new week.
  let trades = global.getProfessions(player);
  if (trades.length === 0) trades = [global.weeklyDemandOpenTrade(level)];
  trades.forEach((id) => ids.push(global.weeklyDemandDecree(level, id)));
  return ids;
};

const $BoardListTag = Java.loadClass("net.minecraft.nbt.ListTag");
const $BoardStringTag = Java.loadClass("net.minecraft.nbt.StringTag");
const DECREE_DATA_ID = "bountiful:decree_data";
// Tag type id of a string inside a ListTag.
const STRING_TAG = 8;
// Tag type id of a compound inside a ListTag.
const COMPOUND_TAG = 10;

const decreeDataOf = (tag) => tag.getCompound("components").getCompound(DECREE_DATA_ID);

// Ids of the decrees currently written on a decree stack.
const storedDecreeIds = (tag) => {
  let ids = [];
  let list = decreeDataOf(tag).getList("ids", STRING_TAG);
  for (let index = 0; index < list.size(); index++) ids.push(String(list.getString(index)));
  return ids;
};

const sameIds = (stored, ids) =>
  stored.length === ids.length && ids.every((id) => stored.indexOf(id) >= 0);

// Writes the ids on a decree stack, keeping every other field of the component (rank).
const writeDecreeIds = (tag, ids) => {
  let components = tag.getCompound("components");
  let data = components.getCompound(DECREE_DATA_ID);
  let list = new $BoardListTag();
  // ListTag only implements add(int, Tag) (1.21.1): the single-argument add comes from AbstractList.
  ids.forEach((id, slot) => list.add(slot, $BoardStringTag.valueOf(id)));
  data.put("ids", list);
  components.put(DECREE_DATA_ID, data);
  tag.put("components", components);
};

// Daily reset, as in the 1.20.1 pack: the first click on a board each in-game day drops every paper on
// it and moves the board's "lastUpdated" back, so the maximum catch-up (21 updates) fills it again from
// the current decrees. BountyBoardMixin (pipinha_society) runs that catch-up before the screen opens and
// keeps the papers still while somebody reads them. BOARD_UPDATE_TICKS mirrors updateFrequencySecs (45 s)
// in config/bountiful/bountiful.json. The day of each board lives in the server's persistent data.
const BOARD_DAY_KEY = "pipinhaBountyBoardDays";
const BOARD_UPDATE_TICKS = 45 * 20;

// Drops every paper posted on the board (taken papers live in the player's inventory and are not
// touched). Called when the day changes or the decree changes, so the free slots are refilled from
// the current decree. Returns how many papers were dropped.
const clearPapers = (blockNbt) => {
  let papers = blockNbt.getCompound("bounty_inv");
  let items = papers.getList("Items", COMPOUND_TAG);
  let count = items ? items.size() : 0;
  if (count > 0) {
    papers.put("Items", new $BoardListTag());
    blockNbt.put("bounty_inv", papers);
  }
  return count;
};

// Entries the board may ask for (startup_scripts/professions/bountyObjectives.js), kept in the board's
// NBT: BountyBoardMixin holds the list and BountyCreatorMixin draws every new paper from it. A board
// without the list has papers from before it existed, so it starts over.
const OBJECTIVES_KEY = "pipinhaObjectives";

// Writes the list and returns true when it changed.
const writeObjectives = (blockNbt, ids) => {
  let stored = blockNbt.getList(OBJECTIVES_KEY, STRING_TAG);
  let same = stored.size() === ids.length;
  let list;
  for (let index = 0; same && index < ids.length; index++) same = String(stored.getString(index)) === ids[index];
  if (same) return false;
  list = new $BoardListTag();
  ids.forEach((id, slot) => list.add(slot, $BoardStringTag.valueOf(id)));
  blockNbt.put(OBJECTIVES_KEY, list);
  return true;
};

// Takes off the board the papers asking for a gift to somebody the player cannot gift today.
const dropClosedGifts = (blockNbt, closed) => {
  let papers = blockNbt.getCompound("bounty_inv");
  let items = papers.getList("Items", COMPOUND_TAG);
  let count = 0;
  let text;
  for (let index = items.size() - 1; index >= 0; index--) {
    text = String(items.getCompound(index));
    if (!closed.some((content) => text.includes(content))) continue;
    items["remove(int)"](index);
    count++;
  }
  if (count > 0) {
    papers.put("Items", items);
    blockNbt.put("bounty_inv", papers);
  }
  return count;
};

BlockEvents.rightClicked("bountiful:bountyboard", (e) => {
  let level = e.level;
  let block = e.block;
  let player = e.player;
  let blockNbt, inv, decrees, ids, index, tag, changed;
  let hasChanged = false;
  let decreesChanged = false;
  let refresh = false;
  let clearedCount = 0;
  let server = e.server;
  let day = 0;
  let boardKey = "";
  let boardDays = null;
  let resetToday = false;
  let firstList = false;
  let objectives = [];
  if (!player) return;
  blockNbt = block.getEntityData();
  inv = blockNbt ? blockNbt.getCompound("decree_inv") : null;
  decrees = inv ? inv.getList("Items", COMPOUND_TAG) : null;
  if (!decrees) return;
  ids = bountyDecreesFor(player, level);
  for (index = 0; index < decrees.size(); index++) {
    try {
      tag = decrees.getCompound(index);
      if (String(tag.getString("id")) !== "bountiful:decree") continue;
      if (sameIds(storedDecreeIds(tag), ids)) continue;
      writeDecreeIds(tag, ids);
      // getCompound may return a detached copy (blank or 1.20.1-format decree): put it back.
      decrees.setTag(index, tag);
      decreesChanged = true;
      hasChanged = true;
    } catch (err) {
      console.error(`[bountyboard] decree rewrite failed: ${err}`);
    }
  }
  if (decreesChanged) {
    inv.put("Items", decrees);
    blockNbt.put("decree_inv", inv);
    console.info(`[bountyboard] decree set to ${ids.join(",")} at ${block.x},${block.y},${block.z}`);
  }
  day = Number(global.getDay(level));
  boardKey = `${level.dimension}|${block.x},${block.y},${block.z}`;
  boardDays = server.persistentData.getCompound(BOARD_DAY_KEY);
  resetToday = Number(boardDays.getInt(boardKey)) !== day;
  firstList = !blockNbt.contains(OBJECTIVES_KEY);
  try {
    objectives = global.bountyObjectives(player, level, ids);
    if (writeObjectives(blockNbt, objectives)) {
      hasChanged = true;
      console.info(`[bountyboard] ${objectives.length} objectives for ${player.username}: ${objectives.join(", ")}`);
    }
  } catch (err) {
    console.error(`[bountyboard] objective list failed: ${err}`);
  }
  // A decree change starts a fresh set of papers right away: the old ones came from the previous
  // decree (or from the removed native decrees) and would never refill.
  refresh = resetToday || decreesChanged || (firstList && objectives.length > 0);
  if (refresh) {
    boardDays.putInt(boardKey, day);
    server.persistentData.put(BOARD_DAY_KEY, boardDays);
  }
  if (refresh && blockNbt.contains("bounty_inv")) {
    try {
      clearedCount = clearPapers(blockNbt);
    } catch (err) {
      console.error(`[bountyboard] paper cleanup failed: ${err}`);
    }
    if (clearedCount > 0) {
      changed = resetToday ? "daily reset" : decreesChanged ? "decree change" : "first objective list";
      console.info(`[bountyboard] cleared ${clearedCount} papers (${changed}, day ${day}) at ${block.x},${block.y},${block.z}`);
      hasChanged = true;
    }
  }
  if (!refresh && blockNbt.contains("bounty_inv")) {
    try {
      if (dropClosedGifts(blockNbt, global.bountyClosedGifts(player, level)) > 0) hasChanged = true;
    } catch (err) {
      console.error(`[bountyboard] gift paper cleanup failed: ${err}`);
    }
  }
  if (refresh) {
    blockNbt.putLong("lastUpdated", Number(level.getLevelData().getGameTime()) - 21 * BOARD_UPDATE_TICKS);
    hasChanged = true;
    console.info(`[bountyboard] refill on opening at ${block.x},${block.y},${block.z} (decrees: ${ids.join("+")})`);
  }
  if (hasChanged) {
    global.setBlockEntityData(block, blockNbt);
  }
});
