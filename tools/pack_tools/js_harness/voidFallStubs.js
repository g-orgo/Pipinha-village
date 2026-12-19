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
var CLASSES = {
  'dev.ryanhcode.sable.Sable': { HELPER: { getTrackingOrVehicleSubLevel: function (p) { return p.ship; } } },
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
  return {
    dimension: id,
    isClientSide: function () { return false; },
    getMinBuildHeight: function () { return min; },
    getMaxBuildHeight: function () { return min + height; },
    dimensionType: function () {
      return { hasCeiling: function () { return ceiling; }, logicalHeight: function () { return logical; } };
    },
    getBlockState: function (p) { return block(at ? at(p.x, p.y, p.z) : 'air'); },
  };
}
function makeShip(speed) { return { v: speed, latestLinearVelocity: { y: function () { return speed; } } }; }
function makePlayer(name, level, y) {
  var tags = {};
  var p = {
    username: name, uuid: name, level: level, x: 10.5, y: y, z: -3.5, ship: null, ground: false, riding: false,
    alive: true, spectator: false, water: false, ladder: false, ab: { flying: false }, tps: 0, effects: [], reset: 0,
    persistentData: {
      getBoolean: function (k) { return !!tags[k]; },
      putBoolean: function (k, v) { tags[k] = v; },
      remove: function (k) { delete tags[k]; },
    },
    potionEffects: { add: function (id) { p.effects.push(id); } },
    isPlayer: function () { return true; },
    isAlive: function () { return p.alive; },
    isSpectator: function () { return p.spectator; },
    getAbilities: function () { return p.ab; },
    onGround: function () { return p.ground; },
    setOnGround: function (v) { p.ground = v; },
    isPassenger: function () { return p.riding; },
    onClimbable: function () { return p.ladder; },
    isInWater: function () { return p.water; },
    isInLava: function () { return false; },
    getYRot: function () { return 0; },
    getXRot: function () { return 0; },
    resetFallDistance: function () { p.reset++; },
  };
  p['teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)'] = function (l, x, yy, z) {
    p.tps++; p.x = x; p.y = yy; p.z = z; p.riding = false;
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
