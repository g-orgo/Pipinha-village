// Biome waystones, server side (spec sections A-G). Every region of one biome gets one
// waystone at its center, or inside a generated structure of that region when one exists.
// Style, claim check, spot search and placement live in server_scripts/biomeWaystonesPlace.js
// (section P) and are only called at runtime from this file.
console.info("[SOCIETY] biomeWaystones.js loaded");

const BWS_DEBUG = true;
const BWS_BUDGET_MS = 6;
const BWS_MIN_CELLS = 16;
const BWS_MAX_CELLS = 2048;
const BWS_TILE = 40;
const BWS_TILE_MIN = 100;
const BWS_SAMPLE_Y = { "minecraft:overworld": 96, "minecraft:the_nether": 64, "minecraft:the_end": 64 };
const BWS_MAX_CENTER_TRIES = 8;
const BWS_MAX_PRESENCE_CHECKS = 6;
const BWS_RETRY_TICKS = 200;
const BWS_FLOOD_STEP = 64;
const BWS_STORE = "pipinhaBiomeWaystones";
const BWS_TOWN_LIST = "sunlitWaystones";
const BWS_DIRS = [[1, 0], [-1, 0], [0, 1], [0, -1]];

const $BwsRTagKey = Java.loadClass("net.minecraft.tags.TagKey");
const $BwsRRegistries = Java.loadClass("net.minecraft.core.registries.Registries");
const $BwsRRL = Java.loadClass("net.minecraft.resources.ResourceLocation");
const $BwsChunkPos = Java.loadClass("net.minecraft.world.level.ChunkPos");
const $BwsCompoundTag = Java.loadClass("net.minecraft.nbt.CompoundTag");
const $BwsHashMap = Java.loadClass("java.util.HashMap");
const $BwsRandomSpread = Java.loadClass("net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement");

const bwsTagKey = (name) => $BwsRTagKey.create($BwsRRegistries.BIOME, $BwsRRL.parse(name));

// Java List/Iterable to JS array (Java.from is not guaranteed in KubeJS Rhino)
const bwsArr = (it) => {
  let out = [];
  it.forEach((x) => out.push(x));
  return out;
};
const BWS_TAG_OCEAN = bwsTagKey("c:is_ocean");
const BWS_EXCLUDE_TAGS = [
  bwsTagKey("c:is_river"),
  bwsTagKey("c:is_beach"),
  bwsTagKey("c:is_stony_shores"),
  bwsTagKey("c:is_underground"),
  bwsTagKey("c:is_cave"),
];

// In-memory state: top-level lets (never global.x).
let bwsServer = null;
let bwsTickCount = 0;
let bwsCellRegion = new $BwsHashMap();
let bwsWaiting = {};
let bwsRegions = {};
let bwsFloodStarts = [];
let bwsFlood = null;
let bwsRetryLater = [];

const bwsLog = (msg) => {
  if (BWS_DEBUG) console.info("[biomeWaystones] " + msg);
};

const bwsLevelFor = (dim) => {
  let found = null;
  let arr = [];
  let i = 0;
  if (!bwsServer) return null;
  arr = bwsArr(bwsServer.getAllLevels());
  for (i = 0; i < arr.length; i++) {
    if (!found && String(arr[i].dimension) === dim) found = arr[i];
  }
  return found;
};

const bwsHolderId = (holder) => String(holder.unwrapKey().get().location());

const bwsBiomeAt = (level, dim, cx, cz) => {
  let y = BWS_SAMPLE_Y[dim];
  let cs = level.getChunkSource();
  if (y === undefined) y = 64;
  return cs.getGenerator().getBiomeSource().getNoiseBiome(
    (cx * 16 + 8) >> 2, y >> 2, (cz * 16 + 8) >> 2, cs.randomState().sampler()
  );
};

const bwsIsExcluded = (holder, id) => {
  let i = 0;
  if (id === "minecraft:the_void") return true;
  for (i = 0; i < BWS_EXCLUDE_TAGS.length; i++) {
    if (holder.is(BWS_EXCLUDE_TAGS[i])) return true;
  }
  return false;
};

const bwsSqDist = (c, px, pz) => (c[0] - px) * (c[0] - px) + (c[1] - pz) * (c[1] - pz);

