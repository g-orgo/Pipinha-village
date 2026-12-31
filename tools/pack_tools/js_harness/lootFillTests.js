// Stubs + tests for kubejs/server_scripts/loot/emptyContainerLoot.js, run by run_loot_fill.sh
// through Rhino2101Harness (evaluates: this file's stub part, the script, then runTests()).
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var WARN = [];
var console = { info: function (m) { OUT.push('     ' + m); }, warn: function (m) { WARN.push(m); OUT.push('     WARN: ' + m); }, error: function (m) { OUT.push('     ERR: ' + m); RESULT++; } };
var global = { timed: function (name, fn) { return fn; } };
var PLACED = null;
var BlockEvents = { placed: function (fn) { PLACED = fn; } };
var TICK = null;
var ServerEvents = { tick: function (fn) { TICK = fn; } };
var CHUNK_LOAD = null;
var NativeEvents = { onEvent: function (cls, fn) { CHUNK_LOAD = fn; } };
var CLAIMED = {};
var API = {
  isManagerLoaded: function () { return true; },
  getManager: function () { return { getChunk: function (p) { return CLAIMED[p.key] || null; } }; },
};
function RL(id) { this.id = id; }
RL.prototype.toString = function () { return this.id; };
function key(id) { var rl = new RL(id); return { location: function () { return rl; } }; }
var Java = {
  loadClass: function (name) {
    if (name === 'net.minecraft.resources.ResourceLocation') return { parse: function (id) { return new RL(id); } };
    if (name === 'net.minecraft.resources.ResourceKey') return { create: function (reg, rl) { return { location: function () { return rl; } }; } };
    if (name === 'net.minecraft.core.registries.Registries') return { LOOT_TABLE: 'loot_table' };
    if (name.indexOf('FTBChunksAPI') >= 0) return { api: function () { return API; } };
    if (name.indexOf('ChunkDimPos') >= 0) return function (dim, x, z) { this.key = dim + ':' + x + ',' + z; };
    if (name === 'java.util.concurrent.ConcurrentLinkedQueue') return function () {
      var items = [];
      this.add = function (v) { items.push(v); };
      this.poll = function () { return items.length ? items.shift() : null; };
      this.isEmpty = function () { return !items.length; };
      this.size = function () { return items.length; };
    };
    if (name.indexOf('ChunkEvent$Load') >= 0) return name;
    throw 'unexpected class ' + name;
  },
};
// container stub: id, slots, table id or null, empty flag, position
function be(id, slots, table, empty, x, y, z, flagged) {
  var data = { flag: !!flagged };
  var b = {
    table: table ? key(table) : null,
    empty: empty,
    getLootTable: function () { return b.table; },
    setLootTable: function (k) { b.table = k; },
    isEmpty: function () { return b.empty; },
    getContainerSize: function () { return slots; },
    isRemoved: function () { return false; },
    getBlockState: function () { return { getBlock: function () { return { getDescriptionId: function () { return 'block.' + id.replace(':', '.'); } }; } }; },
    getPersistentData: function () {
      return { getBoolean: function (k) { return k === 'pipinha_loot_checked' && data.flag; }, putBoolean: function (k, v) { if (k === 'pipinha_loot_checked') data.flag = v; } };
    },
    setChanged: function () {},
    getBlockPos: function () { return { getX: function () { return x; }, getY: function () { return y; }, getZ: function () { return z; } }; },
    flagged: function () { return data.flag; },
  };
  b['setLootTable(net.minecraft.resources.ResourceKey)'] = function (k) { b.table = k; };
  return b;
}
function plain() { return { getBlockState: function () { return null; } }; }
function level(list) {
  return {
    dimension: 'minecraft:overworld',
    isClientSide: function () { return false; },
    getChunk: function () {
      return { getBlockEntities: function () { return { values: function () { var i = 0; return { iterator: function () { return { hasNext: function () { return i < list.length; }, next: function () { return list[i++]; } }; } }; } }; } };
    },
    getBlockEntity: function () { return list[0]; },
  };
}
function tbl(b) { return b.table ? String(b.table.location()) : null; }

