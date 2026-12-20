// KubeJS stubs for the scripts that keep data in items (ItemDataHarness.java). Items, NBT tags and
// block entity data are real Java objects; blocks, players and levels are plain objects.
var OUT = [];
var RESULT = 0;
var ERRORS = [];
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
function same(name, got, want) { check(name + ': ' + got + (String(got) === String(want) ? '' : ' (expected ' + want + ')'), String(got) === String(want)); }
var console = { info: function () {}, log: function () {}, warn: function () {}, error: function (m, e) { ERRORS.push(m + ' ' + (e || '')); } };
var nop = function () {};
var global = { runtime: {}, portBeTicks: {}, animalBaseHelpers: { checkAnimal: nop, upgradeAnimal: nop, handleSpecialItem: nop } };
global.getQualityLevel = function (s) { return JavaQuality.get(s); };
global.getEmbersTextAPICommand = nop;
global.susFunctionLogging = false;
global.giveExperience = nop;
global.addItemCooldown = nop;
global.renderUiText = function (p, s, ui) { UI = ui; };
global.existingItems = function (x) { return [].concat(x); };
var UI = null;
var Java = { loadClass: function (n) { return n === 'net.minecraft.network.chat.Component' ? Component : { name: n }; } };
// Random is fixed by each test.
var ROLL = 0.5;
Math.random = function () { return ROLL; };
var rnd = function (min, max) { return min + Math.floor(ROLL * (max - min + 1)); };
var rnd25 = function () { return ROLL < 0.25; };
var rnd50 = function () { return ROLL < 0.5; };
var rnd75 = function () { return ROLL < 0.75; };
var rnd10 = function () { return ROLL < 0.1; };

// Text: toJson is component JSON, String() is a readable form for the checks.
function text(json, str) {
  var t = { json: json, str: str, toJson: function () { return JSON.stringify(json); }, getString: function () { return str; }, toString: function () { return str; } };
  ['bold', 'italic', 'green', 'gold', 'gray', 'red', 'aqua', 'darkAqua', 'darkGray', 'lightPurple', 'yellow', 'darkGreen', 'darkPurple', 'darkRed', 'blue', 'darkBlue', 'white', 'noColor', 'white'].forEach(function (k) {
    t[k] = function (v) { if (k === 'bold') json.bold = true; if (k === 'italic') json.italic = v !== false; return t; };
  });
  t.append = function (x) { return text(json, str + x); };
  return t;
}
var Text = {
  translatable: function (key) {
    var args = Array.prototype.slice.call(arguments, 1);
    var json = { translate: key };
    if (args.length) json['with'] = args.map(function (a) { return a && a.json ? a.json : String(a); });
    return text(json, key + (args.length ? '(' + args.join(', ') + ')' : ''));
  },
  of: function (x) { x = Array.isArray(x) ? x.join('') : String(x); return text({ text: x }, x); },
  empty: function () { return text({ text: '' }, ''); },
};
Text.translate = Text.translatable;
var Component = { 'translatableWithFallback(java.lang.String,java.lang.String)': function (key) { return Text.translatable(key); }, translatable: Text.translatable };
['green', 'gold', 'gray', 'darkAqua', 'white', 'red'].forEach(function (k) { Text[k] = Text.of; });

// Event registration: every handler is kept by event and id.
var H = {};
function on(kind) {
  return function (ids, fn) {
    if (typeof ids === 'function') { fn = ids; ids = '*'; }
    [].concat(ids).forEach(function (id) { (H[kind + ' ' + id] = H[kind + ' ' + id] || []).push(fn); });
  };
}
function fire(kind, id, event) { (H[kind + ' ' + id] || []).forEach(function (fn) { fn(event); }); }
var BlockEvents = { broken: on('broken'), placed: on('placed'), rightClicked: on('rightClicked'), leftClicked: on('leftClicked') };
var ItemEvents = { rightClicked: on('itemRight'), entityInteracted: on('entity'), dynamicTooltips: on('tooltip'), modifyTooltips: nop };
var StartupEvents = { registry: nop };
var ServerEvents = { recipes: nop, modifyRecipeResult: on('recipe') };
var EntityJSEvents = { modifyEntity: nop };
var JadeEvents = { onCommonRegistration: function (fn) { fn({ blockDataProvider: function (id, cls) { return { setCallback: function (cb) { H['jade ' + id] = [cb]; } }; } }); } };
var NativeEvents = { onEvent: function (cls, fn) { H['native ' + cls] = [fn]; } };
var LootJS = { modifiers: nop };
var BlockPos = function (x, y, z) { this.x = x; this.y = y; this.z = z; };
BlockPos.betweenClosed = function () { return []; };
var Ingredient = { of: function (tag) { return { itemIds: tag === '#society:plushies' ? ['perfectplushies:adv_duck_plushie'] : ['minecraft:cod', 'minecraft:salmon', 'minecraft:stick', 'minecraft:stone', 'minecraft:apple', 'minecraft:bread'] }; } };

