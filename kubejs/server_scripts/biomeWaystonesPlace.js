// biomeWaystonesPlace.js: style, claim check, spot search and placement for biome waystones.
// Public functions: bwsStyleFor, bwsIsClaimed, bwsFindSpot, bwsNearWaystone, bwsPlaceWaystone,
// bwsColumnsByDistance, bwsWarn. Helpers start with bwsP. biomeWaystones.js calls these at runtime only.

const $BwsFTBChunksAPI = Java.loadClass("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
const $BwsChunkDimPos = Java.loadClass("dev.ftb.mods.ftblibrary.math.ChunkDimPos");
const $BwsTagKey = Java.loadClass("net.minecraft.tags.TagKey");
const $BwsRegistries = Java.loadClass("net.minecraft.core.registries.Registries");
const $BwsBuiltInRegistries = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
const $BwsRL = Java.loadClass("net.minecraft.resources.ResourceLocation");
const $BwsBlockPos = Java.loadClass("net.minecraft.core.BlockPos");
const $BwsDirection = Java.loadClass("net.minecraft.core.Direction");
const $BwsHeightmap = Java.loadClass("net.minecraft.world.level.levelgen.Heightmap$Types");
const $BwsFluidTags = Java.loadClass("net.minecraft.tags.FluidTags");
const $BwsOrigin = Java.loadClass("net.blay09.mods.waystones.api.WaystoneOrigin");

const BWS_HM_MOTION = $BwsHeightmap.MOTION_BLOCKING_NO_LEAVES;
const BWS_HM_OCEAN = $BwsHeightmap.OCEAN_FLOOR;
const BWS_HORIZONTAL = [$BwsDirection.NORTH, $BwsDirection.SOUTH, $BwsDirection.EAST, $BwsDirection.WEST];
const BWS_TAG_LOGS = $BwsTagKey.create($BwsRegistries.BLOCK, $BwsRL.parse("minecraft:logs"));
const BWS_TAG_LEAVES = $BwsTagKey.create($BwsRegistries.BLOCK, $BwsRL.parse("minecraft:leaves"));

const BWS_GROUND = [
  "dirt_path", "grass_block", "gravel", "cobblestone", "mossy_cobblestone", "stone_bricks", "mossy_stone_bricks",
  "cracked_stone_bricks", "sandstone", "smooth_sandstone", "cut_sandstone", "red_sandstone", "sand", "red_sand",
  "packed_mud", "mud_bricks", "coarse_dirt", "dirt", "podzol", "snow_block", "stone", "andesite", "polished_andesite",
  "blackstone", "polished_blackstone_bricks", "end_stone", "end_stone_bricks", "purpur_block", "prismarine",
  "prismarine_bricks", "dark_prismarine", "terracotta",
].map(function (name) { return "minecraft:" + name; });

let bwsWarned = {};

function bwsWarn(key, msg) {
  let k = String(key);
  if (bwsWarned[k]) return;
  bwsWarned[k] = true;
  console.warn("[biomeWaystones] " + k + ": " + String(msg));
}

// Tested with holder.isTag(id): KubeJS 7 hides Holder.is(TagKey) from scripts.
function bwsBiomeTag(id) {
  return $BwsRL.parse(id);
}

function bwsStyleRule(ids, style) {
  return { tags: ids.map(bwsBiomeTag), style: style };
}

// Built once at load. Native biome tags first, then the mod's has_structure tags.
function bwsBuildStyleRules() {
  let rules = [
    bwsStyleRule(["c:is_nether_forest"], "red_nether_bricks"),
    bwsStyleRule(["c:is_nether"], "blackstone"),
    bwsStyleRule(["c:is_end"], "end_stone"),
    bwsStyleRule(["c:is_ocean"], "prismarine"),
    bwsStyleRule(["c:is_badlands"], "mud_bricks"),
    bwsStyleRule(["c:is_desert", "c:is_sandy", "c:is_dry"], "sandy"),
    bwsStyleRule(["c:is_spooky", "c:is_dead"], "deepslate"),
    bwsStyleRule(["c:is_magical"], "purpur"),
    bwsStyleRule(["c:is_swamp", "c:is_jungle", "c:is_lush", "c:is_mushroom", "c:is_wet", "c:is_dense_vegetation"], "mossy"),
  ];
  let modStyles = ["sandy", "mossy", "blackstone", "deepslate", "end_stone", "mud_bricks", "prismarine", "purpur", "red_nether_bricks"];
  let i = 0;
  for (i = 0; i < modStyles.length; i++) {
    rules.push(bwsStyleRule(["waystones:has_structure/" + modStyles[i] + "_waystone"], modStyles[i]));
  }
  return rules;
}

const BWS_STYLE_RULES = bwsBuildStyleRules();

function bwsHolderHasAny(holder, tags) {
  let i = 0;
  for (i = 0; i < tags.length; i++) {
    if (holder.isTag(tags[i])) return true;
  }
  return false;
}

// Block id of the waystone variant for a biome holder.
function bwsStyleFor(biomeHolder) {
  let i = 0;
  let rule = null;
  for (i = 0; i < BWS_STYLE_RULES.length; i++) {
    rule = BWS_STYLE_RULES[i];
    if (bwsHolderHasAny(biomeHolder, rule.tags)) return "waystones:" + rule.style + "_waystone";
  }
  return "waystones:waystone";
}

// True when FTB Chunks has a claim on the chunk. False on error (logged once).
function bwsIsClaimed(level, cx, cz) {
  let claimed = false;
  let api = null;
  let dimPos = null;
  try {
    api = $BwsFTBChunksAPI.api();
    dimPos = new $BwsChunkDimPos(level.dimension, cx, cz);
    claimed = api.getManager().getChunk(dimPos) != null;
  } catch (err) {
    bwsWarn("claim", err);
    claimed = false;
  }
  return claimed;
}

// Block columns [x, z] inside the box, nearest to (cxBlock, czBlock) first, at most cap entries.
function bwsColumnsByDistance(minX, maxX, minZ, maxZ, cxBlock, czBlock, cap) {
  let all = [];
  let x = 0;
  let z = 0;
  let dx = 0;
  let dz = 0;
  let out = [];
  let i = 0;
  for (x = minX; x <= maxX; x++) {
    for (z = minZ; z <= maxZ; z++) {
      dx = x - cxBlock;
      dz = z - czBlock;
      all.push([dx * dx + dz * dz, x, z]);
    }
  }
  all.sort(function (a, b) { return a[0] - b[0]; });
  for (i = 0; i < all.length && i < cap; i++) {
    out.push([all[i][1], all[i][2]]);
  }
  return out;
}

// Air-like for placement: air, replaceable, or water when the waystone is waterlogged.
// canBeReplaced() is also true for water and lava, so a fluid only counts as open in waterlogged mode.
function bwsOpenFor(st, wl) {
  let fluid = st.getFluidState();
  if (st.isAir()) return true;
  if (fluid.isEmpty()) return st.canBeReplaced();
  return wl && fluid["is(net.minecraft.tags.TagKey)"]($BwsFluidTags.WATER);
}

// Checks one candidate y for column (x, z): ground below, two free blocks, open neighbors, pieces, strict ground.
function bwsCheckAt(level, x, y, z, wl, opts) {
  let minY = 0;
  let ground = null;
  let gs = null;
  let pos = null;
  let up = null;
  let n = null;
  let i = 0;
  let j = 0;
  let inside = false;
  let gid = "";
  let pieces = null;
  minY = level.getMinBuildHeight();
  if (y - 1 <= minY) return false;
  ground = new $BwsBlockPos(x, y - 1, z);
  gs = level.getBlockState(ground);
  if (!gs["isFaceSturdy(net.minecraft.world.level.BlockGetter,net.minecraft.core.BlockPos,net.minecraft.core.Direction)"](level, ground, $BwsDirection.UP)) return false;
  if (gs["is(net.minecraft.tags.TagKey)"](BWS_TAG_LOGS) || gs["is(net.minecraft.tags.TagKey)"](BWS_TAG_LEAVES)) return false;
  if (opts.nether && gs.getFluidState()["is(net.minecraft.tags.TagKey)"]($BwsFluidTags.LAVA)) return false;
  pos = new $BwsBlockPos(x, y, z);
  up = pos.above();
  if (!bwsOpenFor(level.getBlockState(pos), wl)) return false;
  if (!bwsOpenFor(level.getBlockState(up), wl)) return false;
  for (i = 0; i < BWS_HORIZONTAL.length; i++) {
    n = pos.relative(BWS_HORIZONTAL[i]);
    if (!bwsOpenFor(level.getBlockState(n), wl)) return false;
  }
  if (opts.pieces != null) {
    pieces = opts.pieces;
    for (j = 0; j < pieces.size() && !inside; j++) {
      inside = pieces.get(j).getBoundingBox().isInside(ground);
    }
    if (!inside) return false;
    if (opts.strict) {
      gid = String($BwsBuiltInRegistries.BLOCK.getKey(gs.getBlock()));
      if (BWS_GROUND.indexOf(gid) < 0) return false;
    }
  }
  return true;
}

// First valid spot in one column, or null.
function bwsSpotColumn(level, x, z, opts) {
  let y = 0;
  let y2 = 0;
  let wl = false;
  let ground = null;
  let gs = null;
  let fluid = null;
  let nether = opts.nether;
  if (nether) {
    for (y2 = 100; y2 >= 32; y2--) {
      if (bwsCheckAt(level, x, y2, z, false, opts)) return { pos: new $BwsBlockPos(x, y2, z), waterlogged: false };
    }
    return null;
  }
  y = level.getHeight(BWS_HM_MOTION, x, z);
  ground = new $BwsBlockPos(x, y - 1, z);
  gs = level.getBlockState(ground);
  fluid = gs.getFluidState();
  if (!fluid.isEmpty()) {
    if (!(opts.ocean && fluid["is(net.minecraft.tags.TagKey)"]($BwsFluidTags.WATER))) return null;
    wl = true;
    y = level.getHeight(BWS_HM_OCEAN, x, z);
  }
  if (bwsCheckAt(level, x, y, z, wl, opts)) return { pos: new $BwsBlockPos(x, y, z), waterlogged: wl };
  return null;
}

// First column (in the given order) with a valid spot, or null.
function bwsFindSpot(level, columns, opts) {
  let i = 0;
  let spot = null;
  for (i = 0; i < columns.length; i++) {
    try {
      spot = bwsSpotColumn(level, columns[i][0], columns[i][1], opts);
    } catch (err) {
      bwsWarn("spot", err);
      spot = null;
    }
    if (spot) return spot;
  }
  return null;
}

// True when a block whose registry id contains "waystone" is within 8 blocks horizontally and 4 vertically.
function bwsNearWaystone(level, pos) {
  let dx = 0;
  let dy = 0;
  let dz = 0;
  let p = null;
  let id = "";
  try {
    for (dx = -8; dx <= 8; dx++) {
      for (dy = -4; dy <= 4; dy++) {
        for (dz = -8; dz <= 8; dz++) {
          p = pos.offset(dx, dy, dz);
          id = String($BwsBuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()));
          if (id.indexOf("waystone") >= 0) return true;
        }
      }
    }
  } catch (err) {
    bwsWarn("near", err);
  }
  return false;
}