const bwsStore = () => {
  let data = bwsServer.getOverworld().persistentData;
  if (!data.contains(BWS_STORE)) data.put(BWS_STORE, new $BwsCompoundTag());
  return data.getCompound(BWS_STORE);
};

const bwsStoreGet = (key) => {
  let st = bwsStore();
  return st.contains(key) ? String(st.getString(key)) : null;
};

const bwsStoreSet = (key, value) => {
  bwsStore().putString(key, value);
};

const bwsWaitFor = (dim, cx, cz, regionKey) => {
  let key = dim + "|" + cx + "|" + cz;
  if (!bwsWaiting[key]) bwsWaiting[key] = [];
  if (bwsWaiting[key].indexOf(regionKey) < 0) bwsWaiting[key].push(regionKey);
};

// A. Queue items and the flood job (one job at a time).
const bwsHandleItem = (item) => {
  let parts = String(item).split("|");
  let dim = parts[0];
  let cx = parseInt(parts[1]);
  let cz = parseInt(parts[2]);
  let ck = dim + "|" + cx + "|" + cz;
  let list = [];
  let i = 0;
  if (bwsWaiting[ck]) {
    list = bwsWaiting[ck];
    delete bwsWaiting[ck];
    for (i = 0; i < list.length; i++) bwsAttempt(list[i]);
  }
  if (bwsCellRegion.containsKey(ck)) return;
  bwsFloodStarts.push({ dim: dim, cx: cx, cz: cz });
};

const bwsBeginFlood = (start) => {
  let key = start.dim + "|" + start.cx + "|" + start.cz;
  let level = null;
  let holder = null;
  let id = "";
  if (bwsCellRegion.containsKey(key)) return;
  level = bwsLevelFor(start.dim);
  if (!level) return;
  holder = bwsBiomeAt(level, start.dim, start.cx, start.cz);
  id = bwsHolderId(holder);
  // B. Exclusion: these cells get no flood and no waystone.
  if (bwsIsExcluded(holder, id)) {
    bwsCellRegion.put(key, "x");
    return;
  }
  bwsFlood = {
    dim: start.dim,
    level: level,
    holder: holder,
    biomeId: id,
    tile: false,
    tx: 0,
    tz: 0,
    sx: start.cx,
    sz: start.cz,
    queue: [[start.cx, start.cz]],
    head: 0,
    seen: {},
  };
  bwsFlood.seen[start.cx + "," + start.cz] = true;
};

// C. Restart the flood in tile mode when the region is too big for one BFS.
const bwsRestartTile = () => {
  let f = bwsFlood;
  f.tile = true;
  f.tx = Math.floor(f.sx / BWS_TILE);
  f.tz = Math.floor(f.sz / BWS_TILE);
  f.queue = [[f.sx, f.sz]];
  f.head = 0;
  f.seen = {};
  f.seen[f.sx + "," + f.sz] = true;
};

const bwsFloodStep = () => {
  let f = bwsFlood;
  let n = 0;
  let cur = null;
  let i = 0;
  let nx = 0;
  let nz = 0;
  let nkey = "";
  while (f.head < f.queue.length && n < BWS_FLOOD_STEP) {
    cur = f.queue[f.head];
    f.head++;
    n++;
    for (i = 0; i < 4; i++) {
      nx = cur[0] + BWS_DIRS[i][0];
      nz = cur[1] + BWS_DIRS[i][1];
      if (f.seen[nx + "," + nz]) continue;
      f.seen[nx + "," + nz] = true;
      if (f.tile && (Math.floor(nx / BWS_TILE) !== f.tx || Math.floor(nz / BWS_TILE) !== f.tz)) continue;
      nkey = f.dim + "|" + nx + "|" + nz;
      if (bwsCellRegion.containsKey(nkey)) continue;
      if (bwsHolderId(bwsBiomeAt(f.level, f.dim, nx, nz)) !== f.biomeId) continue;
      f.queue.push([nx, nz]);
      if (!f.tile && f.queue.length >= BWS_MAX_CELLS) {
        bwsLog("region over " + BWS_MAX_CELLS + " cells at " + f.dim + "|" + f.sx + "|" + f.sz + ", retrying in tile mode");
        bwsRestartTile();
        return;
      }
    }
  }
  if (f.head >= f.queue.length) bwsFinishFlood();
};