var SPAWNED = [];
var POPPED = [];
var server = { runCommandSilent: nop, scheduleInTicks: function (t, fn) { fn(); } };
var level = {
  server: server, getServer: function () { return server; }, dimension: 'minecraft:overworld', time: 0, ticks: 40,
  spawnParticles: nop, isLoaded: function () { return true; }, dayTime: function () { return level.ticks; },
  getEntitiesWithin: function () { return { filter: function () { return []; } }; },
  blocks: {}, getBlock: function (pos) { return level.blocks['pond']; }, isRaining: function () { return false; },
  createEntity: function (type) {
    return {
      type: String(type), persistentData: Probe.compound(), nbt: Probe.compound(), setX: nop, setY: nop, setZ: nop, setPosition: nop,
      getNbt: function () { return this.nbt; }, setNbt: function (n) { this.nbt = n; }, mergeNbt: function (n) { this.nbt.merge(n); },
      spawn: function () { SPAWNED.push(this); },
    };
  },
};
function makeBlock(id, props, initial) {
  var be = new BlockEntitySim();
  be.initialData(initial || {});
  var b = {
    id: id, x: 0, y: 64, z: 0, pos: {}, level: level, be: be,
    getX: function () { return 0; }, getY: function () { return 64; }, getZ: function () { return 0; },
    getProperties: function () { return new JavaMap(b.properties); } /* a copy, like the game */,
    set: function (to, p) {
      b.id = String(to);
      for (var k in p || {}) if (p[k] !== undefined && typeof p !== 'function') try { b.properties.put(k, String(p[k])); } catch (e) {}
    },
    getEntityData: function () { return be.getEntityData(); }, setEntityData: function (n) { be.setEntityData(n); }, getEntity: function () { return be; },
    popItem: function (s) { POPPED.push(Item.of(s)); }, popItemFromFace: function (s) { POPPED.push(Item.of(s)); },
    hasTag: function () { return false; },
  };
  b.properties = new JavaMap();
  for (var k in props) b.properties.put(k, String(props[k]));
  return b;
}
function makePlayer(main, off, stages) {
  stages = stages || [];
  var p = {
    username: 'Dono', x: 0, y: 64, z: 0, level: level, given: [], told: [], main: Item.of(main || 'minecraft:air'), off: Item.of(off || 'minecraft:air'),
    stages: { has: function (s) { return stages.indexOf(String(s)) >= 0; } }, crouching: false,
    getHeldItem: function (h) { return String(h).toLowerCase() === 'main_hand' ? p.main : p.off; },
    isCreative: function () { return false; }, isFake: function () { return false; }, isCrouching: function () { return p.crouching; },
    give: function (s) { p.given.push(Item.of(s)); }, tell: function (t) { p.told.push(String(t)); }, swing: nop, damageHeldItem: nop,
    cooldowns: { isOnCooldown: function () { return false; } },
  };
  return p;
}
function click(block, player, hand) { return { block: block, item: player.main, hand: hand || 'MAIN_HAND', player: player, server: server, level: level, cancel: nop }; }
// Breaks the block, then places the dropped item as a new block, like a player does.
function breakBlock(block, player) { POPPED = []; fire('broken', block.id, { block: block, server: server, level: level, player: player || makePlayer() }); return POPPED; }
function tooltip(id, stack) {
  var lines = [];
  fire('tooltip', id, { item: stack, shift: false, lines: { add: function (i, l) { lines.push(String(l)); }, set: nop } });
  return lines.join(' | ');
}
