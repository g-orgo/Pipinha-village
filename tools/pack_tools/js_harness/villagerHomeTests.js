// Tests villagerHomeMechanics.js (taking a home down while its villager is unloaded) in the Rhino of the pack.
var OUT = []; var RESULT = 0; var handlers = {}; var logs = [];
var console = { info: function (m) { logs.push(String(m)); }, warn: function (m) { logs.push("WARN " + m); } };
var BlockEvents = { placed: function (id, f) { handlers.placed = f; }, broken: function (id, f) { handlers.broken = f; } };
var EntityEvents = { spawned: function (id, f) { handlers["spawn_" + id] = f; } };
function mkTag() { var m = {}; return { getCompound: function (k) { return m[k] || mkTag(); }, put: function (k, v) { m[k] = v; },
  putBoolean: function (k, v) { m[k] = v; }, contains: function (k) { return m[k] !== undefined; }, remove: function (k) { delete m[k]; } }; }
var Text = { translatable: function () { var t = { gold: function () { return t; }, red: function () { return t; } }; return t; } };
var Item = { of: function (s) { return s; } };
var AABB = { of: function () { return {}; }, ofBlock: function () { return { inflate: function () { return {}; } }; } };
function rnd() { return 1; }
var sableContains = false;
var Java = { loadClass: function (n) {
  if (n.indexOf("Sable") >= 0) return { HELPER: {
    "getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)": function () { return sableContains ? {} : null; },
    "projectOutOfSubLevel(net.minecraft.world.level.Level,net.minecraft.core.Position)": function () { return { x: function () { return 10.5; }, y: function () { return 70; }, z: function () { return -3.5; } }; } } };
  if (n.indexOf("Vec3") >= 0) return { atBottomCenterOf: function (p) { return p; } };
  return {}; } };
var global = { nbtStr: function (t) { return t; } };
var serverTag = mkTag(); var popped = []; var discarded = 0; var cmds = [];
var server = { persistentData: serverTag, runCommandSilent: function (c) { cmds.push(c); }, getEntities: function () { return []; },
  scheduleInTicks: function (n, f) { f(); } };
var level = { getLevel: function () { return { getServer: function () { return server; } }; }, spawnParticles: function () {} };
function check(c, msg) { if (!c) RESULT++; OUT.push((c ? "OK   " : "FAIL ") + msg); }
function runTests() {
  var player = { getUuid: function () { return "P1"; }, isCreative: function () { return false; }, username: "Tester", tell: function () {},
    x: 0, y: 0, z: 0, persistentData: { npcData: { carpenter: { dayLastPlaced: 5 } } } };
  var cancelled = false;
  var block = { id: "society:villager_home", x: 1, y: 2, z: 3, pos: {}, popItem: function (i) { popped.push(i); },
    getEntityData: function () { return { data: { type: "carpenter", placer: "P1", boundNpc: "NPC-1" } }; } };
  handlers.broken({ block: block, player: player, level: level, server: server, cancel: function () { cancelled = true; } });
  check(!cancelled, "break not cancelled when npc is unloaded");
  check(popped.length == 1 && popped[0].indexOf('type:"carpenter"') > 0, "home item returned");
  check(serverTag.getCompound("pipinhaEvictedHomeNpcs").contains("NPC-1"), "npc marked evicted");
  check(player.persistentData.npcData.carpenter.dayLastPlaced == -10, "cooldown reset");
  var ent = { getUuid: function () { return "NPC-1"; }, discard: function () { discarded++; } };
  handlers["spawn_easy_npc:humanoid"]({ entity: ent, level: { server: server } });
  check(discarded == 1, "evicted npc discarded on load");
  check(!serverTag.getCompound("pipinhaEvictedHomeNpcs").contains("NPC-1"), "eviction entry cleared");
  handlers["spawn_easy_npc:humanoid_slim"]({ entity: { getUuid: function () { return "OTHER"; }, discard: function () { discarded++; } }, level: { server: server } });
  check(discarded == 1, "other npc untouched");
  var other = { getUuid: function () { return "P2"; }, isCreative: function () { return false; }, tell: function () {} };
  cancelled = false;
  handlers.broken({ block: block, player: other, level: level, server: server, cancel: function () { cancelled = true; } });
  check(cancelled, "other player still cannot take the home down");
  sableContains = true;
  OUT.push("logs: " + logs.join(" | "));
}
