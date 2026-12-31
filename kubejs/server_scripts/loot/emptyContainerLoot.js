// priority: 0
console.info("[SOCIETY] emptyContainerLoot.js loaded");

// Every generated container has something inside (owner request, 2026-12-22). The old cap of 2-3 loot
// containers per floor is gone, and any container that worldgen left empty and without a loot table (town
// buildings, structures from other mods) gets one that fits its context:
// - fridge/freezer: cold food and drinks (sunlit:chests/fridge); kitchen furniture: kitchen; sink, basin,
//   toilet and bathroom cabinets: bathroom; wardrobe and dresser: clothing; desk and filing cabinet: office;
// - any other container (chest, barrel, drawer, crate) copies the loot table of the nearest container of the
//   same chunk that has one (same floor first), so a house chest follows the house theme and a mod structure
//   barrel follows that structure's own chest; with no neighbor, drawers and cabinets are bedroom, the rest home.
// Each container is checked once: a NeoForge persistent flag marks it, so a looted container is never refilled.
// Containers placed by a player are flagged on placement, claimed chunks (player bases) are skipped, and so
// are Sable contraption plots (far away coordinates). Runs from sunlitTownsLife.js (town population) and, for
// every chunk loaded in the vanilla dimensions, from the queue of startup_scripts/forgeEvents/lootFillChunks.js
// drained at the end of this file. Diagnostic log: [lootFill].
const $LootFillRL = Java.loadClass("net.minecraft.resources.ResourceLocation");
const $LootFillKey = Java.loadClass("net.minecraft.resources.ResourceKey");
const $LootFillRegistries = Java.loadClass("net.minecraft.core.registries.Registries");
const $LootFillFTB = Java.loadClass("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
const $LootFillChunkDimPos = Java.loadClass("dev.ftb.mods.ftblibrary.math.ChunkDimPos");

const LOOT_FILL = {
  debug: true,
  flag: "pipinha_loot_checked",
  minSize: 3,
  // Sable plots live around 20 million blocks out; nothing generated sits beyond this
  maxChunk: 62500,
  // time the chunk queue may use per server tick
  budgetMs: 5,
  // never filled: redstone parts, single slot pots, cooking blocks, trash cans
  skip: /hopper|dropper|dispenser|crafter|decorated_pot|lectern|jukebox|brewing|furnace|smoker|campfire|chiseled_bookshelf|trash|garbage|recycl/,
  rules: [
    [/fridge|freezer|cooler|icebox|ice_box|refrigerador/, "sunlit:chests/fridge"],
    [/kitchen|cupboard|counter|pantry|spice|\.ala_/, "sunlit:chests/kitchen"],
    [/sink|basin|toilet|bathroom|medicine|vanity|bathtub|lavabo|\.fre_/, "sunlit:chests/bathroom"],
    [/wardrobe|dresser|closet|armoire/, "sunlit:chests/clothing"],
    [/desk|filing|mailbox/, "sunlit:chests/office"],
  ],
  // neighbors with these blocks or tables do not lend their table to a generic container
  noLend: /fridge|freezer|cooler|icebox|ice_box|refrigerador|sink|basin|toilet|bathroom|medicine|vanity|bathtub|lavabo|\.fre_/,
  noLendTable: /spawn_bonus_chest|fridge|bathroom/,
  bedroom: /drawer|cabinet|nightstand|night_stand|bedside|\.caj_/,
  fallbackBedroom: "sunlit:chests/bedroom",
  fallback: "sunlit:chests/home",
};

const lootFillLogOnce = {};
const lootFillWarn = (where, err) => {
  if (lootFillLogOnce[where]) return;
  lootFillLogOnce[where] = true;
  console.warn(`[lootFill] ${where} failed: ${err}`);
};

const lootFillKey = (id) => $LootFillKey.create($LootFillRegistries.LOOT_TABLE, $LootFillRL.parse(id));

const lootFillIsContainer = (be) =>
  be && typeof be.getLootTable === "function" && typeof be.setLootTable === "function" && typeof be.isEmpty === "function" && typeof be.getContainerSize === "function";

const lootFillClaimed = (level, cx, cz) => {
  let api = null;
  try {
    api = $LootFillFTB.api();
    if (!api || !api.isManagerLoaded()) return false;
    return api.getManager().getChunk(new $LootFillChunkDimPos(level.dimension, cx, cz)) != null;
  } catch (err) {
    lootFillWarn("claim check", err);
    return false;
  }
};

const lootFillMark = (be) => {
  try {
    be.getPersistentData().putBoolean(LOOT_FILL.flag, true);
    be.setChanged();
  } catch (err) {
    lootFillWarn("mark", err);
  }
};

// returns the number of containers that got a loot table
const pipinhaFillContainers = (level, cx, cz) => {
  let chunk = null, it = null, be = null, id = "", list = [], sources = [], empty = [], filled = 0, used = {};
  if (!level || level.isClientSide()) return 0;
  if (Math.abs(cx) > LOOT_FILL.maxChunk || Math.abs(cz) > LOOT_FILL.maxChunk) return 0;
  if (lootFillClaimed(level, cx, cz)) return 0;
  try {
    chunk = level.getChunk(cx, cz);
    it = chunk.getBlockEntities().values().iterator();
    while (it.hasNext()) list.push(it.next());
  } catch (err) {
    lootFillWarn("chunk scan", err);
    return 0;
  }
  list.forEach((b) => {
    let bid = "", table = null;
    try {
      if (!lootFillIsContainer(b) || b.isRemoved()) return;
      bid = String(b.getBlockState().getBlock().getDescriptionId());
      if (LOOT_FILL.skip.test(bid) || b.getContainerSize() < LOOT_FILL.minSize) return;
      table = b.getLootTable();
      // never compare it with null: Rhino calls ResourceKey.specialEquals, which throws past every catch
      if (table) {
        if (!LOOT_FILL.noLend.test(bid) && !LOOT_FILL.noLendTable.test(String(table.location()))) sources.push({ be: b, table: table });
        if (!b.getPersistentData().getBoolean(LOOT_FILL.flag)) lootFillMark(b);
        return;
      }
      if (b.getPersistentData().getBoolean(LOOT_FILL.flag)) return;
      if (b.isEmpty()) empty.push({ be: b, bid: bid });
      else lootFillMark(b);
    } catch (err) {
      lootFillWarn("container check", err);
    }
  });
  empty.forEach((c) => {
    let key = null, rule = null, best = null, bestD = 1e9, p = null, d = 0, name = "";
    try {
      LOOT_FILL.rules.forEach((r) => {
        if (!rule && r[0].test(c.bid)) rule = r;
      });
      if (rule) key = lootFillKey(rule[1]);
      else {
        p = c.be.getBlockPos();
        sources.forEach((s) => {
          let q = s.be.getBlockPos();
          let dy = Math.abs(q.getY() - p.getY());
          let dist = Math.abs(q.getX() - p.getX()) + Math.abs(q.getZ() - p.getZ()) + (dy > 4 ? 1000 + dy : dy);
          if (dist < bestD) {
            bestD = dist;
            best = s;
          }
        });
        key = best ? best.table : lootFillKey(LOOT_FILL.bedroom.test(c.bid) ? LOOT_FILL.fallbackBedroom : LOOT_FILL.fallback);
      }
      c.be["setLootTable(net.minecraft.resources.ResourceKey)"](key);
      lootFillMark(c.be);
      filled++;
      name = String(key.location()).replace(/^.*\//, "");
      used[name] = (used[name] || 0) + 1;
    } catch (err) {
      lootFillWarn("fill", err);
    }
  });
  if (filled && LOOT_FILL.debug) {
    try {
      console.info(`[lootFill] chunk ${cx},${cz}: ${filled} containers vazios ganharam loot (${Object.keys(used).map((k) => `${k} ${used[k]}`).join(", ")})`);
    } catch (err) {
      lootFillWarn("debug log", err);
    }
  }
  return filled;
};

// a container a player places is never filled
BlockEvents.placed((e) => {
  let be = null;
  try {
    if (!e.player || e.level.isClientSide()) return;
    be = e.level.getBlockEntity(e.block.pos);
    if (lootFillIsContainer(be)) lootFillMark(be);
  } catch (err) {
    lootFillWarn("placed flag", err);
  }
});

// every loaded chunk is checked, so structures of any mod get their empty containers filled
ServerEvents.tick(global.timed("lootFill", (e) => {
  let queue = global.pipinhaLootFillQueue, levels = {}, started = 0, item = null, f = null, level = null;
  if (!queue || queue.isEmpty()) return;
  try {
    e.server.getAllLevels().forEach((l) => (levels[String(l.dimension)] = l));
    started = Date.now();
    while (Date.now() - started < LOOT_FILL.budgetMs) {
      item = queue.poll();
      if (!item) break;
      f = String(item).split("|");
      level = levels[f[0]];
      // a chunk that already unloaded comes back to the queue the next time it loads
      if (level && level.hasChunk(parseInt(f[1]), parseInt(f[2]))) pipinhaFillContainers(level, parseInt(f[1]), parseInt(f[2]));
    }
  } catch (err) {
    lootFillWarn("chunk queue", err);
  }
}));
