// Minimal KubeJS / Minecraft / Sable stubs for voidFall.js and voidFallGuard.js.
// Used by Rhino2101Harness.java through run_void_fall.sh.
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = {
  info: function (m) { OUT.push('     log: ' + m); },
  error: function (m) { RESULT++; OUT.push('FAIL err: ' + m); },
};
var H = { tick: null, out: null, native: {} };
var ServerEvents = { tick: function (fn) { H.tick = fn; } };
var PlayerEvents = { loggedOut: function (fn) { H.out = fn; } };
var NativeEvents = { onEvent: function (prio, cls, fn) { H.native[cls.name] = fn; } };
var global = { runtime: {} };
// Entity classes of the stubs: an Ent is an instance of one of them.
function Ent() {}
function Living() {}
Living.prototype = new Ent();
function Horse() {}
Horse.prototype = new Living();
function Vehicle() {}
Vehicle.prototype = new Ent();
var SABLE = { getTrackingOrVehicleSubLevel: function (p) { return p.ship; } };
SABLE['getContaining(net.minecraft.world.entity.Entity)'] = function (p) { return p.plot || null; };
// Create: entity.deck is the contraption it stands or sits on, with its vertical speed in blocks per second.
var Contraption = function () {};
var CLASSES = {
  'com.pipinha.skybound.hull.CreateDecks': {
    aboard: function (e) { return e.deck || (e.vehicle && e.vehicle.deck) || null; },
    verticalSpeed: function (deck) { return deck.speed; },
  },
  'com.simibubi.create.content.contraptions.AbstractContraptionEntity': Contraption,
  'dev.ryanhcode.sable.Sable': { HELPER: SABLE },
  'net.minecraft.world.entity.LivingEntity': Living,
  'net.minecraft.world.entity.vehicle.VehicleEntity': Vehicle,
  'net.minecraft.world.entity.animal.horse.AbstractHorse': Horse,
  'com.evandev.redomesticate.util.TameableUtils': {
    isTamed: function (p) { return !!p.owner; },
    getOwnerUUIDOf: function (p) { return p.owner || null; },
  },
  'net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket': function (v) { this.id = v.uuid; this.y = v.y; },
  'net.minecraft.world.level.levelgen.Heightmap$Types': { MOTION_BLOCKING_NO_LEAVES: 'surface' },
  'net.minecraft.core.BlockPos': function (x, y, z) { this.x = x; this.y = y; this.z = z; },
  'net.minecraft.core.Direction': { UP: 'up' },
  'net.minecraft.world.level.block.Blocks': { MAGMA_BLOCK: 'magma' },
  'net.neoforged.bus.api.EventPriority': { HIGHEST: 'HIGHEST' },
  'net.minecraft.world.damagesource.DamageTypes': { FELL_OUT_OF_WORLD: 'out_of_world' },
  'net.minecraft.tags.DamageTypeTags': { IS_FALL: 'is_fall' },
  'net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent': { name: 'damage' },
  'net.neoforged.neoforge.event.entity.living.LivingFallEvent': { name: 'fall' },
};
var Java = { loadClass: function (n) { if (!CLASSES[n]) throw 'no stub: ' + n; return CLASSES[n]; } };

