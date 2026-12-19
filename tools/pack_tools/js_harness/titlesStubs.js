// Minimal KubeJS / Minecraft stubs for professions/titles.js (startup + server).
// Used by HostileToggleHarness.java through run_profession_titles.sh.
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = {
  info: function (m) { OUT.push('     log: ' + m); },
  error: function (m) { OUT.push('     ERR: ' + m); RESULT++; },
};
var global = {};

var Item = { of: function (id) { return { id: id, getHoverName: function () { return 'name:' + id; } }; } };

var Text = {
  translatable: function (key) {
    return { key: key, green: function () { return this; } };
  },
};

var HANDLERS = {};
var PlayerEvents = {
  loggedIn: function (fn) { HANDLERS.loggedIn = fn; },
  loggedOut: function (fn) { HANDLERS.loggedOut = fn; },
  tick: function (fn) { HANDLERS.tick = fn; },
};
var ForgeEvents = { onEvent: function () {} };
var ServerEvents = { loaded: function () {}, tick: function () {} };
var Platform = { isClientEnvironment: function () { return false; } };

function makeStages() {
  var set = {};
  return {
    has: function (k) { return set[k] === true; },
    add: function (k) { set[k] = true; },
    remove: function (k) { delete set[k]; },
  };
}

function makePlayer(name, fake) {
  var data = {};
  var p = {
    uuid: { toString: function () { return name; } },
    stages: makeStages(),
    tickCount: 0,
    gives: [],
    chat: [],
    bar: [],
    commands: [],
    persistentData: {
      get: function (k) { return data[k]; },
      getInt: function (k) { return data[k] || 0; },
      putInt: function (k, v) { data[k] = v; },
    },
    isFake: function () { return fake === true; },
    username: name, x: 0, y: 0, z: 0,
    server: { runCommandSilent: function (c) { p.commands.push(c); } },
    give: function (stack) { p.gives.push(stack.id); },
    tell: function (c) { p.chat.push(c); },
  };
  return p;
}
