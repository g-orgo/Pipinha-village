// Stubs for the affection progression: global.applyAffectionPerks (its block of zz_port_globals_misc.js), petTraits.js, petAuras.js.
var OUT = [], RESULT = 0, ERRORS = [], TICKS = [], COMMANDS = [], EFFECTS = [], ATTACK = null, LATER = [], HARVEST = [];
function check(name, ok) { OUT.push((ok ? 'ok   ' : 'FAIL ') + name); if (!ok) RESULT++; }
var console = { info: function () {}, log: function () {}, error: function (m) { ERRORS.push(String(m)); } };
var global = {
  timed: function (name, fn) { return fn; },
  runtime: {},
  petScareRadius: function (h) { return h < 5 ? 6 : 6 + 2 * (h - 4); },
  isTamedAnimal: function (a) { return a.owner !== null; },
};
function Ownable() {}
function Params() {}
Params.Builder = function () { this.withParameter = function (k, v) { this.tool = v; return this; }; this.withLuck = function () { return this; }; };
var CLASSES = {
  'net.minecraft.world.entity.OwnableEntity': Ownable,
  'com.evandev.redomesticate.util.TameableUtils': { getOwnerUUIDOf: function (a) { return a.owner; } },
  'net.minecraft.core.registries.BuiltInRegistries': { ATTRIBUTE: { getHolder: function (id) { return { orElse: function () { return id; } }; } } },
  'net.minecraft.resources.ResourceLocation': { fromNamespaceAndPath: function (n, p) { return n + ':' + p; } },
  'net.minecraft.world.entity.ai.attributes.AttributeModifier': function (id, amount, op) { this.id = id; this.amount = function () { return amount; }; },
  'net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation': { ADD_VALUE: 1, ADD_MULTIPLIED_BASE: 2 },
  'net.minecraft.world.level.storage.loot.LootParams': Params,
};
var Java = { loadClass: function (n) { return CLASSES[n] || {}; } };
var NativeEvents = { onEvent: function (type, fn) { ATTACK = fn; } };
var ServerEvents = { tick: function (fn) { TICKS.push(fn); } };
var LEVEL = { isClientSide: function () { return false; }, getEntitiesWithin: function () { return WORLD; } };
var SERVER = { runCommandSilent: function (c) { COMMANDS.push(c); }, scheduleInTicks: function (n, fn) { LATER.push(fn); } };
var ME = {
  uuid: 'p1', username: 'me', level: LEVEL, server: SERVER, boundingBox: { inflate: function () { return null; } }, pickaxe: true,
  isAlive: function () { return true; }, isSpectator: function () { return false; }, isFake: function () { return false; }, getLuck: function () { return 0; },
  getMainHandItem: function () { return { copy: function () { return { canPerformAction: function () { return ME.pickaxe; } }; } }; },
  potionEffects: { add: function (e, d, a) { EFFECTS.push(e + ':' + a); } },
};
var WORLD = [];
// Every attribute exists but flying speed; range is the distance to the player.
function pet(type, affection, range, owner) {
  var data = { affection: affection }, mods = {};
  var a = { type: type, uuid: 'u-' + type, owner: owner === undefined ? 'p1' : owner, level: LEVEL, ore: 0, drops: 0, mods: mods };
  a.persistentData = { getInt: function (k) { return data[k] || 0; }, putInt: function (k, v) { data[k] = v; }, getBoolean: function () { return false; } };
  a.isLiving = a.isAlive = function () { return true; };
  a.isPlayer = a.isTame = function () { return false; };
  a['distanceTo(net.minecraft.world.entity.Entity)'] = function () { return range || 0; };
  a.getOreType = function () { return a.ore; };
  a.dropOre = function () { a.drops++; a.ore = 0; };
  a.getAttribute = function (id) {
    if (id === 'minecraft:flying_speed') return null;
    return {
      getModifier: function (m) { return mods[m] || null; },
      'removeModifier(net.minecraft.resources.ResourceLocation)': function (m) { delete mods[m]; },
      addPermanentModifier: function (m) { mods[m.id] = m; },
    };
  };
  return a;
}
function perk(a, name) { var m = a.mods['society:affection_' + name]; return m ? Math.round(m.amount() * 1000) / 1000 : 0; }
