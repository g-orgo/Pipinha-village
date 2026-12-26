// Minimal stubs for startup_scripts/petTaming.js and forgeEvents/petFirstInteraction.js.
// Used by HostileToggleHarness.java through run_pet_adopt.sh.
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = {
  info: function (m) { OUT.push('     log: ' + m); },
  error: function (m) { OUT.push('     err: ' + m); },
};
function Tamable() {}
function Other() {}
var FAIL_AI = false;
var CLASSES = {
  'net.minecraft.world.entity.TamableAnimal': Tamable,
  'com.evandev.redomesticate.util.TameableUtils': {
    isTamed: function (t) { return t.tamed; },
    getOwnerUUIDOf: function (t) { return t.owner; },
  },
  'com.evandev.redomesticate.content.entity.ai.UniversalAIManager': {
    applyPetAI: function (t) { if (FAIL_AI) throw 'ai failure'; t.ai++; },
  },
  'net.neoforged.bus.api.EventPriority': { HIGHEST: 'HIGHEST' },
  'net.minecraft.world.InteractionResult': { SUCCESS: 'SUCCESS', PASS: 'PASS' },
};
var Java = { loadClass: function (n) { return CLASSES[n] || Other; } };
var Platform = { isLoaded: function () { return false; }, isClientEnvironment: function () { return false; } };
var Text = { translatable: function (key) { return { green: function () { return key; }, gold: function () { return key; } }; } };
var Item = { of: function (id) { return { getHoverName: function () { return id; } }; } };
var STATUS = null;
var CLICK = null;
var NativeEvents = { onEvent: function (p, c, fn) { CLICK = fn; } };
var global = {
  runtime: {},
  checkEntityTag: function (t, tag) { return tag === 'society:tame_by_petting' && t.tagged; },
  isModePetOf: function (p, t) { return t.tamed && t.owner === p.uuid; },
  keepsOwnClick: function (t) { return !!t.mount; },
  petModeKeepAfterClick: function () {},
  sunlitShouldPetFirst: function () { return false; },
};
function mob(tamed, owner, vanilla) {
  var t = vanilla ? new Tamable() : {};
  t.type = 'minecraft:cow'; t.uuid = 'mob'; t.tagged = true; t.tamed = tamed; t.owner = owner; t.ai = 0; t.command = 0;
  t['redomesticate$setTame'] = function (v) { t.tamed = v; };
  t['redomesticate$setTameOwnerUUID'] = function (v) { if (v === 'broken') throw 'owner failure'; t.owner = v; };
  t['redomesticate$setCommand'] = function (v) { t.command = v; };
  t.setPersistenceRequired = t.setTarget = t.setLastHurtByMob = function () {};
  t.getNavigation = function () { return { stop: function () {} }; };
  t.getBbHeight = function () { return 1; };
  t.getDisplayName = function () { return 'cow'; };
  return t;
}
function click(uuid, target, itemId, fake) {
  var level = { isClientSide: function () { return false; }, getLevelData: function () { return { getGameTime: function () { return 1; } }; }, spawnParticles: function () {} };
  var item = { id: itemId || 'minecraft:air', isEmpty: function () { return !itemId; } };
  var player = { uuid: uuid, username: uuid, level: level, server: {}, isFake: function () { return !!fake; }, getItemInHand: function () { return item; }, setStatusMessage: function (m) { STATUS = m; } };
  var ev = { canceled: false, getEntity: function () { return player; }, getTarget: function () { return target; }, getHand: function () { return 'MAIN_HAND'; }, setCanceled: function (v) { ev.canceled = v; }, setCancellationResult: function () {} };
  CLICK(ev);
  return ev;
}
