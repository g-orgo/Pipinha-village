// Where a villager that fell into the void goes back to: global.runtime.villagerHomeSpot of
// villagerHomeMechanics.js. Runs after homeStubs.js, with the real JOML, Sable and NBT classes.
var placedHome = null;
var brokenHome = null;
var BlockEvents = { placed: function (id, f) { placedHome = f; }, broken: function (id, f) { brokenHome = f; } };
var EntityEvents = { spawned: function () {} };
var ServerEvents = { tick: function () {} };
var global = {
  runtime: {},
  nbtStr: function (t) { return t === undefined || t === null ? '' : String(t).replace(/^"|"$/g, ''); },
};
var SABLE = {};
function makePos(x, y, z) { return { getX: function () { return x; }, getY: function () { return y; }, getZ: function () { return z; } }; }
function makeHome(level, x, y, z, npc) {
  var block = { id: 'society:villager_home', x: x, y: y, z: z, pos: makePos(x, y, z), popItem: function () {},
    getEntityData: function () { return { data: { type: '"market"', placer: '"P1"', boundNpc: '"' + npc + '"' } }; } };
  level.blocks[[x, y, z].join(' ')] = block;
  return block;
}
function makeNpc(level, uuid, home) {
  return { level: level, getUuid: function () { return uuid; }, hasHomePosition: function () { return !!home; }, getHomePosition: function () { return home; } };
}
function at(spot, x, y, z) { return !!spot && Math.abs(spot[0] - x) < 0.01 && Math.abs(spot[2] - z) < 0.01 && spot[1] > y + 0.12 && spot[1] < y + 0.6; }
CLASSES['dev.ryanhcode.sable.Sable'].HELPER = SABLE;
SABLE['getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)'] = function (level, pos) {
  return level.ships.filter(function (s) { return s.owns(pos.getX()); })[0] || null;
};
SABLE['projectOutOfSubLevel(net.minecraft.world.level.Level,net.minecraft.core.Position)'] = function (level, v) {
  var V = REAL.load('org.joml.Vector3d');
  var Vec3 = REAL.load('net.minecraft.world.phys.Vec3');
  var out = level.ships[0].pose['transformPosition(org.joml.Vector3d)'](new V(v[0], v[1], v[2]));
  return new Vec3(out.x(), out.y(), out.z());
};
CLASSES['net.minecraft.world.phys.Vec3'] = { atBottomCenterOf: function (p) { return [p.getX() + 0.5, p.getY(), p.getZ() + 0.5]; } };
CLASSES['dev.ryanhcode.sable.api.sublevel.SubLevelContainer'] = {
  'getContainer(net.minecraft.server.level.ServerLevel)': function (level) { return { getAllSubLevels: function () { return level.ships; } }; },
};
function setup() {
  var Tag = REAL.load('net.minecraft.nbt.CompoundTag');
  var level = makeLevel('minecraft:overworld');
  level.blocks = {}; level.ships = []; level.chunks = [];
  level.server = { persistentData: new Tag(), getEntities: function () { return []; }, runCommandSilent: function () {} };
  level.getLevel = function () { return { getServer: function () { return level.server; } }; };
  level.getBlock = function (x, y, z) { return level.blocks[[x, y, z].join(' ')] || { id: 'minecraft:air' }; };
  level['getChunk(int,int)'] = function (x, z) { level.chunks.push(x + ' ' + z); };
  return level;
}
// A contraption whose plot is around x 20000000.
function addShip(level, x, y, z, homes) {
  var ship = makeShip(x, y, z);
  ship.pose.rotationPoint().set(20000000, 100, 0);
  ship.owns = function (px) { return px > 19000000; };
  ship.getPlot = function () {
    return { getLoadedChunks: function () { return [{ getChunk: function () { return { getBlockEntities: function () { return { keySet: function () { return homes; } }; } }; } }]; } };
  };
  level.ships.push(ship);
  return ship;
}
function runVoidTests() {
  var spotOf = global.runtime.villagerHomeSpot;
  var level = setup();
  var home = makeHome(level, 40, 70, -9, 'N1');
  var npc = makeNpc(level, 'N1', makePos(40, 70, -9));
  var ship = null;
  var player = { getUuid: function () { return 'P1'; }, give: function () {}, isCreative: function () { return false; }, username: 'T', tell: function () {}, x: 0, y: 0, z: 0, persistentData: {} };
  check('home on the ground', at(spotOf(npc), 40.5, 70, -8.5));
  check('its chunk is loaded first', level.chunks[0] === '2 -1');
  check('point saved once', Object.keys(level.points.map).length === 1 && at(spotOf(npc), 40.5, 70, -8.5) && Object.keys(level.points.map).length === 1);
  check('villager of another home gets nothing', spotOf(makeNpc(level, 'N2', makePos(40, 70, -9))) === null);
  check('villager without a home gets nothing', spotOf(makeNpc(level, 'N3', null)) === null);
  Text = { translatable: function () { var t = { gold: function () { return t; }, red: function () { return t; } }; return t; } };
  Item = { of: function (s) { return s; } };
  rnd = function () { return 1; };
  brokenHome({ block: home, player: player, level: level, server: level.server, cancel: function () {} });
  check('home taken down: point removed', Object.keys(level.points.map).length === 0 && !level.server.persistentData.getCompound('pipinhaNpcHomePoints').contains('N1'));

  // Placed before the points existed: only the contraption knows the home.
  level = setup();
  makeHome(level, 20000003, 101, 2, 'N4');
  ship = addShip(level, 100, 130, 100, [makePos(20000001, 101, 2), makePos(20000003, 101, 2)]);
  npc = makeNpc(level, 'N4', makePos(5, 60, 5));
  check('home on a contraption', at(spotOf(npc), 103.5, 131, 102.5));
  ship.pose.position().set(500, 90, -200);
  check('contraption moved: villager goes to where it is now', at(spotOf(npc), 503.5, 91, -197.5));
  level.ships = [];
  check('contraption unloaded: still found', at(spotOf(npc), 503.5, 91, -197.5));
  npc.level = setup();
  check('another dimension or world: nothing', spotOf(npc) === null);

  check('real methods of Sable and Minecraft', REAL.has('dev.ryanhcode.sable.api.sublevel.SubLevelContainer', 'getContainer', 'net.minecraft.server.level.ServerLevel')
    && REAL.has('dev.ryanhcode.sable.sublevel.plot.LevelPlot', 'getLoadedChunks', '') && REAL.has('dev.ryanhcode.sable.sublevel.SubLevel', 'getPlot', '')
    && REAL.has('net.minecraft.world.level.Level', 'getChunk', 'int,int') && REAL.has('net.minecraft.world.level.chunk.ChunkAccess', 'getBlockEntitiesPos', ''));
}
var Item = null;
var rnd = null;
