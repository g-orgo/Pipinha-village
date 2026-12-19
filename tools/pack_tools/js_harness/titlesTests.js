// Tests for professions/titles.js. Runs after the stubs, the real profession files and the scripts.
function titles(p) { return p.commands.filter(function (c) { return c.indexOf('title ' + p.username + ' title ') === 0; }); }
function titleCount(p) { return titles(p).length; }
function lastTitle(p) { var l = titles(p); return l.length ? JSON.parse(l[l.length - 1].split(' title ')[1]).translate : null; }
// First sync of a session: the tick handler at a multiple of 100.
function login(e) { e.player.tickCount = 100; HANDLERS.tick(e); }

var ids = [];
global.PROFESSION_COSMETICS.farmer.concat(global.PROFESSION_COSMETICS.rancher, global.PROFESSION_COSMETICS.fisher,
  global.PROFESSION_COSMETICS.winemaker, global.PROFESSION_COSMETICS.cook).forEach(function (i) { if (ids.indexOf(i) < 0) ids.push(i); });
check('15 distinct cosmetic ids', ids.length === 15);
check('tier 0 gives nothing', global.professionCosmetic('farmer', 0) === null);
check('tier 4 gives nothing', global.professionCosmetic('farmer', 4) === null);
check('farmer tier 2 is floweronhead', global.professionCosmetic('farmer', 2) === 'simplehats:floweronhead');

// 1. No profession: no reward, no title, no error.
var none = makePlayer('none', false);
login({ player: none });
check('no profession gives nothing', none.gives.length === 0 && titleCount(none) === 0);

// 2. Tier 1 on login: one hat, one title.
var a = makePlayer('a', false);
a.stages.add('profession_farmer');
login({ player: a });
check('tier 1 login gives farmerbrim', a.gives.length === 1 && a.gives[0] === 'simplehats:farmerbrim');
check('tier 1 login shows one title', titleCount(a) === 1 && lastTitle(a) === 'society.profession.title.apprentice');
check('title sound played', a.commands.some(function (c) { return c.indexOf('playsound') === 0; }));

// 3. Tier 2 and 3 during the session: hat each, no new title, tick every 100 ticks only.
a.stages.add('specialty_farming_1');
a.tickCount = 50; HANDLERS.tick({ player: a });
check('tick at 50 does nothing', a.gives.length === 1);
a.tickCount = 100; HANDLERS.tick({ player: a });
check('tick at 100 gives professional hat', a.gives.length === 2 && a.gives[1] === 'simplehats:floweronhead');
check('professional shows its title', titleCount(a) === 2 && lastTitle(a) === 'society.profession.title.professional');
a.stages.remove('specialty_farming_1'); a.stages.add('specialty_farming_2');
a.tickCount = 200; HANDLERS.tick({ player: a });
check('tier 3 hat given once', a.gives.length === 3 && a.gives[2] === 'simplehats:flowercrown');
a.tickCount = 300; HANDLERS.tick({ player: a });
check('no repeat on later tick', a.gives.length === 3);

// 4. Jump from 0 to 3 at login: all three hats, one title (master).
var j = makePlayer('j', false);
j.stages.add('profession_rancher'); j.stages.add('specialty_husbandry_2');
login({ player: j });
check('jump gives three rancher hats', j.gives.length === 3 && j.gives[0] === 'simplehats:chickenonhead' && j.gives[2] === 'simplehats:cowboy');
check('jump shows one title, master', titleCount(j) === 1 && lastTitle(j) === 'society.profession.title.master');

// 5. Refund and relearn: no second payment.
a.stages.remove('profession_farmer'); a.stages.remove('specialty_farming_2');
a.tickCount = 400; HANDLERS.tick({ player: a });
check('refund does not take or pay', a.gives.length === 3);
a.stages.add('profession_farmer'); a.stages.add('specialty_farming_2');
a.tickCount = 500; HANDLERS.tick({ player: a });
check('relearn does not pay again', a.gives.length === 3);

// 6. Second profession mid-session: cook tier 1, no new title.
a.stages.add('profession_cook');
a.tickCount = 600; HANDLERS.tick({ player: a });
check('second profession pays its hat', a.gives[a.gives.length - 1] === 'simplehats:eggonhead');
check('second profession shows apprentice', lastTitle(a) === 'society.profession.title.apprentice');

// 7. Fake player: nothing.
var f = makePlayer('f', true);
f.stages.add('profession_fisher');
login({ player: f });
check('fake player gets nothing', f.gives.length === 0 && titleCount(f) === 0);

// 8. Next login with nothing new: no title, no hat.
var before = titleCount(a);
login({ player: a });
check('next login without news shows nothing', titleCount(a) === before && a.gives.length === 4);