// D. Register the flood cells and create the region in memory (unless already finished).
const bwsFinishFlood = () => {
  let f = bwsFlood;
  let n = f.queue.length;
  let mx = f.queue[0][0];
  let mz = f.queue[0][1];
  let cur = null;
  let i = 0;
  let cells = {};
  let regionId = "";
  let regionKey = "";
  let tiny = false;
  bwsFlood = null;
  for (i = 1; i < n; i++) {
    cur = f.queue[i];
    if (cur[0] < mx || (cur[0] === mx && cur[1] < mz)) {
      mx = cur[0];
      mz = cur[1];
    }
  }
  regionId = f.tile
    ? f.biomeId + "@t" + f.tx + "," + f.tz + "@" + mx + "," + mz
    : f.biomeId + "@" + mx + "," + mz;
  regionKey = f.dim + "|" + regionId;
  tiny = f.tile ? n < BWS_TILE_MIN : n < BWS_MIN_CELLS;
  for (i = 0; i < n; i++) {
    cur = f.queue[i];
    cells[cur[0] + "," + cur[1]] = true;
    bwsCellRegion.put(f.dim + "|" + cur[0] + "|" + cur[1], regionKey);
  }
  if (tiny) {
    bwsLog("tiny region " + regionKey + " cells " + n + ", no waystone");
    return;
  }
  if (bwsStoreGet(regionKey) !== null) return;
  bwsRegions[regionKey] = {
    key: regionKey,
    dim: f.dim,
    biome: f.holder,
    biomeId: f.biomeId,
    tile: f.tile,
    list: f.queue,
    cells: cells,
    ocean: f.holder.is(BWS_TAG_OCEAN) ? true : false,
    nether: f.dim === "minecraft:the_nether",
    ranked: [],
    center: null,
    mode: "",
    candidates: [],
    tryIndex: 0,
    townCell: null,
    prepared: false,
    done: false,
  };
  bwsLog("region " + regionKey + " cells " + n + " mode " + (f.tile ? "tile" : "normal"));
  bwsAttempt(regionKey);
};

// Bounding box of a region in chunk coordinates.
const bwsBox = (region) => {
  let box = { minX: Infinity, maxX: -Infinity, minZ: Infinity, maxZ: -Infinity };
  let i = 0;
  let cur = null;
  for (i = 0; i < region.list.length; i++) {
    cur = region.list[i];
    box.minX = Math.min(box.minX, cur[0]);
    box.maxX = Math.max(box.maxX, cur[0]);
    box.minZ = Math.min(box.minZ, cur[1]);
    box.maxZ = Math.max(box.maxZ, cur[1]);
  }
  return box;
};

// E. Rank the cells by distance from the region border (desc), then by distance to the centroid.
const bwsRankCells = (region) => {
  let dist = {};
  let queue = [];
  let head = 0;
  let cur = null;
  let nb = null;
  let i = 0;
  let d = 0;
  let k = 0;
  let sx = 0;
  let sz = 0;
  let mx = 0;
  let mz = 0;
  let items = [];
  let n = region.list.length;
  for (i = 0; i < n; i++) {
    cur = region.list[i];
    sx += cur[0];
    sz += cur[1];
    dist[cur[0] + "," + cur[1]] = -1;
  }
  for (i = 0; i < n; i++) {
    cur = region.list[i];
    for (k = 0; k < 4; k++) {
      if (!region.cells[(cur[0] + BWS_DIRS[k][0]) + "," + (cur[1] + BWS_DIRS[k][1])]) {
        dist[cur[0] + "," + cur[1]] = 0;
        queue.push(cur);
        break;
      }
    }
  }
  while (head < queue.length) {
    cur = queue[head];
    head++;
    d = dist[cur[0] + "," + cur[1]];
    for (k = 0; k < 4; k++) {
      nb = [cur[0] + BWS_DIRS[k][0], cur[1] + BWS_DIRS[k][1]];
      if (!region.cells[nb[0] + "," + nb[1]]) continue;
      if (dist[nb[0] + "," + nb[1]] !== -1) continue;
      dist[nb[0] + "," + nb[1]] = d + 1;
      queue.push(nb);
    }
  }
  mx = Math.round(sx / n);
  mz = Math.round(sz / n);
  for (i = 0; i < n; i++) {
    cur = region.list[i];
    items.push({ x: cur[0], z: cur[1], d: dist[cur[0] + "," + cur[1]], sq: bwsSqDist(cur, mx, mz) });
  }
  items.sort((a, b) => (b.d - a.d) || (a.sq - b.sq));
  return items.slice(0, BWS_MAX_CENTER_TRIES).map((it) => [it.x, it.z]);
};

