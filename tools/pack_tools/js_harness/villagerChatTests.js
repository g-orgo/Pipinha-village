// Villager conversations: who talks, by friendship and bond, and what they remember. See run_villager_chat.sh.
var SAID = [], QUEUE = [], ONLINE = [], NEARBY = [], INFO = [];
var SEQ = 7;
Math.random = function () { SEQ = (SEQ * 16807) % 2147483647; return SEQ / 2147483647; };
console.info = function (m) { INFO.push(String(m)); };
function line(value) {
  var t = { value: value, parts: [], fontId: null };
  ['white', 'green', 'gray', 'aqua', 'gold'].forEach(function (k) { t[k] = function () { return t; }; });
  t.font = function (f) { t.fontId = f; return t; };
  t.append = function (x) { t.parts.push(x); return t; };
  return t;
}
function flat(t) { return t.value + t.parts.map(flat).join(''); }
Text = {
  of: function (x) { return line(String(x)); },
  translatable: function (key, name, item) {
    ['en_us', 'pt_br'].forEach(function (l) {
      if (key.indexOf('dialog.npc.') === 0) return;
      if (!(key in LANG[l])) return check('missing ' + l + ' ' + key, false);
      if ((LANG[l][key].indexOf('%2$s') >= 0) !== !!item) check('item in ' + l + ' ' + key, false);
    });
    return line('<' + key + '>' + (item ? '[' + item.getString() + ']' : ''));
  }
};
var AABB = { of: function () { return {}; } };
var server = {
  now: 0,
  registryAccess: function () { return RegistryAccess.EMPTY; },
  getTickCount: function () { return server.now; },
  scheduleInTicks: function (t, fn) { QUEUE.push(fn); },
  getPlayerList: function () { return { getPlayers: function () { return ONLINE; }, getPlayerByName: function (n) { return ONLINE.filter(function (p) { return p.username === n; })[0] || null; } }; }
};
function drain() { while (QUEUE.length) QUEUE.shift()(); }
function newPlayer(name, villagers) {
  var root = Probe.compound();
  root.npcData = {};
  Object.keys(villagers).forEach(function (id) {
    root.npcData[id] = { friendship: villagers[id][0], dayLastChatted: 3, dayLastPlaced: villagers[id][1] };
  });
  return { username: name, x: 0, y: 64, z: 0, server: server, persistentData: root, asleep: false,
    level: { day: 10, getEntitiesWithin: function () { return NEARBY; } },
    isSleeping: function () { return this.asleep; }, isDeadOrDying: function () { return false; },
    tell: function (t) { SAID.push({ to: name, text: flat(t) }); } };
}
function talk(player) { SAID = []; ONLINE = [player]; talkStart(server, player); drain(); return SAID; }
function speakers() { var s = {}; SAID.forEach(function (m) { var k = /dialog\.npc\.(\w+)\.name/.exec(m.text); if (k) s[k[1]] = 1; }); return Object.keys(s).sort(); }

var ALL = Object.keys(global.villagerTalks.recent);
function everyone(points) { var v = {}; ALL.forEach(function (id) { v[id] = [points, 5]; }); return v; }
var i, p, seen, m, id;

// Nobody here: not met (-1), moved out (-10) or no data at all.
same('nobody: silent', talk(newPlayer('a', { banker: [-1, 5], market: [100, -10] })).length, 0);
p = newPlayer('a', {}); delete p.persistentData.npcData;
same('new player: silent', talk(p).length, 0);
// One villager only talks to the player, in one message that waits for nothing.
p = newPlayer('a', { market: [30, 4], carpenter: [21, -10] });
m = talk(p);
same('alone: speaker', speakers().join(), 'market');
same('alone: one message', m.length, 1);
check('alone: low friendship text', m[0].text.indexOf('society_talk.direct.market_low_') >= 0);
// A gift can push friendship below zero without meaning "not met".
talk(newPlayer('a', { market: [-25, 4] })); same('negative friendship still talks', speakers().join(), 'market');
// Someone else placed the home: counts while standing near.
NEARBY = [{ type: 'easy_npc:humanoid_slim', nbt: { CustomName: '{"translate":"dialog.npc.witch.name"}' } }, { type: 'minecraft:cow' }];
p = newPlayer('a', { witch: [220, 0] }); delete p.persistentData.npcData.witch.dayLastPlaced;
m = talk(p); same('home of a friend', speakers().join(), 'witch');
check('mid friendship text', m[0].text.indexOf('witch_mid_') >= 0);
NEARBY = [];