function runTests() {
  var fridge = be('refurbished_furniture:light_fridge', 9, null, true, 0, 70, 0);
  var freezer = be('refurbished_furniture:dark_freezer', 9, null, true, 1, 70, 0);
  var kitchen = be('refurbished_furniture:oak_kitchen_drawer', 9, null, true, 2, 70, 0);
  var sink = be('refurbished_furniture:white_basin', 6, null, true, 3, 70, 0);
  var wardrobe = be('another_furniture:oak_wardrobe', 18, null, true, 4, 70, 0);
  var desk = be('refurbished_furniture:oak_desk', 9, null, true, 5, 70, 0);
  var office = be('minecraft:chest', 27, 'sunlit:chests/office', false, 10, 70, 10);
  var upstairs = be('minecraft:chest', 27, 'sunlit:chests/bedroom', false, 12, 77, 12);
  var coldSrc = be('refurbished_furniture:light_fridge', 9, 'sunlit:chests/fridge', false, 11, 70, 11);
  var barrel = be('minecraft:barrel', 27, null, true, 11, 70, 12);
  var top = be('minecraft:barrel', 27, null, true, 12, 78, 12);
  var full = be('minecraft:chest', 27, null, false, 13, 70, 13);
  var done = be('minecraft:chest', 27, null, true, 14, 70, 14, true);
  var hopper = be('minecraft:hopper', 5, null, true, 15, 70, 15);
  var pot = be('supplementaries:jar', 1, null, true, 15, 71, 15);
  var n = pipinhaFillContainers(level([fridge, freezer, kitchen, sink, wardrobe, desk, office, upstairs, coldSrc, barrel, top, full, done, hopper, pot, plain()]), 3, 4);
  check('fridge gets cold food table', tbl(fridge) === 'sunlit:chests/fridge');
  check('freezer gets cold food table', tbl(freezer) === 'sunlit:chests/fridge');
  check('kitchen drawer gets kitchen', tbl(kitchen) === 'sunlit:chests/kitchen');
  check('basin gets bathroom', tbl(sink) === 'sunlit:chests/bathroom');
  check('wardrobe gets clothing', tbl(wardrobe) === 'sunlit:chests/clothing');
  check('desk gets office', tbl(desk) === 'sunlit:chests/office');
  check('barrel copies nearest same-floor table (not the fridge)', tbl(barrel) === 'sunlit:chests/office');
  check('upper floor barrel copies the upper floor chest', tbl(top) === 'sunlit:chests/bedroom');
  check('container with items is not filled but is flagged', tbl(full) === null && full.flagged());
  check('flagged empty container is not refilled', tbl(done) === null);
  check('hopper is skipped', tbl(hopper) === null);
  check('one slot jar is skipped', tbl(pot) === null);
  check('containers with a table get flagged', office.flagged() && coldSrc.flagged());
  check('filled count', n === 8);

  var drawer = be('refurbished_furniture:oak_drawer', 9, null, true, 0, 70, 0);
  var chest = be('minecraft:chest', 27, null, true, 1, 70, 0);
  pipinhaFillContainers(level([drawer, chest]), 5, 5);
  check('drawer without neighbor gets bedroom', tbl(drawer) === 'sunlit:chests/bedroom');
  check('chest without neighbor gets home', tbl(chest) === 'sunlit:chests/home');

  var moaFridge = be('moa_cookery:refrigerador', 9, null, true, 10, 70, 0);
  var moaAla = be('moa_cookery:ala_roble', 9, null, true, 11, 70, 0);
  var moaLavabo = be('moa_bath:lavabo_roble', 9, null, true, 12, 70, 0);
  var moaFre = be('moa_cookery:fre_roble', 9, null, true, 13, 70, 0);
  var moaCaj = be('moa_cookery:caj_roble', 9, null, true, 14, 70, 0);
  pipinhaFillContainers(level([moaFridge, moaAla, moaLavabo, moaFre, moaCaj]), 9, 9);
  check('MOA fridge gets cold food table', tbl(moaFridge) === 'sunlit:chests/fridge');
  check('MOA wall cupboard gets kitchen', tbl(moaAla) === 'sunlit:chests/kitchen');
  check('MOA sink and basin get bathroom', tbl(moaLavabo) === 'sunlit:chests/bathroom' && tbl(moaFre) === 'sunlit:chests/bathroom');
  check('MOA drawer without neighbor gets bedroom', tbl(moaCaj) === 'sunlit:chests/bedroom');

  var modChest = be('minecraft:chest', 27, 'mvs:chests/house', false, 0, 70, 0);
  var modBarrel = be('minecraft:barrel', 27, null, true, 2, 70, 0);
  pipinhaFillContainers(level([modChest, modBarrel]), 6, 6);
  check('mod structure barrel follows the structure chest', tbl(modBarrel) === 'mvs:chests/house');

  CLAIMED['minecraft:overworld:7,7'] = 'me';
  var base = be('minecraft:chest', 27, null, true, 0, 70, 0);
  check('claimed chunk is skipped', pipinhaFillContainers(level([base]), 7, 7) === 0 && tbl(base) === null && !base.flagged());

  var plot = be('minecraft:chest', 27, null, true, 0, 70, 0);
  check('Sable plot is skipped', pipinhaFillContainers(level([plot]), 1280000, 1280000) === 0 && tbl(plot) === null);

  var placed = be('minecraft:chest', 27, null, true, 0, 70, 0);
  PLACED({ player: {}, level: level([placed]), block: { pos: {} } });
  check('player placed container gets flagged', placed.flagged());
  check('and is never filled', pipinhaFillContainers(level([placed]), 8, 8) === 0 && tbl(placed) === null);

  // Fauna & Orchestra inn: 13 barrels and a chest without loot table, reached through the chunk queue
  var inn = [be('minecraft:chest', 27, null, true, 0, 67, 0)];
  for (var i = 0; i < 13; i++) inn.push(be('minecraft:barrel', 27, null, true, i, 66, 1));
  var loaded = { '-37,66': true, '1,1': true, '2,2': true };
  var world = function (dim, list) {
    var l = level(list);
    l.dimension = dim;
    l.count = list.length;
    l.hasChunk = function (x, z) { return !!loaded[x + ',' + z]; };
    return l;
  };
  var hut = be('minecraft:barrel', 27, null, true, 0, 40, 0);
  var cavern = be('minecraft:barrel', 27, null, true, 0, 40, 0);
  var far = world('minecraft:overworld', inn), nether = world('minecraft:the_nether', [hut]), skull = world('society:skull_cavern', [cavern]);
  var load = function (l, x, z) { CHUNK_LOAD({ level: l, chunk: { pos: { x: x, z: z }, getBlockEntitiesPos: function () { return { isEmpty: function () { return !l.count; } }; } } }); };
  load(far, 50, 50);
  load(far, -37, 66);
  load(nether, 1, 1);
  load(skull, 2, 2);
  load(world('minecraft:overworld', []), 9, 9);
  check('every vanilla dimension chunk with block entities is queued, and no other', global.pipinhaLootFillQueue.size() === 3);
  // the time budget may spread the queue over more than one tick
  for (var t = 0; t < 5; t++) TICK({ server: { getAllLevels: function () { return [far, nether, skull]; } } });
  check('inn barrels and chest all get loot', inn.every(function (b) { return tbl(b) === 'sunlit:chests/home' && b.flagged(); }));
  check('nether structure gets loot', tbl(hut) === 'sunlit:chests/home');
  check('other dimensions are left alone', tbl(cavern) === null);
  check('queue is drained', global.pipinhaLootFillQueue.isEmpty());
  inn.forEach(function (b) { b.table = null; });
  load(far, -37, 66);
  TICK({ server: { getAllLevels: function () { return [far]; } } });
  check('looted containers are not refilled on reload', inn.every(function (b) { return tbl(b) === null; }));
  check('no warnings', WARN.length === 0);
}