// F. Structure candidates of the region (random spread sets, surface structures, no ruined portals).
// The level seed is a 64-bit long that loses precision as a JS number, so getPotentialStructureChunk is not
// called from here: isStructureChunk(state, x, z) reads the seed inside Java. Only sets with a structure that
// can spawn in this biome are scanned, and every region cell is tested once per such set.
const bwsStructureCandidates = (region, level) => {
  let gs = level.getChunkSource().getGeneratorState();
  let sets = bwsArr(gs.possibleStructureSets());
  let out = [];
  let i = 0;
  let k = 0;
  let c = 0;
  let set = null;
  let placement = null;
  let entries = [];
  let usable = [];
  let entry = null;
  let structure = null;
  let cur = null;
  for (i = 0; i < sets.length; i++) {
    set = sets[i].value();
    placement = set.placement();
    if (!(placement instanceof $BwsRandomSpread)) continue;
    entries = bwsArr(set.structures());
    usable = [];
    for (k = 0; k < entries.length; k++) {
      entry = entries[k];
      structure = entry.structure().value();
      if (String(structure.step()) !== "SURFACE_STRUCTURES") continue;
      if (bwsHolderId(entry.structure()).indexOf("ruined_portal") >= 0) continue;
      if (!structure.biomes().contains(region.biome)) continue;
      usable.push(entry.structure());
    }
    if (!usable.length) continue;
    for (c = 0; c < region.list.length; c++) {
      cur = region.list[c];
      if (!placement.isStructureChunk(gs, cur[0], cur[1])) continue;
      for (k = 0; k < usable.length; k++) {
        out.push({ cx: cur[0], cz: cur[1], holder: usable[k], placement: placement, id: bwsHolderId(usable[k]) });
      }
    }
  }
  return out;
};

// F. Town of the region (Lost Cities, overworld only): "registered" when a town waystone already sits in one of
// the region's city chunks, else the street chunk closest to the center (null when the region has no town).
const bwsTownTarget = (region, level) => {
  let lc = global.sunlitLostCities;
  let info = null;
  let ci = null;
  let city = {};
  let any = false;
  let best = null;
  let bestD = Infinity;
  let d = 0;
  let i = 0;
  let cur = null;
  let list = [];
  let p = [];
  if (region.dim !== "minecraft:overworld" || !lc) return null;
  info = lc.getLostInfo(level);
  if (!info) return null;
  for (i = 0; i < region.list.length; i++) {
    cur = region.list[i];
    ci = info.getChunkInfo(cur[0], cur[1]);
    if (!ci || !ci.isCity()) continue;
    city[cur[0] + "," + cur[1]] = true;
    any = true;
    if (ci.getBuildingType()) continue;
    d = bwsSqDist(cur, region.center[0], region.center[1]);
    if (d < bestD) {
      bestD = d;
      best = cur;
    }
  }
  if (!any) return null;
  list = String(bwsServer.getOverworld().persistentData.getString(BWS_TOWN_LIST) || "").split(";");
  for (i = 0; i < list.length; i++) {
    p = list[i].split(",");
    if (p.length === 2 && city[parseInt(p[0]) + "," + parseInt(p[1])]) return { registered: list[i] };
  }
  return best ? { cx: best[0], cz: best[1] } : null;
};