// Order and hearts of the bonds, over many talks.
[[0, 0], [199, 0], [200, 1], [399, 1], [400, 2], [530, 2]].forEach(function (c) {
  var player = newPlayer('a', everyone(c[0])), max = -1, count = {}, wrong = 0, mixed = 0, order = true;
  for (i = 0; i < 900; i++) {
    talk(player);
    id = String(player.persistentData.getCompound('villagerChat').getString('last'));
    if (/_\d$/.test(id) && !/_(low|mid|high)_\d$/.test(id)) {
      max = Math.max(max, Number(id.slice(-1)));
      if (Number(id.slice(-1)) > 0 && !count[id.slice(0, -1) + (Number(id.slice(-1)) - 1)]) order = false;
    }
    count[id] = (count[id] || 0) + 1;
    if (SAID.length > 1) SAID.forEach(function (s) { var k = /<(society_talk\.[^>]+)>/.exec(s.text)[1]; if (k.indexOf('society_talk.pair.') !== 0 || /%/.test(LANG.en_us[k] + LANG.pt_br[k])) mixed++; });
    SAID.forEach(function (s) { var t = /\.(?:\w+_)?(low|mid|high)[._]/.exec(s.text); if (t && t[1] !== (c[0] >= 400 ? 'high' : c[0] >= 200 ? 'mid' : 'low')) wrong++; });
  }
  same(c[0] + ' points: deepest conversation', max, c[1]);
  check(c[0] + ' points: bonds in order', order);
  same(c[0] + ' points: wrong friendship texts', wrong, 0);
  same(c[0] + ' points: player addressed between villagers', mixed, 0);
  if (c[1] === 2) same(c[0] + ' points: every conversation told', Object.keys(count).filter(function (k) { return !/_(low|mid|high)_/.test(k); }).length, 71);
  if (c[1] === 2) check('close bonds talk more (' + count.banker_librarian_0 + ' x ' + count.blacksmith_trader_0 + ')', count.banker_librarian_0 > count.blacksmith_trader_0);
});

// Memories: brought up once, with the item name, by the villager they belong to, for 3 days.
function recall(player, times) { var got = []; for (i = 0; i < times; i++) talk(player).forEach(function (s) { if (s.text.indexOf('.recent.') > 0) got.push(s.text); }); return got; }
// use: "EAT", "DRINK" or nothing. id and tag only matter to the sort of item.
function thing(json, use, id, tag) {
  return {
    getHoverName: function () { return ComponentSerializer.fromJson(json, RegistryAccess.EMPTY); },
    getId: function () { return id || 'test:thing'; }, getUseAnimation: function () { return use || 'NONE'; }, hasTag: function (t) { return t === tag; }
  };
}
global.isConsumableStack = function (stack) { return stack.getUseAnimation() !== 'NONE'; };
global.cooking = [{ item: 'test:cake_block' }, { item: 'test:tubasmoke_stick' }]; global.wines = [{ item: 'test:red_wine' }];
global.artisanGoods = [{ item: 'test:aged_red_wine' }, { item: 'test:cheese_wheel' }, { item: 'test:canvas' }];
p = newPlayer('a', { market: [30, 4], witch: [30, 4] });
same('nothing to remember', recall(p, 60).length, 0);
global.rememberVillager(p, 'market', 'bought', thing('{"text":"Wheat Seeds","color":"aqua"}'));
m = recall(p, 60);
same('purchase told once', m.length, 1);
check('purchase text: ' + m[0], /npc\.market\.name.*recent\.market\.bought\.\d>\[Wheat Seeds\]/.test(m[0]));
[['loved', 'gift'], ['liked', 'gift'], ['neutral', 'meh'], ['disliked', 'bad'], ['hated', 'bad']].forEach(function (c) {
  global.rememberVillager(p, 'witch', c[0], thing('{"text":"Thing"}'));
  m = recall(p, 60);
  check(c[0] + ' gift', m.length === 1 && m[0].indexOf('recent.witch.' + c[1] + '.') > 0 && m[0].indexOf('[Thing]') > 0);
});
// The text suits the item, whoever tells it.
[['food', 'EAT'], ['drink', 'DRINK'], ['food', null, 'test:cake_block'], ['food', null, 'test:cheese_wheel'], ['drink', null, 'test:red_wine'], ['drink', null, 'test:aged_red_wine'],
  ['thing', null, 'test:canvas'], ['thing', null, 'test:tubasmoke_stick'], ['thing'], ['clothes', null, 'test:shirt', 'society:clothing']].forEach(function (c) {
  same('sort of ' + (c[2] || c[1]), global.villagerItemSort(thing('{"text":"A"}', c[1], c[2], c[3])), c[0]);
});
Object.keys(global.villagerTalks.recent).forEach(function (npc) {
  var player = newPlayer('a', {}), wrong = [], told = 0;
  player = newPlayer('a', (function () { var one = {}; one[npc] = [30, 4]; return one; })());
  [['EAT', 'food'], ['DRINK', 'drink'], [null, 'thing']].forEach(function (c) {
    ['bought', 'loved', 'neutral', 'hated'].forEach(function (kind) {
      for (var n = 0; n < 12; n++) {
        global.rememberVillager(player, npc, kind, thing('{"text":"A"}', c[0]));
        recall(player, 40).forEach(function (text) {
          var key = /recent\.\w+\.(\w+)\.(\d+)/.exec(text), sorts = global.villagerTalks.recent[npc][key[1]][Number(key[2])];
          told++; if (sorts !== 'any' && sorts.split(',').indexOf(c[1]) < 0) wrong.push(c[1] + ' ' + key[0]);
        });
      }
    });
  });
  check(npc + ': texts that suit the item (' + told + ')', told > 130 && !wrong.length);
});
global.rememberVillager(p, 'market', 'visit');
m = recall(p, 60); check('visit, without item', m.length === 1 && m[0].indexOf('recent.market.visit.') > 0);
global.rememberVillager(p, 'market', 'visit'); global.rememberVillager(p, 'market', 'bought', thing('{"text":"A"}')); global.rememberVillager(p, 'market', 'bought', thing('{"text":"B"}'));
m = recall(p, 100); check('last purchase first, then the visit', m.length === 2 && m[0].indexOf('[B]') > 0 && m[1].indexOf('.visit.') > 0);
global.rememberVillager(p, 'market', 'bought', thing('{"text":"A"}'));
p.level.day = 14; same('forgotten after 3 days', recall(p, 60).length, 0);
p.level.day = 13; same('still there on the 3rd day', recall(p, 60).length, 1);
global.rememberVillager(p, 'fisher', 'bought', thing('{"text":"A"}')); same('villager who is not here', recall(p, 60).length, 0);
global.rememberVillager(p, 'wise_oak', 'visit'); check('the wise oak keeps nothing', !p.persistentData.getCompound('villagerChat').contains('recent_wise_oak'));
// With a full town and new things to say every time, small talk is still told more often than memories.
p = newPlayer('a', everyone(100)); m = { recent: 0, direct: 0, pair: 0 };
for (i = 0; i < 2000; i++) {
  global.rememberVillager(p, 'market', 'bought', thing('{"text":"A"}'));
  id = talk(p)[0].text; Object.keys(m).forEach(function (k) { if (id.indexOf('society_talk.' + k + '.') > 0) m[k]++; });
}
check('mix: ' + JSON.stringify(m), m.recent > 400 && m.direct > m.recent && m.pair > m.direct);

