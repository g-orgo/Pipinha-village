// Small fake world for the profession scripts (run_profession_talents.sh). Real files, real Rhino.
var OUT = [], RESULT = 0, LOGS = [], HANDLERS = {}, TASKS = [], ROLLS = [];
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? "OK   " : "FAIL ") + name); }
var console = {
  info: function (m) { LOGS.push(String(m)); }, warn: function (m) { LOGS.push(String(m)); },
  log: function () {}, error: function (m) { LOGS.push("ERR " + m); OUT.push("     ERR " + m); },
};
Math.random = function () { return ROLLS.length ? ROLLS.shift() : 0.99; };
function on(name) { return function (a, b) { var fn = b || a; (HANDLERS[name] = HANDLERS[name] || []).push({ f: b ? a : null, fn: fn }); }; }
function fire(name, e, id) { (HANDLERS[name] || []).forEach(function (h) { if (!h.f || String(h.f) === id) h.fn(e); }); }
function runTasks() { var n = 0; while (TASKS.length && n++ < 50) TASKS.shift()(); }
var BlockEvents = { rightClicked: on("block") }, ItemEvents = { entityInteracted: on("entity"), rightClicked: on("item") };
var PlayerEvents = { tick: on("tick"), loggedIn: on("login"), respawned: on("respawn"), loggedOut: on("logout") }, LootJS = { modifiers: on("loot") };
var NativeEvents = { onEvent: function (cls, fn) { HANDLERS[cls.split("$").pop()] = [{ f: null, fn: fn }]; } };

function Tag(v) { this.v = v || {}; }
Tag.prototype = {
  contains: function (k) { return this.v[k] !== undefined; }, remove: function (k) { delete this.v[k]; },
  getInt: function (k) { return Math.floor(Number(this.v[k] || 0)); }, putInt: function (k, x) { this.v[k] = x; },
  getDouble: function (k) { return Number(this.v[k] || 0); }, getByte: function (k) { return Number(this.v[k] || 0); },
  getString: function (k) { return String(this.v[k] === undefined ? "" : this.v[k]); }, putString: function (k, x) { this.v[k] = x; },
  getBoolean: function (k) { return !!this.v[k]; }, putBoolean: function (k, x) { this.v[k] = x; }, putLong: function (k, x) { this.v[k] = x; },
  getCompound: function (k) { var c = this.v[k]; return c instanceof Tag ? c : new Tag(c); }, put: function (k, x) { this.v[k] = x; },
  getList: function (k) { return this.v[k] || new ListT([]); }, isEmpty: function () { return Object.keys(this.v).length === 0; },
  merge: function (o) { for (var k in o) this.v[k] = typeof o[k] === "object" ? new Tag(o[k]) : o[k]; },
  copy: function () { var o = {}; for (var k in this.v) o[k] = this.v[k] instanceof Tag ? this.v[k].copy() : this.v[k]; return new Tag(o); },
};
function ListT(a) { this.a = a || []; }
ListT.prototype = { size: function () { return this.a.length; }, getString: function (i) { return this.a[i]; }, getCompound: function (i) { return this.a[i]; },
  add: function (i, x) { this.a.splice(i, 0, x); }, setTag: function (i, x) { this.a[i] = x; } };

function Block(id) { this.id = id; }
function Crop(id) { this.id = id; }
Crop.prototype.isMaxAge = function (s) { return s.age >= 7; }; Crop.prototype.getMaxAge = function () { return 7; };
function BlockItem(id, b) { this.b = b; this.id = id; }
BlockItem.prototype.getBlock = function () { return this.b; };
var WHEAT = new Crop("minecraft:wheat");
var TAGS = { "minecraft:iron_hoe": ["minecraft:hoes"], "minecraft:cod": ["minecraft:fishes"], "aquaculture:iron_fishing_rod": ["c:tools/fishing_rod"], "minecraft:bread": ["society:villager_gift"] };
var MAXSTACK = 64;
function Stack(id, n, data, q) { this.id = id; this.count = n === undefined ? 1 : n; this.data = data || new Tag(); this.q = q || 0; this.maxStackSize = MAXSTACK; this.multiplier = "x"; }
Stack.prototype = {
  isEmpty: function () { return this.count <= 0 || this.id === "minecraft:air"; }, getId: function () { return this.id; }, getItem: function () { return this.id; },
  hasTag: function (t) { return (TAGS[this.id] || []).indexOf(t) >= 0; }, copy: function () { return new Stack(this.id, this.count, this.data.copy(), this.q); },
  getHoverName: function () { return "name:" + this.id; }, setCustomData: function (t) { this.data = t.copy(); }, shrink: function (n) { this.count -= n; }, get: function () { return null; },
};
Object.defineProperty(Stack.prototype, "customData", { get: function () { return this.data.copy(); } });
Object.defineProperty(Stack.prototype, "item", { get: function () { return this.id === "minecraft:wheat_seeds" ? new BlockItem(this.id, WHEAT) : this; } });
var Item = { of: function (id, n) { return id instanceof Stack ? id : new Stack(String(id), n); }, exists: function () { return true; } };
function same(a, b) { return a.id === b.id && a.q === b.q && JSON.stringify(a.data) === JSON.stringify(b.data); }
function T(k, args) { this.key = k; this.args = args; }
["gold", "gray", "green", "yellow", "aqua", "append"].forEach(function (c) { T.prototype[c] = function () { return this; }; });
var Text = { translatable: function (k) { return new T(String(k), [].slice.call(arguments, 1)); }, empty: function () { return new T("", []); }, of: function (x) { return x; } };
function rnd(a, b) { return a; }
var Component = { translatable: Text.translatable };

