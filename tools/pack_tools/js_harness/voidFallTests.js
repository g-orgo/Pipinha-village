(function () {
  var over = makeLevel('minecraft:overworld', -64, 384, 384, false);
  var end = makeLevel('minecraft:the_end', 0, 256, 256, false);
  var p = makePlayer('faller', over, -119);
  var q = null;
  var s = null;
  var s2 = null;
  var i = 0;

  tick([p]); check('overworld y -119: no teleport', p.tps === 0);
  p.y = -121; tick([p]);
  check('overworld y -121: sent to y 320, same column', p.tps === 1 && p.y === 320 && p.x === 10.5 && p.z === -3.5);
  check('slow falling and fall distance reset', p.effects[0] === 'minecraft:slow_falling' && p.reset === 1);
  tick([p], 5); check('no second teleport up there', p.tps === 1 && p.safe());
  check('landing does no damage', !damaged(p, 'fall') && landingMultiplier(p) === 0);
  p.fallDistance = 0; tick([p]); check('no fall distance is counted after a rescue (no parkour XP)', p.fallDistance < -1000);
  check('other damage still works while falling', damaged(p, 'mob') && damaged(p, 'generic_kill'));
  p.y = 80; p.ground = true; tick([p], 4); check('still protected right after landing', p.safe());
  tick([p], 1); check('fall distance back to normal after landing', p.fallDistance === 0); check('protection ends after landing', !p.safe() && damaged(p, 'fall') && landingMultiplier(p) === 1);
  p.ground = false; p.y = -130; tick([p]); check('falls again: sent up again', p.tps === 2 && p.y === 320);

  check('void damage below the world blocked', (p.y = -200, !damaged(p, 'out_of_world')));
  check('void damage type above the bottom kept', (p.y = 60, damaged(p, 'out_of_world')));
  check('/kill in the void works', (p.y = -200, damaged(p, 'generic_kill')));

  q = makePlayer('end ship', end, -57); q.ship = makeShip(0.4); q.ground = true;
  tick([q], 400); check('standing on a held ship in the End: stays', q.tps === 0 && !damaged(q, 'out_of_world') === true);
  q.y = -70; check('End: below damage height on the ship, no damage', !damaged(q, 'out_of_world')); tick([q], 50);
  check('End: still aboard', q.tps === 0);
  q.ground = false; tick([q], 12); check('jump on the deck: stays', q.tps === 0);
  q.ground = true; tick([q]); q.ground = false; tick([q], 21);
  check('walked off the deck (still tracked): sent to y 256', q.tps === 1 && q.y === 256);

  q = makePlayer('seated', end, -60); q.ship = makeShip(0); s = makeMount('create:seat', Ent, end, -60); s.plot = q.ship; ride(q, s);
  tick([q], 100); check('seated on a held ship: stays', q.tps === 0 && q.vehicle === s);
  q.ship = makeShip(-8); tick([q], 39); check('short dive: stays', q.tps === 0);
  q.ship = makeShip(0); tick([q]); q.ship = makeShip(-8); tick([q], 39); check('dive counter restarts', q.tps === 0);
  tick([q]); check('ship sinking for 2 s: player taken out, seat and ship stay', q.tps === 1 && !q.vehicle && q.y === 256 && s.tps === 0);

  q = makePlayer('train', end, -57); q.deck = { speed: 0 }; q.ground = true;
  tick([q], 200); check('standing on a Create contraption: stays', q.tps === 0);
  q.deck = null; q.ground = false; tick([q], 12); check('jump on it: stays', q.tps === 0);
  tick([q], 10); check('off it: sent up', q.tps === 1);
  q = makePlayer('train seat', end, -60); s = makeMount('create:seat', Ent, end, -60); s.deck = { speed: 0 }; ride(q, s);
  tick([q], 100); check('seated on a Create contraption: stays', q.tps === 0 && q.vehicle === s);
  s.deck = { speed: -8 }; tick([q], 39); check('it sinks for less than 2 s: stays', q.tps === 0);
  tick([q]); check('it sinks for 2 s: player taken out', q.tps === 1 && !q.vehicle && s.tps === 0);
  q = makePlayer('cart contraption', end, -60); s = makeMount('minecraft:minecart', Vehicle, end, -60); s.deck = { speed: 0 };
  s2 = new Contraption(); s2.getPassengers = function () { return []; }; s2.isPlayer = function () { return false; }; s2.riders = []; s.riders.push(s2); ride(q, s);
  tick([q], 100); check('minecart that carries a contraption is not a mount', q.tps === 0 && s.tps === 0);

  q = makePlayer('real vector', over, -125); q.ground = true; q.ship = { latestLinearVelocity: REAL_VECTOR };
  tick([q], 39); check('real JOML velocity, 39 ticks', q.tps === 0);
  tick([q]); check('real JOML velocity, 40 ticks', q.tps === 1);

  q = makePlayer('chair', over, -125); s = makeMount('mod:chair', Ent, over, -125); ride(q, s); tick([q]);
  check('on a chair of a mod: taken out alone', q.tps === 1 && !q.vehicle && s.tps === 0);

  q = makePlayer('creative', over, -300); q.ab.flying = true; tick([q], 5); check('creative flying: left alone, no damage', q.tps === 0 && !damaged(q, 'out_of_world'));
  q.ab.flying = false; tick([q]); check('creative falling: sent up', q.tps === 1);
  q = makePlayer('spectator', over, -300); q.spectator = true; tick([q], 5); check('spectator: left alone', q.tps === 0);
  q = makePlayer('dead', over, -300); q.alive = false; tick([q], 5); check('dead: left alone', q.tps === 0);

  p = makePlayer('a', over, -150); q = makePlayer('b', over, 70); tick([p, q]);
  check('multiplayer: only who fell moves', p.tps === 1 && q.tps === 0 && !q.safe());

  // Nether: bedrock roof at 127, solid to 100, air 60-99, lava below 32 except x >= 14.
  q = makePlayer('nether', makeLevel('minecraft:the_nether', 0, 256, 128, true, function (x, y) {
    if (y > 127) return 'air';
    if (y >= 100) return 'rock';
    if (y >= 32) return 'air';
    return x >= 14 ? 'rock' : 'lava';
  }), -60);
  tick([q]); check('Nether: floor under the roof, not the roof, not lava', q.tps === 1 && q.y === 32 && q.x >= 14);
  q = makePlayer('cavern', makeLevel('society:skull_cavern', 0, 512, 512, false, function (x, y) {
    return y > 500 || (y >= 200 && y < 210) ? 'air' : 'rock';
  }), -60);
  tick([q]); check('Skull Cavern: inside, not on top', q.y === 200);
  q = makePlayer('magma', makeLevel('minecraft:the_nether', 0, 256, 128, true, function (x, y) {
    return y >= 60 && y < 100 ? 'air' : y === 59 ? 'magma' : y === 40 || y === 41 ? 'air' : 'rock';
  }), -60);
  tick([q]); check('Nether: magma floor skipped', q.y === 40);
})();

