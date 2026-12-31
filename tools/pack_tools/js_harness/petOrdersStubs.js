// Stubs for server_scripts/entities/petAssistOwner.js and petModeWheel.js. The two server scripts run
// with a frozen global, as in the game, where writing to it stops the script.
var OUT = [], RESULT = 0, ERRORS = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = { info: function () {}, error: function (m) { ERRORS++; OUT.push('     err: ' + m); } };
function Tamable() {} function Mob() {} function Player() {} function Melee() {} function Other() {} function Horse() {}
Tamable.prototype = new Mob();
var STRIKES = {}, WANDER = {}, CALLS = [];
var CLASSES = {
  'net.minecraft.world.entity.TamableAnimal': Tamable,
  'net.minecraft.world.entity.Mob': Mob,
  'net.minecraft.world.entity.LivingEntity': Mob,
  'net.minecraft.world.entity.player.Player': Player,
  'net.minecraft.world.entity.ai.goal.MeleeAttackGoal': Melee,
  'net.minecraft.world.entity.animal.horse.AbstractHorse': Horse,
  'net.minecraft.network.chat.Component': { translatable: function (k) { return k; } },
  'java.util.UUID': { fromString: function (s) { return s; } },
  'com.evandev.redomesticate.util.TameableUtils': {
    isTamed: function (t) { return !!t.owner; },
    getOwnerUUIDOf: function (t) { return t.owner; },
    isPetOf: function (p, t) { return t.owner === p.uuid; },
  },
  'com.pipinha.deerfix.PetFollow': {
    isWandering: function (p) { return !!WANDER[p.uuid]; },
    setWandering: function (p, on) { WANDER[p.uuid] = on; },
    call: function (p) { CALLS.push(p.uuid); },
  },
  'com.pipinha.deerfix.PetStrike': {
    start: function (p, v) { STRIKES[p.uuid] = v; },
    stop: function (p) { delete STRIKES[p.uuid]; },
  },
};
var Java = { loadClass: function (n) { return CLASSES[n] || function () {}; } };
var RECEIVE = null, TICKS = [], HURT = null;
var NetworkEvents = { dataReceived: function (c, fn) { RECEIVE = fn; } };
var PlayerEvents = { loggedIn: function () {}, tick: function () {} };
var EntityEvents = { afterHurt: function (fn) { HURT = fn; } };
var ServerEvents = { tick: function (fn) { TICKS.push(fn); } };
var global = {
  timed: function (name, fn) { return fn; },
  runtime: {},
  checkEntityTag: function (t, tag) { return tag === 'redomesticate:command_whitelist' && t.command !== null; },
};
var WORLD = [];
var LEVEL = {
  dimension: 'overworld',
  getEntitiesWithin: function () { return WORLD; },
  getEntity: function (id) { return WORLD.filter(function (m) { return m.id === id; })[0] || null; },
  getServer: function () { return { getPlayerList: function () { return { getPlayer: function () { return ME; } }; } }; },
};
var SENT = {};
var ME = new Player();
ME.uuid = 'p1'; ME.username = 'me'; ME.level = LEVEL; ME.boundingBox = { inflate: function () { return null; } };
ME.isFake = ME.isSpectator = function () { return false; };
var MARKS = {}, MESSAGE = null;
ME.sendData = function (c, d) { SENT[c] = d; if (c === 'society.pet_mark') MARKS[d.id] = d.on; };
ME.displayClientMessage = function (m) { MESSAGE = m; };
// command null: a TamableAnimal that Redomesticate does not command.
function animal(id, name, owner, command, melee, tamable) {
  var m = tamable ? new Tamable() : new Mob(), goals = melee ? [{ getGoal: function () { return new Melee(); } }] : [];
  var selector = { getAvailableGoals: function () { return { iterator: function () { var i = 0; return {
    hasNext: function () { return i < goals.length; }, next: function () { return goals[i++]; } }; } }; } };
  m.id = id; m.uuid = name; m.type = 'test:' + name; m.owner = owner; m.command = command; m.target = null; m.sit = false; m.alive = true; m.level = LEVEL;
  m.isAlive = function () { return m.alive; };
  m.isBaby = m.isPassenger = m.isVehicle = m.isLeashed = function () { return false; };
  m['redomesticate$getCommand'] = function () { return m.command; };
  m['redomesticate$setCommand'] = function (v) { m.command = v; };
  m['redomesticate$isStayingStill'] = function () { return m.command === 1; };
  m['redomesticate$getTargetSelector'] = m['redomesticate$getGoalSelector'] = function () { return selector; };
  m['distanceTo(net.minecraft.world.entity.Entity)'] = function () { return m.away || 8; };
  m.isOrderedToSit = function () { return m.sit; };
  m.setOrderedToSit = function (v) { m.sit = v; };
  m.setInSittingPose = m.setLastHurtByMob = function () {};
  m.getTarget = function () { return m.target; };
  m.setTarget = function (t) { m.target = t; };
  m.getNavigation = function () { return { stop: function () {} }; };
  m.getName = function () { return { getString: function () { return name; } }; };
  m.persistentData = { getInt: function () { return 730; } };
  WORLD.push(m);
  return m;
}