function Pos(x, y, z) { this.x = x; this.y = y; this.z = z; }
Pos.prototype = { offset: function (a, b, c) { return new Pos(this.x + a, this.y + b, this.z + c); }, above: function () { return this.offset(0, 1, 0); }, immutable: function () { return this; } };
function World() {
  var w = this; this.blocks = {}; this.day = 8; this.dimension = "minecraft:overworld"; this.animals = []; this.rain = false; this.time = 1000; this.biome = "";
  this.key = function (p) { return p.x + "," + p.y + "," + p.z; };
  this.raw = function (p) { return w.blocks[w.key(p)] || { id: "minecraft:air" }; };
  this.getBlock = function (p) {
    var b = w.raw(p);
    return { id: b.id, pos: p, x: p.x, y: p.y, z: p.z, hasTag: function (t) { return t === "dewdrop:waterable" ? b.id === "minecraft:farmland" : t === "minecraft:dirt" && b.id === "minecraft:dirt"; },
      getProperties: function () { return { age: String(b.age), get: function (k) { return String(b[k]); } }; }, set: function (id, props) { b.id = id; b.age = Number(props.age); },
      popItemFromFace: function (s) { DROPS.push(s.id); }, getEntityData: function () { return b.nbt; } };
  };
  this.getBlockState = function (p) { var b = w.raw(p); return { age: b.age, block: b.id === "minecraft:wheat" ? WHEAT : new Block(b.id), isAir: function () { return b.id === "minecraft:air"; } }; };
  this.getEntitiesWithin = function (box) { return w.animals.filter(function (a) { return Math.abs(a.x - box.x) <= box.r; }); };
  this.isRaining = function () { return w.rain; }; this.getDayTime = function () { return w.time; }; this.isClientSide = function () { return false; };
  this.getBiome = function () { return { isTag: function (t) { return t === w.biome; } }; };
  this.getLevelData = function () { return { getGameTime: function () { return 0; } }; }; this.spawnParticles = function () {};
}
var DROPS = [], KEY = false, MOIST = {};
var server = { scheduleInTicks: function (n, fn) { TASKS.push(fn); }, runCommandSilent: function (c) { COMMANDS.push(c); return 1; }, persistentData: new Tag() }, COMMANDS = [];
var playerCount = 0;
function Player(level, stages, fake) {
  var p = this, set = {}; stages.forEach(function (s) { set[s] = true; });
  this.level = level; this.username = "P" + (++playerCount); this.uuid = this.username; this.x = this.y = this.z = 0; this.server = server; this.ticks = 0; this.crouch = false;
  this.persistentData = new Tag(); this.inv = []; this.cursor = new Stack("minecraft:air", 0); this.told = []; this.bar = []; this.effects = [];
  this.stages = { has: function (s) { return set[s] === true; }, add: function (s) { set[s] = true; }, toString: function () { return Object.keys(set).filter(function (k) { return set[k]; }).join(","); } };
  this.isFake = function () { return fake === true; }; this.isPlayer = function () { return true; }; this.isCrouching = function () { return p.crouch; }; this.isCreative = function () { return false; };
  this.getMainHandItem = function () { return p.inv[0] || p.cursor; }; this.getItemInHand = this.getMainHandItem;
  this.getInventory = function () { return { getContainerSize: function () { return p.inv.length; }, getItem: function (i) { return p.inv[i]; } }; };
  this.containerMenu = { getCarried: function () { return p.cursor; } }; this.tell = function (t) { p.told.push(t.key || t); }; this.setStatusMessage = function (t) { p.bar.push(t); };
  this.give = function (s) { s = Item.of(s); var i; for (i = 0; i < p.inv.length; i++) if (!p.inv[i].isEmpty() && same(p.inv[i], s)) { p.inv[i].count += s.count; return; } p.inv.push(s); };
  this.getActiveEffects = function () { return p.effects; };
  this["addEffect(net.minecraft.world.effect.MobEffectInstance)"] = function (f) { p.effects = p.effects.filter(function (o) { return o.id !== f.id; }); p.effects.push(f); };
  this.gameMode = { useItemOn: function (pl, lv, stack, hand, hit) {
    var b = lv.raw(hit.pos); fire("block", click(pl, hit.pos, stack));
    if (b.id === "minecraft:farmland" && stack.id === "minecraft:wheat_seeds" && !stack.isEmpty()) { lv.blocks[lv.key(hit.pos.above())] = { id: "minecraft:wheat", age: 0 }; stack.count--; }
    if (/grape_bush/.test(b.id)) { b.age = 1; DROPS.push("grape"); }
  } };
}
function click(p, pos, stack) { return { player: p, level: p.level, server: server, block: p.level.getBlock(pos), item: stack || new Stack("minecraft:air", 0), hand: "MAIN_HAND", cancel: function () { this.canceled = true; } }; }
function Effect(id, good, dur, amp, inf) {
  var holder = { id: id, good: good, value: function () { return { isBeneficial: function () { return good; } }; } }; return new EffectI(holder, dur, amp || 0, false, true, true, inf); }
