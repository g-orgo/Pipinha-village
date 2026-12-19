(function () {
  var over = makeLevel('minecraft:overworld', -64, 384, 384, false);
  var end = makeLevel('minecraft:the_end', 0, 256, 256, false);
  var p = makePlayer('faller', over, -119);
  var q = null;
  var i = 0;

  tick([p]); check('overworld y -119: no teleport', p.tps === 0);
  p.y = -121; tick([p]);
  check('overworld y -121: sent to y 320, same column', p.tps === 1 && p.y === 320 && p.x === 10.5 && p.z === -3.5);
  check('slow falling and fall distance reset', p.effects[0] === 'minecraft:slow_falling' && p.reset === 1);
  tick([p], 5); check('no second teleport up there', p.tps === 1 && p.safe());
  check('landing does no damage', !damaged(p, 'fall') && landingMultiplier(p) === 0);
  check('other damage still works while falling', damaged(p, 'mob') && damaged(p, 'generic_kill'));
  p.y = 80; p.ground = true; tick([p], 4); check('still protected right after landing', p.safe());
  tick([p], 1); check('protection ends after landing', !p.safe() && damaged(p, 'fall') && landingMultiplier(p) === 1);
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

  q = makePlayer('seated', end, -60); q.ship = makeShip(0); q.riding = true;
  tick([q], 100); check('seated on a held ship: stays', q.tps === 0 && q.riding);
  q.ship = makeShip(-8); tick([q], 39); check('short dive: stays', q.tps === 0);
  q.ship = makeShip(0); tick([q]); q.ship = makeShip(-8); tick([q], 39); check('dive counter restarts', q.tps === 0);
  tick([q]); check('ship sinking for 2 s: player taken out', q.tps === 1 && !q.riding && q.y === 256);

  q = makePlayer('real vector', over, -125); q.ground = true; q.ship = { latestLinearVelocity: REAL_VECTOR };
  tick([q], 39); check('real JOML velocity, 39 ticks', q.tps === 0);
  tick([q]); check('real JOML velocity, 40 ticks', q.tps === 1);

  q = makePlayer('minecart', over, -125); q.riding = true; tick([q]);
  check('riding something that is not a contraption: taken out', q.tps === 1 && !q.riding);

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