// The partner that comes with the profession writes as one, by friendship; nobody else does.
function told(player, times) { var out = []; for (var k = 0; k < times; k++) talk(player).forEach(function (x) { out.push(x.text); }); return out.join(' '); }
[[0, 'low'], [250, 'mid'], [450, 'high']].forEach(function (c) {
  var player = newPlayer('a', everyone(c[0])), text;
  player.profs = ['rancher']; text = told(player, 400);
  check('partner ' + c[1], text.indexOf('direct.shepherd_rancher_' + c[1] + '_') >= 0);
  check('only that partner ' + c[1], !/direct\.(shepherd_farmer|fisher_fisher|fisher_scavenger|carpenter_winemaker|trader_cook|blacksmith_blacksmith)_/.test(text));
  check('the crush goes on ' + c[1], text.indexOf('pair.blacksmith_market.') >= 0);
});
p = newPlayer('a', everyone(450)); check('no profession, no partner', told(p, 400).indexOf('shepherd_rancher_') < 0);
check('Aiden writes about Leon to the others', /direct\.(blacksmith|market)_high_1/.test(told(newPlayer('a', everyone(450)), 800)));
p = newPlayer('a', everyone(450)); p.profs = ['blacksmith']; m = told(p, 800);
check('blacksmith: Aiden is the partner', m.indexOf('direct.blacksmith_blacksmith_high_') >= 0);
check('blacksmith: no crush on Leon', m.indexOf('pair.blacksmith_market.') < 0 && !/direct\.(blacksmith|market)_high_1/.test(m));
p = newPlayer('a', everyone(450)); p.profs = ['cook', 'blacksmith']; m = told(p, 800);
check('second profession blacksmith: no crush either', m.indexOf('pair.blacksmith_market.') < 0 && !/direct\.(blacksmith|market)_high_1/.test(m));

// Clock: first talk in 3 to 6 minutes, then every 8 to 15, not while asleep.
p = newPlayer('clock', everyone(100)); ONLINE = [p]; m = [];
INFO = [];
for (server.now = 0; server.now < 100000; server.now++) { TICK({ server: server }); if (INFO.length) { m.push(server.now); INFO = []; } drain(); }
check('first talk at ' + m[0], m[0] >= 3600 && m[0] <= 7280);
check('pauses', m.slice(1).every(function (t, n) { return t - m[n] >= 9600 && t - m[n] <= 18080; }));
p.asleep = true; for (; server.now < 140000; server.now++) TICK({ server: server });
same('asleep: silent', INFO.length, 0);
p.asleep = false; for (; server.now < 140700; server.now++) TICK({ server: server });
same('awake: talks', INFO.length, 1);
ONLINE = []; SAID = []; drain(); same('left mid talk: silent', SAID.length, 0);
LOGOUT({ player: p });
same('errors', ERRORS.join(), '');
