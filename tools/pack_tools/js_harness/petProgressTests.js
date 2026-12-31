function perks(type, affection) { var a = pet(type, affection); global.applyAffectionPerks(a, ME, SERVER); return a; }
var a = perks('wildernature:lion', 400);
check('lion: nothing below 5 hearts', perk(a, 'attack_damage') === 0);
check('lion: 1/6 at 5 hearts', perk(perks('wildernature:lion', 500), 'attack_damage') === 0.833);
a = perks('wildernature:lioness', 1000);
check('lioness: full at 10 hearts', perk(a, 'attack_damage') === 5 && perk(a, 'armor') === 6);
check('cat: the group that lost its types works again', perk(perks('minecraft:cat', 1000), 'movement_speed') === 0.2);
check('toretoise armor', perk(perks('quark:toretoise', 1000), 'armor') === 10);
check('strider speed', perk(perks('minecraft:strider', 1000), 'movement_speed') === 0.25);
check('an animal of no group does not throw', perk(perks('minecraft:cow', 1000), 'armor') === 0);
a = perks('minecraft:wolf', 1000);
a.persistentData.putInt('affection', 0);
global.applyAffectionPerks(a, ME, SERVER);
check('lost affection takes the bonus back', perk(a, 'armor') === 0);

function auras(list) { WORLD = list; EFFECTS = []; TICKS[0]({ server: { tickCount: 100, players: [ME] } }); return EFFECTS.join(','); }
check('aura: none below 5 hearts', auras([pet('quark:crab', 499, 1)]) === '');
check('aura: 8 blocks at 5 hearts', auras([pet('quark:crab', 500, 8)]) === 'quark:resilience:0' && auras([pet('quark:crab', 500, 9)]) === '');
check('aura: 18 blocks and level I at 10 hearts', auras([pet('quark:crab', 1000, 18)]) === 'quark:resilience:0');
check('aura: leveled effect, the best of two', auras([pet('minecraft:parrot', 1000, 1), pet('faunaandorchestra:red_panda', 500, 1)]) === 'minecraft:speed:1');
check('aura: only for the owner', auras([pet('minecraft:parrot', 1000, 1, 'p2'), pet('minecraft:parrot', 1000, 1, null)]) === '');

function daily(animal, day, lastFed) {
  HARVEST = [];
  animal.persistentData.putInt('ageLastFed', lastFed === undefined ? day : lastFed);
  global.petTraits.dailyFinds({ target: animal, player: ME, server: SERVER, level: LEVEL }, day, function (d, dy, chance, hungry, hearts, count, item) { HARVEST.push(hearts + ':' + count + ':' + item); });
  return HARVEST.join(',');
}
var crow = pet('hearthandharvest:crow', 1000);
check('finds: every tier is offered', daily(crow, 5) === '2:3:minecraft:gold_nugget,8:6:minecraft:gold_nugget,10:1:minecraft:emerald');
check('finds: once a day', daily(crow, 5) === '' && daily(crow, 6) !== '');
check('finds: a hungry one gives nothing', daily(crow, 9, 7) === '');
check('finds: once fed, it gives on the same day', daily(crow, 9, 9) !== '');
check('finds: fed yesterday still gives', daily(crow, 10, 9) !== '');
check('finds: a wild one gives nothing', daily(pet('hearthandharvest:crow', 1000, 0, null), 5) === '');
check('finds: item of a pool', /^2:2:minecraft:(brown|red)_mushroom$/.test(daily(pet('wildernature:hedgehog', 500), 5)));

var tor = pet('quark:toretoise', 500);
daily(tor, 5);
check('toretoise: the petting regrows the ore', /^data merge entity u-quark:toretoise \{oreType:[1-5]\}$/.test(COMMANDS.join()));
COMMANDS = []; daily(pet('quark:toretoise', 400), 5); tor.ore = 2; daily(tor, 6);
check('toretoise: not below 5 hearts nor over an ore', COMMANDS.length === 0);
function mine(affection, mined, pickaxe) {
  var t = pet('quark:toretoise', affection); t.ore = 3; ME.pickaxe = pickaxe; LATER = [];
  ATTACK({ getTarget: function () { return t; }, getEntity: function () { return ME; } });
  if (mined) t.ore = 0;
  LATER.forEach(function (fn) { fn(); });
  return t.drops;
}
check('toretoise: extra rolls 0/1/2/3 at 4/5/7/9 hearts', [mine(400, true, true), mine(500, true, true), mine(700, true, true), mine(900, true, true), mine(1000, true, true)].join() === '0,1,2,3,3');
check('toretoise: no extra without a pickaxe or when the hit did not mine', mine(1000, true, false) === 0 && mine(1000, false, true) === 0);
check('no errors logged: ' + ERRORS.join(), ERRORS.length === 0);