// F. Pick the target of a region: a structure with a confirmed start, else center mode.
const bwsPrepareRegion = (region, level) => {
  let cand = [];
  let i = 0;
  let c = null;
  let checks = 0;
  let res = "";
  let town = null;
  region.ranked = bwsRankCells(region);
  region.center = region.ranked[0];
  region.prepared = true;
  region.mode = "center";
  cand = bwsStructureCandidates(region, level);
  cand.sort((a, b) => bwsSqDist([a.cx, a.cz], region.center[0], region.center[1]) - bwsSqDist([b.cx, b.cz], region.center[0], region.center[1]));
  for (i = 0; i < cand.length && checks < BWS_MAX_PRESENCE_CHECKS && region.mode === "center"; i++) {
    c = cand[i];
    checks++;
    res = String(level.structureManager().checkStructurePresence(new $BwsChunkPos(c.cx, c.cz), c.holder.value(), c.placement, false));
    if (res === "START_PRESENT" || res === "CHUNK_LOAD_NEEDED") {
      region.target = c;
      region.mode = "structure";
    }
  }
  town = bwsTownTarget(region, level);
  if (town && town.registered) {
    bwsStoreSet(region.key, "town:" + town.registered);
    region.done = true;
    delete bwsRegions[region.key];
    bwsLog("region " + region.key + " has town waystone at chunk " + town.registered);
    return;
  }
  if (town && (region.mode !== "structure" || bwsSqDist([town.cx, town.cz], region.center[0], region.center[1]) < bwsSqDist([region.target.cx, region.target.cz], region.center[0], region.center[1]))) {
    region.target = town;
    region.mode = "town";
  }
  bwsLog("region " + region.key + " center " + region.center[0] + "," + region.center[1] + " target " + region.mode + (region.target ? " " + region.target.id + " chunk " + region.target.cx + "," + region.target.cz : ""));
};

// G. Chunks of a box that are not loaded yet.
const bwsMissingChunks = (level, box) => {
  let out = [];
  let x = 0;
  let z = 0;
  for (x = box.minX() >> 4; x <= (box.maxX() >> 4); x++) {
    for (z = box.minZ() >> 4; z <= (box.maxZ() >> 4); z++) {
      if (!level.hasChunk(x, z)) out.push([x, z]);
    }
  }
  return out;
};

// G. Store the placed spot (or reuse a nearby waystone) and close the region.
const bwsPlaceAt = (level, regionKey, region, spot) => {
  let pos = spot.pos;
  let ok = false;
  if (bwsNearWaystone(level, pos)) {
    ok = true;
    bwsLog("waystone already near " + regionKey + ", not placing");
  } else {
    ok = bwsPlaceWaystone(level, pos, bwsStyleFor(region.biome), spot.waterlogged);
  }
  if (!ok) return false;
  bwsStoreSet(regionKey, "placed:" + pos.getX() + "," + pos.getY() + "," + pos.getZ());
  region.done = true;
  delete bwsRegions[regionKey];
  bwsLog("placed " + regionKey + " dim " + region.dim + " style " + bwsStyleFor(region.biome) + " pos " + pos.getX() + "," + pos.getY() + "," + pos.getZ() + " mode " + region.mode);
  return true;
};

// G. A town chunk still waiting for the Sunlit Towns post-processing (sunlitTownsLife.js queue).
const bwsTownPending = (dim, cx, cz) => {
  let q = global.sunlitTownQueue;
  let prefix = dim + "|" + cx + "|" + cz + "|";
  let found = false;
  if (!q) return false;
  q.forEach((it) => {
    if (String(it).indexOf(prefix) === 0) found = true;
  });
  return found;
};

// G. Add the chunk to the town waystone list so the town's 5-chunk rule (townWaystones) sees it.
const bwsTownRegister = (cx, cz) => {
  let data = bwsServer.getOverworld().persistentData;
  let list = String(data.getString(BWS_TOWN_LIST) || "").split(";").filter((e) => e.length);
  if (list.indexOf(cx + "," + cz) < 0) list.push(cx + "," + cz);
  data.putString(BWS_TOWN_LIST, list.join(";"));
};