// Sets one property by its serialized name when the block has it. Returns the state.
function bwsWithProp(st, block, name, value) {
  let prop = block.getStateDefinition().getProperty(name);
  let opt = null;
  if (prop == null) return st;
  opt = prop.getValue(value);
  if (!opt.isPresent()) return st;
  return st.setValue(prop, opt.get());
}

// Places a two-block waystone like the mod's WaystoneFeature. True only when both halves were set.
function bwsPlaceWaystone(level, pos, blockId, waterlogged) {
  let block = null;
  let lower = null;
  let upper = null;
  let upPos = null;
  let dirName = "";
  let be = null;
  let up = null;
  let ok = false;
  let wl = waterlogged ? "true" : "false";
  try {
    block = $BwsBuiltInRegistries.BLOCK.get($BwsRL.parse(blockId));
    dirName = ["north", "south", "east", "west"][Math.floor(Math.random() * 4)];
    lower = bwsWithProp(block.defaultBlockState(), block, "half", "lower");
    lower = bwsWithProp(lower, block, "facing", dirName);
    lower = bwsWithProp(lower, block, "origin", "wilderness");
    lower = bwsWithProp(lower, block, "waterlogged", wl);
    upper = bwsWithProp(block.defaultBlockState(), block, "half", "upper");
    upper = bwsWithProp(upper, block, "facing", dirName);
    upper = bwsWithProp(upper, block, "origin", "wilderness");
    upper = bwsWithProp(upper, block, "waterlogged", wl);
  } catch (err) {
    bwsWarn("place-state", err);
    return false;
  }
  upPos = pos.above();
  try {
    level.setBlock(pos, lower, 2);
    level.setBlock(upPos, upper, 2);
    ok = true;
  } catch (err2) {
    bwsWarn("place-set", err2);
    return false;
  }
  try {
    be = level.getBlockEntity(pos);
    if (be) be.initializeWaystone(level, null, $BwsOrigin.WILDERNESS);
    up = level.getBlockEntity(upPos);
    if (up && be) up.initializeFromBase(be);
  } catch (err3) {
    bwsWarn("place-entity", err3);
  }
  return ok;
}

console.info("[SOCIETY] biomeWaystonesPlace.js loaded");
