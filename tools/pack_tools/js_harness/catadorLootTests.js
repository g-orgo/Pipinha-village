// Stubs + tests for the loot perks of kubejs/server_scripts/playerEvents/catador.js, run by
// run_catador_loot.sh in the Rhino of the pack.
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = { info: function () {}, error: function (m) { OUT.push('     ERR: ' + m); RESULT++; } };
var TRADES = { 'a:gem': 100, 'a:bread': 5, 'a:sword': 9000 };
var global = { trades: { get: function (id) { return id in TRADES ? { value: TRADES[id] } : null; } } };
global.rollSpecialty = function (p, tree, perk) { return p.stages.has('extra_' + perk); };
global.scavengerLoot = function (p, menu, stacks) { SEEN = stacks.length; };
var SEEN = 0;
var OPENED = null;
var PlayerEvents = { loggedIn: function () {}, tick: function () {}, inventoryOpened: function (fn) { OPENED = fn; } };
var Java = { loadClass: function (name) {
  if (name.indexOf('BuiltInRegistries') >= 0) return { CUSTOM_STAT: { get: function (id) { return id; } } };
  if (name.indexOf('ResourceLocation') >= 0) return { fromNamespaceAndPath: function (a, b) { return a + ':' + b; } };
  return {};
} };
var ROLL = 0;
Math.random = function () { return ROLL; };
function stack(id, count, max) {
  return { id: id, count: count, getCount: function () { return this.count; }, setCount: function (n) { this.count = n; },
    getMaxStackSize: function () { return max; }, copy: function () { return stack(id, this.count, max); } };
}
function slot(item) {
  return { item: item, hasItem: function () { return !!this.item; }, getItem: function () { return this.item; },
    mayPlace: function () { return true; }, set: function (i) { this.item = i; } };
}
function open(stages, items, size, looted) {
  var list = [];
  for (var i = 0; i < size + 36; i++) list.push(slot(i < items.length ? items[i] : null));
  var given = [];
  var menu = { slots: { size: function () { return list.length; }, get: function (i) { return list[i]; } }, broadcastChanges: function () {} };
  OPENED({ inventoryContainer: menu, player: {
    isFake: function () { return false; },
    stages: { has: function (s) { return stages.indexOf(s) >= 0; } },
    stats: { get: function () { return looted; } },
    persistentData: { getInt: function () { return 0; }, putInt: function () {} },
    give: function (i) { given.push(i); },
  } });
  return { slots: list, given: given };
}
function loot() { return [stack('a:bread', 3, 64), stack('a:gem', 2, 64), stack('a:sword', 1, 1), stack('a:relic', 1, 64)]; }
function runTests() {
  ROLL = 0;
  var x = open(['extra_find_extra'], loot(), 9, 1);
  check('specialty adds one portion, scavenger sees it', x.slots[4].item !== null && x.slots[5].item === null && SEEN === 5);
  var r = open(['catador_keen_nose_1'], loot(), 9, 1);
  check('doubles the most valuable stack, not the gear', r.slots[4].item && r.slots[4].item.id === 'a:gem' && r.slots[4].item.count === 2);
  check('only one stack is added', r.slots[5].item === null && r.given.length === 0);
  r = open(['catador_keen_nose_1'], loot(), 4, 1);
  check('full chest: goes to the player', r.given.length === 1 && r.given[0].id === 'a:gem');
  r = open(['catador_keen_nose_1'], loot(), 9, 0);
  check('chest already looted: nothing', r.slots[4].item === null);
  r = open([], loot(), 9, 1);
  check('without the perk: nothing', r.slots[4].item === null);
  ROLL = 0.4;
  r = open(['catador_keen_nose_1'], loot(), 9, 1);
  check('tier I fails a 0.4 roll', r.slots[4].item === null);
  r = open(['catador_keen_nose_1', 'catador_keen_nose_2'], loot(), 9, 1);
  check('tier II passes a 0.4 roll', r.slots[4].item !== null);
  ROLL = 0;
  r = open(['catador_rummage_1'], loot(), 9, 1);
  check('rummage still gives half of a stack', r.slots[4].item && r.slots[4].item.id === 'a:bread' && r.slots[4].item.count === 2);
  r = open(['catador_keen_nose_1'], [stack('a:relic', 1, 64)], 9, 1);
  check('no priced item: nothing, no error', r.slots[1].item === null && RESULT === 0);
}