// Mounts, vehicles and tamed animals.
(function () {
  var over = makeLevel('minecraft:overworld', -64, 384, 384, false);
  var end = makeLevel('minecraft:the_end', 0, 256, 256, false);
  // Island with its top at y 70 from x 20 on, void elsewhere.
  var isle = function () {
    return makeLevel('minecraft:overworld', -64, 384, 384, false, function (x, y) { return x >= 20 && y < 70 && y > 40 ? 'rock' : 'air'; });
  };
  var level = null;
  var p = makePlayer('rider', over, -100);
  var q = null;
  var m = makeMount('minecraft:horse', Horse, over, -100, 'rider');
  var n = null;
  var s2 = null;
  var kinds = [['minecraft:boat', Vehicle], ['minecraft:minecart', Vehicle], ['smallships:cog', Vehicle],
    ['automobility:automobile', Ent], ['snowyspirit:sled', Ent], ['farm_and_charm:cart', Ent], ['minecraft:pig', Living]];

  ride(p, m); tick([p]); check('horse y -100: nothing', m.tps === 0 && p.tps === 0);
  m.y = -121; seat(m); tick([p]);
  check('horse y -121: goes to y 320 once, same column', m.tps === 1 && m.y === 320 && m.x === 10.5 && m.z === -3.5);
  check('rider still mounted, not teleported on its own', p.vehicle === m && p.tps === 0 && p.y === 321);
  check('client of the rider told where the mount is', p.packets.length === 1 && p.packets[0].y === 320 && p.packets[0].id === m.uuid);
  check('speed zeroed and sent', m.speed === 0 && m.hurtMarked);
  tick([p], 40); check('slow connection, still at the top: protected', p.safe() && m.fallDistance < -1000);
  m.y = 200; seat(m); tick([p], 20); m.y = 100; seat(m); tick([p]);
  check('falling: mount and rider protected', p.safe() && m.fallDistance < -1000 && !damaged(p, 'fall') && m.tps === 1);
  m.y = 71; m.ground = true; seat(m); tick([p], 4); check('just landed: still protected', p.safe() && m.fallDistance < 0);
  tick([p], 6); check('mount and rider back to normal after landing', !p.safe() && m.fallDistance === 0);
  check('later falls hurt again', (m.fallDistance = 12, tick([p], 5), m.fallDistance === 12) && damaged(p, 'fall'));

  m.ground = false; m.y = -125; seat(m); tick([p]); tick([p], 110);
  check('mount that hovers: protection ends', !p.safe() && m.fallDistance === 0);
  m.y = -125; seat(m); tick([p]); m.y = -127; seat(m); tick([p]);
  check('late client packet pulls it down: sent up again', m.tps === 4 && m.y === 320 && p.packets.length === 4 && p.vehicle === m);

  kinds.forEach(function (kind) {
    var r = makePlayer('on ' + kind[0], over, -125);
    var v = makeMount(kind[0], kind[1], over, -125);
    ride(r, v); tick([r]);
    check(kind[0] + ': comes back with the player', v.tps === 1 && v.y === 320 && r.vehicle === v && r.safe());
  });

  q = makePlayer('fast boat', over, -100); m = makeMount('minecraft:boat', Vehicle, over, -100); ride(q, m); tick([q]);
  m.y = -108; seat(m); tick([q]); check('fast boat y -108: not yet', m.tps === 0);
  m.y = -117; seat(m); tick([q]); check('fast boat y -117: up before the vanilla deletes it at -128', m.tps === 1);
  q = makePlayer('warp', over, 300); m = makeMount('minecraft:horse', Horse, over, 300); ride(q, m); tick([q]);
  m.y = 10; seat(m); tick([q]); m.y = -70; seat(m); tick([q]);
  check('teleported down inside the world or just below it: left alone', m.tps === 0);

  p = makePlayer('driver', over, -125); q = makePlayer('guest', over, -125);
  m = makeMount('minecraft:boat', Vehicle, over, -125); ride(p, m); ride(q, m); tick([p, q]);
  check('two players in a boat: one move, both seated and protected',
    m.tps === 1 && p.vehicle === m && q.vehicle === m && p.safe() && q.safe() && p.packets.length === 1 && q.packets.length === 1);
  q = makePlayer('with cow', over, -125); m = makeMount('minecraft:boat', Vehicle, over, -125);
  n = makeMount('minecraft:cow', Living, over, -125); ride(n, m); ride(q, m); tick([q]);
  check('boat with a wild cow: cow stays seated', m.tps === 1 && n.vehicle === m && n.y === 321 && n.tps === 0);

  q = makePlayer('flag', over, -300); q.ab.flying = true; m = makeMount('minecraft:horse', Horse, over, -300); ride(q, m); tick([q]);
  check('creative flying flag while mounted: comes back too', m.tps === 1);

  // Contraptions: a mount standing on the deck is aboard; falling off it is not.
  q = makePlayer('deck', end, -60); m = makeMount('minecraft:horse', Horse, end, -60); ride(q, m);
  m.ship = makeShip(0); m.ground = true; tick([q], 60); check('horse on the deck of a held ship: stays', m.tps === 0);
  m.ground = false; tick([q], 21); check('horse off the deck (still tracked): comes back', m.tps === 1 && q.vehicle === m);
  q = makePlayer('cart seat', end, -60); m = makeMount('minecraft:minecart', Vehicle, end, -60); m.plot = makeShip(0); q.ship = m.plot;
  ride(q, m); tick([q], 60); check('minecart inside the contraption: not moved, player stays', m.tps === 0 && q.tps === 0);

  // Dismount in the air.
  level = isle(); q = makePlayer('jumper', level, -100); m = makeMount('minecraft:boat', Vehicle, level, -100); ride(q, m); tick([q]);
  leave(q); q.y = 50; q.ground = true; m.y = -121; tick([q]);
  check('boat left in the air: goes to the nearest ground', m.tps === 1 && m.x >= 20 && m.x < 24 && m.y === 70 && q.tps === 0);
  m.ground = true; tick([q], 2); m.ground = false; m.y = -121; tick([q]);
  check('once landed the empty boat is a normal boat', m.tps === 1);
  level = makeLevel('minecraft:overworld', -64, 384, 384, false); q = makePlayer('jumper 2', level, -100);
  m = makeMount('minecraft:horse', Horse, level, -100); ride(q, m); tick([q]); leave(q); q.x = 400; q.y = 90; q.ground = true; m.y = -121; tick([q]);
  check('no ground around: goes to the last rider', m.tps === 1 && m.x === 400 && m.y === 90);

  // Tamed animals alone: reported by the guard, no search per tick.
  level = isle(); q = makePlayer('owner', level, 70); q.ground = true;
  m = makeMount('minecraft:wolf', Living, level, -129, 'owner'); level.searches = 0;
  tick([q], 20); check('nobody in the void: no entity search', level.searches === 0 && m.tps === 0);
  check('tamed animal: void damage blocked', !damaged(m, 'out_of_world') && m.tps === 0);
  tick([q]); check('tamed animal: on the ground next tick, protected', m.tps === 1 && m.y === 70 && m.x >= 20 && m.fallDistance < 0);
  n = makeMount('minecraft:cow', Living, level, -129);
  check('wild animal: void damage kept', damaged(n, 'out_of_world')); tick([q]); check('wild animal: not moved', n.tps === 0);
  n = makeMount('minecraft:donkey', Horse, level, -129); n.isTamed = function () { return true; };
  check('tamed donkey with no owner id: saved', !damaged(n, 'out_of_world')); tick([q]); check('donkey on the ground', n.y === 70);
  m.y = 60; check('tamed animal: void damage type above the bottom kept', damaged(m, 'out_of_world'));
  check('tamed animal: other damage kept', (m.y = -129, damaged(m, 'generic_kill') && damaged(m, 'fall')));
  n = makeMount('minecraft:cat', Living, level, -129, 'owner'); n.ship = makeShip(0); n.ground = true;
  check('tamed animal on a deck below the world: no damage', !damaged(n, 'out_of_world')); tick([q]); check('and it stays there', n.tps === 0);
  level = makeLevel('minecraft:overworld', -64, 384, 384, false); n = makeMount('minecraft:cat', Living, level, -129, 'nobody');
  damaged(n, 'out_of_world'); tick([q]); check('no ground and owner away: top of the column', n.y === 320 && n.x === 10.5);

  // Villagers (Easy NPC humanoids) go back to their villager home.
  level = isle(); q = makePlayer('neighbour', level, 70); q.ground = true;
  function villager(type) {
    var v = makeMount(type, Living, level, -129);
    v.halts = 0; v.getNavigation = function () { return { stop: function () { v.halts++; } }; };
    v.stopRiding = function () { leave(v); };
    return v;
  }
  global.runtime.villagerHomeSpot = function (v) { return v.homeless ? null : [40.5, 75.25, 8.5]; };
  m = villager('easy_npc:humanoid'); n = villager('easy_npc:humanoid_slim');
  check('villagers: void damage blocked', !damaged(m, 'out_of_world') && !damaged(n, 'out_of_world') && m.tps === 0);
  tick([q]); check('villagers: at the home next tick', m.tps === 1 && m.x === 40.5 && m.y === 75.25 && m.z === 8.5 && n.y === 75.25 && m.halts === 1 && m.speed === 0);
  tick([q], 5); check('villager: one trip only', m.tps === 1);
  check('villager: /kill kept', (m.y = -129, damaged(m, 'generic_kill')));
  m = villager('easy_npc:humanoid'); m.homeless = true; damaged(m, 'out_of_world'); tick([q]);
  check('villager with no home found: nearest ground', m.tps === 1 && m.y === 70);
  m = villager('easy_npc:humanoid'); s2 = makeMount('minecraft:boat', Vehicle, level, -129); ride(m, s2); damaged(m, 'out_of_world'); tick([q]);
  check('villager in an empty boat: goes home without it', m.y === 75.25 && !m.vehicle && s2.tps === 0);
  m = villager('easy_npc:humanoid'); m.ship = makeShip(0); m.ground = true; damaged(m, 'out_of_world'); tick([q]);
  check('villager on a deck below the world: stays', m.tps === 0);

  level = isle(); q = makePlayer('faller', level, -121); m = makeMount('minecraft:wolf', Living, level, -110, 'faller');
  n = makeMount('minecraft:cow', Living, level, -110); s2 = makeMount('minecraft:wolf', Living, level, 70, 'faller'); tick([q]);
  check('tamed animal falling with the player goes to the ground too', q.y === 320 && m.y === 70 && m.tps === 1);
  check('wild one and the pet on the island are left alone', n.tps === 0 && s2.tps === 0);

  // Farm & Charm cart pulled by the ridden horse.
  level = makeLevel('minecraft:overworld', -64, 384, 384, false); q = makePlayer('farmer', level, -121);
  m = makeMount('minecraft:horse', Horse, level, -121); n = makeMount('farm_and_charm:cart', Ent, level, -122); n.x = 13.5;
  n.getPulling = function () { return m; }; ride(q, m); tick([q]);
  check('pulled cart comes along, same distance', n.tps === 1 && n.x === 13.5 && n.y === 319 && m.y === 320);
  q = makePlayer('puller', level, -121); level.entities = [n]; n.y = -122; n.getPulling = function () { return q; }; tick([q]);
  check('cart pulled on foot comes along', n.tps === 2 && n.y === 319 && q.tps === 1);

  // Roofed dimension: room for the mount and the rider, and not inside a wall.
  level = makeLevel('minecraft:the_nether', 0, 256, 128, true, function (x, y) {
    return y >= 80 && y < 83 || y >= 30 && y < 60 ? 'air' : 'rock';
  });
  q = makePlayer('nether rider', level, -60); m = makeMount('minecraft:strider', Living, level, -60); ride(q, m);
  level.blocked = function (box) { return box.x < 14; }; tick([q]);
  check('Nether: skips the low cave and the wall', m.y === 30 && m.x >= 14 && q.vehicle === m);

  p = makePlayer('broken', over, -121); n = makeMount('mod:broken', Living, over, -121); ride(p, n);
  n['teleportTo(double,double,double)'] = function () { throw 'mod error'; };
  s2 = console.error; console.error = function () {}; tick([p], 2); console.error = s2;
  check('mount that cannot be moved: the player goes up alone', p.y === 320 && !p.vehicle && p.safe());
  m.removed = true; tick([q], 2); check('mount removed while protected: no error', true);
})();
