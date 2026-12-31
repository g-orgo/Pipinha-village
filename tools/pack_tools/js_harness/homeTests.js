(function () {
  var over = makeLevel('minecraft:overworld');
  var end = makeLevel('minecraft:the_end');
  var server = makeServer([over, end]);
  var p = makePlayer(server, over, 10.5, 70, -3.5);
  var ship = null;
  var other = null;
  check('/home without a home says so', run('home', p) === 0 && p.told === 'pipinha.home.none');
  p.ground = false; check('/sethome in the air is refused', run('sethome', p) === 0 && p.told === 'pipinha.home.not_standing');
  p.ground = true; check('/sethome on the ground', run('sethome', p) === 1 && p.told === 'pipinha.home.set');
  p.x = 900; p.y = -100; p.level = end;
  check('/home from another dimension', run('home', p) === 1 && p.level === over && near(p.x, 10.5) && near(p.y, 70) && p.y >= 70 && near(p.z, -3.5));
  check('same view, no fall distance, nothing held', p.yaw === 90.5 && p.resets === 1 && p.frozen === null);

  ship = makeShip(100, 130, 100); p.ship = ship; p.x = 103; p.y = 135; p.z = 98;
  check('/sethome on a structure', run('sethome', p) === 1 && p.told === 'pipinha.home.set_ship');
  check('one point per player', Object.keys(over.points.map).length === 1);
  ship.pose.position().set(500, 90, -200); p.ship = null; p.x = 0; p.y = 0; p.z = 0;
  check('/home follows the structure', run('home', p) === 1 && near(p.x, 503) && near(p.y, 95) && near(p.z, -202));
  check('held to the structure, with the real packet', p.frozen && p.frozen.id === String(ship.id) && p.sent === 1);
  ship.pose.orientation().rotateY(Math.PI / 2);
  check('/home on a structure that turned', run('home', p) === 1 && near(p.x, 498) && near(p.z, -203));
  delete SHIPS[String(ship.id)];
  check('structure gone, never saved: last known place', run('home', p) === 1 && near(p.x, 103) && near(p.y, 135));
  Object.keys(over.points.map).forEach(function (k) { delete over.points.map[k]; });
  check('point lost: message, no teleport', run('home', p) === 0 && p.told === 'pipinha.home.lost');

  p.level = end; check('home in another dimension', run('sethome', p) === 1 && Object.keys(end.points.map).length === 1);
  p.level = over; run('sethome', p); check('old point removed in its own dimension', Object.keys(end.points.map).length === 0);
  other = makePlayer(server, over, 1, 2, 3); other.uuid = 'u2';
  check('homes are per player', run('home', other) === 0);

  other.deck = true;
  check('/sethome on a Create contraption', run('sethome', other) === 1 && other.told === 'pipinha.home.set_ship');
  ANCHORS.held = [];
  check('/home on it waits for the contraption', run('home', other) === 1 && ANCHORS.held.length === 1 && ANCHORS.followed[ANCHORS.held[0]]);
  other.deck = false; ANCHORS.forgotten = 0;
  check('/sethome back on the ground', run('sethome', other) === 1 && other.told === 'pipinha.home.set' && ANCHORS.forgotten === 1);
})();

(function () {
  var Pos = REAL.load('net.minecraft.core.BlockPos');
  var queue = [];
  var blocks = {};
  var broken = [];
  var target = new Pos(0, 65, 0);
  var logs = [[0, 64, 0], [0, 65, 0], [0, 66, 0], [0, 67, 0], [3, 66, 0]].map(function (c) { return new Pos(c[0], c[1], c[2]); });
  var level = {
    isClientSide: function () { return false; },
    getServer: function () { return { scheduleInTicks: function (t, f) { queue.push(f); } }; },
    getBlock: function (pos) { return { hasTag: function () { return !!blocks[pos.toShortString()]; } }; },
  };
  level['destroyBlock(net.minecraft.core.BlockPos,boolean)'] = function (pos) { broken.push(pos.toShortString()); };
  // Left after the fall: stump, chopped log above the cut and a low branch.
  ['0, 64, 0', '0, 66, 0', '3, 66, 0'].forEach(function (k) { blocks[k] = true; });
  NATIVE.fell({
    getLevel: function () { return level; }, getChoppedBlockPos: function () { return target; },
    getFellData: function () { return { getTree: function () { return { streamLogs: function () { return { toList: function () { return logs; } }; } }; } }; },
  });
  check('tree: nothing is touched before the fall', broken.length === 0 && queue.length === 1);
  queue[0]();
  check('tree: floating pieces broken, stump kept', broken.join(';') === '0, 66, 0;3, 66, 0');
  check('tree: real Level has destroyBlock(pos, drop)', REAL.has('net.minecraft.world.level.Level', 'destroyBlock', 'net.minecraft.core.BlockPos,boolean'));
})();

(function () {
  var got = {};
  TAGS({ add: function (tag, id) { got[id] = tag; } });
  function all(list) { return list.every(function (n) { return got['minecraft:' + n] === 'ftbultimine:excluded_blocks'; }); }
  check('ultimine: crops', all(['wheat', 'carrots', 'potatoes', 'beetroots', 'nether_wart', 'cocoa', 'sweet_berry_bush', 'melon_stem', 'melon', 'sugar_cane', 'torchflower_crop', 'pitcher_crop']));
  check('ultimine: trees', all(['oak_leaves', 'oak_sapling', 'mushroom_stem', 'bamboo', 'cactus']) && !!got['#minecraft:logs']);
  check('ultimine: still works on the rest', ['stone', 'dirt', 'iron_ore', 'farmland', 'fire', 'frosted_ice', 'short_grass', 'poppy', 'copper_block', 'amethyst_cluster'].every(function (n) { return !got['minecraft:' + n]; }));
})();