// G. Try to place the region's waystone: structure first, then ranked centers.
const bwsAttempt = (regionKey) => {
  let region = bwsRegions[regionKey];
  let level = null;
  let t = null;
  let start = null;
  let box = null;
  let missing = [];
  let pieces = null;
  let columns = [];
  let spot = null;
  let cell = null;
  if (!region || region.done) return;
  level = bwsLevelFor(region.dim);
  if (!level) return;
  if (!region.prepared) bwsPrepareRegion(region, level);
  if (region.done) return;
  if (region.mode === "town") {
    t = region.target;
    if (!level.hasChunk(t.cx, t.cz)) {
      bwsWaitFor(region.dim, t.cx, t.cz, regionKey);
      return;
    }
    if (bwsTownPending(region.dim, t.cx, t.cz)) {
      if (bwsRetryLater.indexOf(regionKey) < 0) bwsRetryLater.push(regionKey);
      return;
    }
    if (bwsIsClaimed(level, t.cx, t.cz)) {
      region.mode = "center";
    } else {
      columns = bwsColumnsByDistance(t.cx * 16, t.cx * 16 + 15, t.cz * 16, t.cz * 16 + 15, t.cx * 16 + 8, t.cz * 16 + 8, 256);
      spot = bwsFindSpot(level, columns, { ocean: region.ocean, nether: region.nether, pieces: null, strict: false });
      if (spot && bwsPlaceAt(level, regionKey, region, spot)) {
        bwsTownRegister(t.cx, t.cz);
        return;
      }
      region.mode = "center";
    }
  }
  if (region.mode === "structure") {
    t = region.target;
    if (!level.hasChunk(t.cx, t.cz)) {
      bwsWaitFor(region.dim, t.cx, t.cz, regionKey);
      return;
    }
    if (bwsIsClaimed(level, t.cx, t.cz)) {
      region.mode = "center";
    } else {
      start = level.getChunk(t.cx, t.cz).getStartForStructure(t.holder.value());
      if (!start || !start.isValid()) region.mode = "center";
    }
  }
  if (region.mode === "structure") {
    box = start.getBoundingBox();
    missing = bwsMissingChunks(level, box);
    if (missing.length > 0) {
      bwsWaitFor(region.dim, missing[0][0], missing[0][1], regionKey);
      return;
    }
    pieces = start.getPieces();
    columns = bwsColumnsByDistance(box.minX(), box.maxX(), box.minZ(), box.maxZ(), Math.floor((box.minX() + box.maxX()) / 2), Math.floor((box.minZ() + box.maxZ()) / 2), 4096);
    spot = bwsFindSpot(level, columns, { ocean: region.ocean, nether: region.nether, pieces: pieces, strict: true });
    if (!spot) spot = bwsFindSpot(level, columns, { ocean: region.ocean, nether: region.nether, pieces: pieces, strict: false });
    if (spot && bwsPlaceAt(level, regionKey, region, spot)) return;
    region.mode = "center";
  }
  while (region.tryIndex < region.ranked.length && region.tryIndex < BWS_MAX_CENTER_TRIES) {
    cell = region.ranked[region.tryIndex];
    if (!level.hasChunk(cell[0], cell[1])) {
      bwsWaitFor(region.dim, cell[0], cell[1], regionKey);
      return;
    }
    region.tryIndex++;
    if (bwsIsClaimed(level, cell[0], cell[1])) continue;
    columns = bwsColumnsByDistance(cell[0] * 16, cell[0] * 16 + 15, cell[1] * 16, cell[1] * 16 + 15, cell[0] * 16 + 8, cell[1] * 16 + 8, 256);
    spot = bwsFindSpot(level, columns, { ocean: region.ocean, nether: region.nether, pieces: null, strict: false });
    if (spot && bwsPlaceAt(level, regionKey, region, spot)) return;
  }
  bwsStoreSet(regionKey, "none");
  region.done = true;
  delete bwsRegions[regionKey];
  bwsLog("no spot for " + regionKey + ", recorded none");
};

// Server tick work: queue items, one flood job at a time, then retries.
const bwsTick = (server) => {
  let start = Date.now();
  let q = global.biomeWaystoneQueue;
  let item = null;
  let job = null;
  let i = 0;
  let pending = [];
  bwsServer = server;
  if (q) {
    while (Date.now() - start < BWS_BUDGET_MS) {
      item = q.poll();
      if (item == null) break;
      bwsHandleItem(item);
    }
  }
  while (Date.now() - start < BWS_BUDGET_MS) {
    if (!bwsFlood) {
      job = bwsFloodStarts.shift();
      if (job === undefined) break;
      bwsBeginFlood(job);
    } else {
      bwsFloodStep();
    }
  }
  if (bwsTickCount % BWS_RETRY_TICKS === 0) {
    pending = bwsRetryLater;
    bwsRetryLater = [];
    for (i = 0; i < pending.length; i++) bwsAttempt(pending[i]);
  }
};

ServerEvents.tick((event) => {
  bwsTickCount++;
  if (bwsTickCount % 2 !== 0) return;
  try {
    bwsTick(event.server);
  } catch (e) {
    bwsWarn("tick", "tick failed: " + e);
  }
});
