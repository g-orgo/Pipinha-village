// Stubs for kubejs/startup_scripts/forgeEvents/toolRepairMaterial.js, run by run_tool_repair.sh.
var OUT = [];
var RESULT = 0;
var EVENTS = [];
var global = {};
var console = {
  info: function (m) { OUT.push("     " + m); },
  warn: function (m) { OUT.push("     WARN " + m); RESULT++; },
  error: function (m) { OUT.push("     ERR " + m); RESULT++; },
};
var Java = { loadClass: function (n) { return n.indexOf("net.neoforged") === 0 ? n : Tools.load(n); } };
var NativeEvents = { onEvent: function (type, fn) { EVENTS.push(fn); } };
