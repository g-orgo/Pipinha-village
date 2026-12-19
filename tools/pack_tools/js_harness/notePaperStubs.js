// Minimal KubeJS stubs for the scripts that give written note papers (NotePaperHarness.java).
// Item.of follows KubeJS 2101: a string as second argument throws, as in the 2026-12-19 log.
var OUT = [];
var RESULT = 0;
var PAPERS = [];
var LABEL = '';
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = { info: function () {}, log: function () {}, error: function (m) { RESULT++; OUT.push('FAIL err: ' + m); } };
var H = {};
var global = { enableDeathDebt: true, multiplayerSharestones: true, trades: { get: function () {} }, coinMap: [] };
var CommonAddedEvents = { playerRespawn: function (fn) { H.respawn = fn; } };
var PlayerEvents = { loggedIn: function (fn) { if (!H.login) H.login = fn; } };
var BlockEvents = { leftClicked: function () {}, rightClicked: function (id, fn) { H.skull = fn; } };
var Java = { loadClass: function (n) { return { name: n }; } };
function component(json) { return { toJson: function () { return JSON.stringify(json); }, gold: function () { return this; }, green: function () { return this; } }; }
var Text = {
  translatable: function (key) {
    var json = { translate: key };
    var args = Array.prototype.slice.call(arguments, 1);
    if (args.length) json.with = args.map(String);
    return component(json);
  },
  of: function (x) { return component({ text: String(x) }); },
};
var Item = {
  of: function (id, extra) {
    if (extra !== undefined && typeof extra !== 'number') throw 'Cannot convert ' + extra + ' to int';
    return { item: String(id), isEmpty: function () { return false; } };
  },
};
function take(stack) {
  var id = stack && stack.item ? stack.item : String(stack);
  if (id.indexOf('candlelight:note_paper_written') === 0) PAPERS.push({ name: LABEL, item: id });
}
function makePlayer(stages) {
  return {
    username: 'Nome_De_16_Chars', given: [], effects: 0, teleported: false, persistentData: {}, level: {},
    stages: {
      has: function (s) { return stages.indexOf(s) >= 0; },
      add: function (s) { stages.push(s); },
      remove: function (s) { stages.splice(stages.indexOf(s), 1); },
    },
    inventory: { items: [] },
    potionEffects: { add: function () { player.effects++; } },
    getUuid: function () { return 'uuid-1'; },
    tell: function () {},
    give: function (x) {
      if (x === 'waystones:white_sharestone') throw 'Unknown item ' + x;
      take(x);
    },
    teleportTo: function () { player.teleported = true; },
    getLevel: function () { return { dimension: 'minecraft:overworld' }; },
  };
}
var player = null;
