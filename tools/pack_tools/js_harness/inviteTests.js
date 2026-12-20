// Every villager invitation turns into its home, and the home moves the villager in. See run_invite.sh.
function attempt(name, fn) {
  ERRORS = [];
  try { fn(); } catch (e) { check(name + ' threw: ' + e, false); }
  if (ERRORS.length) check(name + ' logged: ' + ERRORS[0], false);
}
var COMMANDS = [];
Java.loadClass = function (n) { return n === 'net.minecraft.core.component.DataComponents' ? DataComponents : { name: n }; };
var NPC_UUID = '00000000-0000-0000-0000-0000000000aa';
server.runCommandSilent = function (c) { COMMANDS.push(String(c)); };
global.getDay = function () { return 5; };
global.addItemCooldown = nop;
var AABB = { ofBlock: function () { return { inflate: function () { return {}; } }; } };
INVITES.forEach(function (full) {
  var type = full.split(':')[1];
  attempt(type, function () {
    var b, placed, p, stages = [], npcs = [];
    COMMANDS = [];
    level.getEntitiesWithin = function () {
      var hit = COMMANDS.some(function (c) { return c.indexOf('import_new') > 0; });
      npcs = hit ? [{ type: 'easy_npc:humanoid', x: 0, y: 64, z: 0, getUuid: function () { return NPC_UUID; } }] : [];
      return npcs;
    };
    p = makePlayer('society:invitation[minecraft:custom_data={type:"' + full + '"}]');
    p.stages = { has: function (s) { return stages.indexOf(String(s)) >= 0; }, add: function (s) { stages.push(String(s)); } };
    p.persistentData = Probe.compound();
    p.getUuid = function () { return 'player-uuid'; };
    p.inventoryMenu = { broadcastFullState: nop };
    fire('itemRight', 'society:invitation', { server: server, player: p, item: p.main, cancel: nop });
    same(type + ': homes given', p.given.length, 1);
    same(type + ': invitation used', p.main.count, 0);
    same(type + ': stage', stages.join(), 'invited_' + type);
    p.main = p.given[0];
    b = makeBlock('society:villager_home', {}, { placer: '-1', type: '', spawned: false });
    placed = true;
    fire('placed', 'society:villager_home', { player: p, block: b, level: level, server: server, cancel: function () { placed = false; } });
    check(type + ': home placed', placed);
    check(type + ': preset file exists', COMMANDS.some(function (c) { return PRESETS.some(function (f) { return c.indexOf('easy_npc:preset/' + f + ' ') > 0 && f.indexOf('/' + type + '.') > 0; }); }));
    b.be.reload();
    same(type + ': home data', b.be.getData().getString('type') + ' ' + b.be.getData().getString('boundNpc'), type + ' ' + NPC_UUID);
  });
});