function block(kind) {
  var b = {
    isAir: function () { return kind === 'air'; },
    getFluidState: function () { return { isEmpty: function () { return kind !== 'lava'; } }; },
    isFaceSturdy: function () { return kind !== 'lava'; },
  };
  b['is(net.minecraft.world.level.block.Block)'] = function (o) { return kind === o; };
  return b;
}
function makeLevel(id, min, height, logical, ceiling, at) {
  var level = {
    dimension: id, entities: [], blocked: null, searches: 0,
    getEntitiesWithin: function () { level.searches++; return level.entities; },
    getHeight: function (type, x, z) {
      var y = min + height - 1;
      for (; y >= min; y--) if (at && at(x, y, z) !== 'air') return y + 1;
      return min;
    },
    isClientSide: function () { return false; },
    getMinBuildHeight: function () { return min; },
    getMaxBuildHeight: function () { return min + height; },
    dimensionType: function () {
      return { hasCeiling: function () { return ceiling; }, logicalHeight: function () { return logical; } };
    },
    getBlockState: function (p) { return block(at ? at(p.x, p.y, p.z) : 'air'); },
  };
  level['noCollision(net.minecraft.world.entity.Entity,net.minecraft.world.phys.AABB)'] = function (e, box) {
    return !level.blocked || !level.blocked(box);
  };
  return level;
}
function makeShip(speed) { return { v: speed, latestLinearVelocity: { y: function () { return speed; } } }; }
// What players, animals and vehicles share. The position is the box (one block wide, no size).
function fill(p, name, level, y) {
  var key;
  var common = {
    uuid: name, level: level, x: 10.5, y: y, z: -3.5, ship: null, plot: null, ground: false, vehicle: null, riders: [],
    removed: false, water: false, reset: 0, fallDistance: 0, hurtMarked: false, effects: [], tps: 0, speed: -3,
    isAlive: function () { return !p.removed; },
    isRemoved: function () { return p.removed; },
    isPassenger: function () { return p.vehicle !== null; },
    isVehicle: function () { return p.riders.length > 0; },
    getPassengers: function () { return p.riders; },
    getRootVehicle: function () { return p.vehicle ? p.vehicle.getRootVehicle() : p; },
    getBbHeight: function () { return 1.6; },
    getBoundingBox: function () {
      return {
        move: function (x, yy, z) { return { x: p.x + x, y: p.y + yy, z: p.z + z }; },
        inflate: function () { return this; },
      };
    },
    onGround: function () { return p.ground; },
    setOnGround: function (v) { p.ground = v; },
    isInWater: function () { return p.water; },
    isInLava: function () { return false; },
    resetFallDistance: function () { p.reset++; p.fallDistance = 0; },
    potionEffects: { add: function (id) { p.effects.push(id); } },
  };
  for (key in common) p[key] = common[key];
  p['teleportTo(double,double,double)'] = function (x, yy, z) {
    p.tps++; p.x = x; p.y = yy; p.z = z;
    seat(p);
  };
  p.setMotion = function (x, yy) { p.speed = yy; };
  return p;
}
function seat(p) { p.riders.forEach(function (r) { r.x = p.x; r.y = p.y + 1; r.z = p.z; seat(r); }); }
function ride(rider, vehicle) { rider.vehicle = vehicle; vehicle.riders.push(rider); seat(vehicle); }
function leave(rider) {
  if (rider.vehicle) rider.vehicle.riders = rider.vehicle.riders.filter(function (r) { return r !== rider; });
  rider.vehicle = null;
}
function makeMount(type, kind, level, y, owner) {
  var m = fill(new kind(), type + '#' + (++IDS), level, y);
  m.type = type;
  m.owner = owner || null;
  m.isPlayer = function () { return false; };
  m.isTamed = function () { return false; };
  level.entities.push(m);
  return m;
}
var IDS = 0;
function makePlayer(name, level, y) {
  var tags = {};
  var p = fill(new Living(), name, level, y);
  var own = {
    username: name, alive: true, spectator: false, ladder: false, ab: { flying: false }, packets: [],
    persistentData: {
      getBoolean: function (k) { return !!tags[k]; },
      putBoolean: function (k, v) { tags[k] = v; },
      remove: function (k) { delete tags[k]; },
    },
    isPlayer: function () { return true; },
    isAlive: function () { return p.alive; },
    isSpectator: function () { return p.spectator; },
    getAbilities: function () { return p.ab; },
    onClimbable: function () { return p.ladder; },
    getYRot: function () { return 0; },
    getXRot: function () { return 0; },
    connection: {},
  };
  var key;
  for (key in own) p[key] = own[key];
  p.connection['send(net.minecraft.network.protocol.Packet)'] = function (packet) { p.packets.push(packet); };
  p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'] = function (l, x, yy, z) {
    leave(p); p.tps++; p.x = x; p.y = yy; p.z = z;
  };
  p.safe = function () { return !!tags.pipinhaVoidFall; };
  return p;
}
var NOW = 1000;
function tick(players, n) {
  var i = 0;
  for (i = 0; i < (n || 1); i++) {
    NOW++;
    H.tick({ server: { getTickCount: function () { return NOW; }, players: players } });
  }
}
function damaged(p, kind) {
  var ev = { c: false, getEntity: function () { return p; }, setCanceled: function (v) { ev.c = v; }, getSource: function () { return src; } };
  var src = {};
  src['is(net.minecraft.resources.ResourceKey)'] = function (k) { return k === kind; };
  src['is(net.minecraft.tags.TagKey)'] = function () { return kind === 'fall'; };
  H.native.damage(ev);
  return !ev.c;
}
function landingMultiplier(p) {
  var ev = { m: 1, getEntity: function () { return p; }, setDamageMultiplier: function (v) { ev.m = v; } };
  H.native.fall(ev);
  return ev.m;
}