function EffectI(h, d, a, x, y, z, inf) { this.h = h; this.id = h.id; this.d = d; this.a = a; this.inf = inf; }
EffectI.prototype = { getDescriptionId: function () { return this.id; }, getDuration: function () { return this.d; }, getAmplifier: function () { return this.a; }, getEffect: function () { return this.h; },
  isInfiniteDuration: function () { return !!this.inf; }, isAmbient: function () { return false; }, isVisible: function () { return true; }, showIcon: function () { return true; } };
var CLASSES = { BlockItem: BlockItem, CropBlock: Crop, BlockHitResult: function (v, d, pos) { this.pos = pos; }, Vec3: function () {}, Direction: { UP: "up" }, InteractionHand: { MAIN_HAND: "MAIN_HAND" },
  Util: { isDryWaterable: function (l, p) { return !MOIST[l.key(p)]; }, setMoist: function (l, p) { MOIST[l.key(p)] = true; } },
  FTBUltimine: { getInstance: function () { return { getOrCreatePlayerData: function () { return { isPressed: function () { return KEY; } }; } }; } },
  LootContextParams: { THIS_ENTITY: "who", BLOCK_STATE: "state" }, MobEffectInstance: EffectI, ListTag: ListT, StringTag: { valueOf: function (s) { return s; } },
  TagKey: { create: function (r, l) { return l; } }, Registries: { BIOME: "b" }, ResourceLocation: { parse: function (s) { return s; } }, DataComponents: { FOOD: "food" } };
function Chest(x, y, z, opened) { this.at = new Pos(x, y, z); this.opened = opened; }
CLASSES.ILootrBlockEntity = Chest;
Chest.prototype = { getBlockPos: function () { return this.at; }, hasServerOpened: function () { return this.opened; } };
var Java = { loadClass: function (c) { return CLASSES[c.split(".").pop()] || {}; }, from: function (a) { return a; } };

var global = { cropList: ["minecraft:wheat"], runtime: {}, trades: new Map(), coinMap: [{ coin: "numismatics:cog", value: 64 }, { coin: "numismatics:spur", value: 1 }], plushies: [] };
global.playerTicks = function (p) { return p.ticks; }; global.getDay = function (l) { return l.day; }; global.getSeasonFromLevel = function () { return "spring"; };
global.nbtNum = function (t) { return t === undefined || t === null ? NaN : Number(t); }; global.nbtStr = String; global.nbtBool = function (t) { return !!t; };
global.getQualityLevel = function (s) { return s.q; }; global.setQualityLevel = function (s, n) { s.q = n; }; global.formatPrice = String;
global.compareDay = function (d, last, n) { return d - last >= n; }; global.getVillagerGiftResult = function () { return GIFT; }; var GIFT = "liked";
global.rememberVillager = function () {}; global.bountyObjectives = function () { return []; }; global.bountyClosedGifts = function () { return []; }; global.bountyMade = function () { return true; }; global.showDialog = function (s, p, id) { DIALOGS.push(id); return 1; }; var DIALOGS = [];
global.setBlockEntityData = function (block, nbt) {}; global.applyAffectionPerks = null; global.checkEntityTag = function (t) { return t.farm; };
global.handleExtraFishing = function () {}; global.isLateSeason = function () { return false; };
