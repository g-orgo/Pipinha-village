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

// Daily reset, as in the 1.20.1 pack: the first click on a board each in-game day expires every
// paper on it, and BOARD_REFILL_DELAY ticks later (after Bountiful's 5 s expiry sweep) the board's
// "lastUpdated" is moved back so its next upkeep runs the maximum catch-up (21 updates) and fills
// it again from the current decrees. BOARD_UPDATE_TICKS mirrors updateFrequencySecs (45 s) in
// config/bountiful/bountiful.json. The day of each board lives in the server's persistent data.
const BOARD_DAY_KEY = "pipinhaBountyBoardDays";
const BOARD_UPDATE_TICKS = 45 * 20;
const BOARD_REFILL_DELAY = 120;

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
  // A decree change starts a fresh set of papers right away: the old ones came from the previous
  // decree (or from the removed native decrees) and would never refill.
  refresh = resetToday || decreesChanged;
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
      changed = resetToday ? "daily reset" : "decree change";
      console.info(`[bountyboard] cleared ${clearedCount} papers (${changed}, day ${day}) at ${block.x},${block.y},${block.z}`);
      hasChanged = true;
    }
  }
  if (refresh) {
    server.scheduleInTicks(BOARD_REFILL_DELAY, () => {
      let nbt = null;
      let decreeItems = null;
      let written = [];
      if (String(block.id) !== "bountiful:bountyboard") return;
      nbt = block.getEntityData();
      if (!nbt) return;
      nbt.putLong("lastUpdated", Number(level.getLevelData().getGameTime()) - 21 * BOARD_UPDATE_TICKS);
      global.setBlockEntityData(block, nbt);
      // Read back what the Bountiful upkeep will see, so a decree that did not stick shows here.
      nbt = block.getEntityData();
      decreeItems = nbt.getCompound("decree_inv").getList("Items", COMPOUND_TAG);
      for (let slot = 0; slot < decreeItems.size(); slot++) {
        let itemTag = decreeItems.getCompound(slot);
        if (String(itemTag.getString("id")) !== "bountiful:decree") continue;
        let current = storedDecreeIds(itemTag);
        written.push(current.length > 0 ? current.join("+") : "blank");
      }
      console.info(`[bountyboard] refill scheduled at ${block.x},${block.y},${block.z} (decrees: ${written.join(" ")})`);
    });
  }
  if (hasChanged) {
    global.setBlockEntityData(block, blockNbt);
  }
});
