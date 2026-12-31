// Stubs + tests for loot/uniqueCosmetics.js with loot/chestRulesLoot.js, run by run_unique_cosmetics.sh.
var OUT = [], RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = { info: function () {}, warn: function (m) { OUT.push('WARN ' + m); RESULT++; }, error: function (m) { OUT.push('ERR ' + m); RESULT++; } };
// id -> [armor slot, curios slots]
var ITEMS = {}, TICK = 1, HANDLERS = {}, MODS = [];
function put(id, armor, slots) { ITEMS[id] = [armor, slots || []]; }
['hat:head', 'shirt:chest', 'pants:legs', 'shoes:feet'].forEach(function (p) { put('sewingkit:wool_' + p.split(':')[0], p.split(':')[1]); });
['helmet:head', 'chestplate:chest', 'leggings:legs', 'boots:feet'].forEach(function (p) { put('meadow:fur_' + p.split(':')[0], p.split(':')[1]); });
['white', 'red', 'blue'].forEach(function (c) { put('etcetera:' + c + '_sweater', 'chest'); put('etcetera:' + c + '_hat', 'head'); });
put('candlelight:dress', 'chest'); put('candlelight:flower_crown', 'head'); put('beachparty:crocs', 'feet');
for (var n = 0; n < 40; n++) { put('simplehats:h' + n, null, ['head']); put('botania:cosmetic_' + n, null, ['necklace']); }
['simplehats:hatbag_common', 'simplehats:hatscraps_common', 'minecraft:bread', 'minecraft:stone'].forEach(function (id) { put(id, null); });
function Stack(id, c) { this.id = id; this.count = c || 1; }
Stack.prototype = {
  getId: function () { return this.id; }, isEmpty: function () { return !ITEMS[this.id]; }, getItem: function () { return this; }, get: function () { return null; },
  getCount: function () { return this.count; }, setCount: function (c) { this.count = c; }, getRarity: function () { return 'COMMON'; },
  getEquipmentSlot: function () { var a = ITEMS[this.id][0]; return a ? { getName: function () { return a; } } : null; },
};
var Item = { of: function (id, c) { return new Stack(id, c); }, exists: function (id) { return !!ITEMS[id]; } };
function Never() {}
var LEVEL = {
  dimension: 'minecraft:overworld', isClientSide: function () { return false; }, getRandom: function () { return RND; },
  getServer: function () { return { getPlayerList: function () { return { getPlayers: function () { return { size: function () { return 1; }, get: function () { return P; } }; } }; } }; },
};
var CURIOS = {
  'getItemStackSlots(net.minecraft.world.item.ItemStack,net.minecraft.world.level.Level)': function (s) { return { keySet: function () { return ITEMS[s.id][1]; } }; },
  getCuriosInventory: function () { return { isPresent: function () { return false; } }; },
};
var Java = { loadClass: function (name) {
  if (name.indexOf('LootContextParams') >= 0) return { THIS_ENTITY: 'e', ORIGIN: 'o', LAST_DAMAGE_PLAYER: 'k' };
  if (name.indexOf('BuiltInRegistries') >= 0) return { ITEM: { keySet: function () { return Object.keys(ITEMS); } } };
  if (name.indexOf('CuriosApi') >= 0) return CURIOS;
  if (name.indexOf('CosArmorAPI') >= 0) return { getCAStacks: function () { return { getSlots: function () { return 1; }, getStackInSlot: function () { return new Stack('beachparty:crocs'); } }; } };
  if (name.indexOf('Equipable') >= 0) return { get: function () { return null; } };
  if (name.indexOf('SkillsAPI') >= 0) return {};
  if (name.indexOf('ItemReward') >= 0) return function (id, q, stack) { this.claim = function () { GIVEN.push(stack.id); }; };
  if (name.indexOf('DataComponents') >= 0) return { FOOD: 'food' };
  return Never;
} };
var GIVEN = [];
var global = { timed: function (name, fn) { return fn; }, removedItems: [], canonicalItems: {}, getProfessions: function () { return []; }, professions: {} };
var RND = { nextFloat: function () { return Math.random(); }, nextInt: function (k) { return Math.floor(Math.random() * k); } };
function player(uuid) {
  var data = {};
  var p = {
    data: data, isPlayer: function () { return true; }, isFake: function () { return false; }, uuid: uuid, level: LEVEL,
    server: { getTickCount: function () { return TICK; } }, getName: function () { return { getString: function () { return uuid; } }; }, getRandom: function () { return RND; },
    persistentData: { getString: function (k) { return data[k] || ''; }, putString: function (k, v) { data[k] = v; } },
  };
  return p;
}
var P = player('a');
var LootType = { CHEST: 'CHEST', FISHING: 'FISHING', ARCHAEOLOGY: 'ARCH', VAULT: 'VAULT', GIFT: 'GIFT', ENTITY: 'ENTITY' };
var LootJS = { modifiers: function (fn) { var add = function (f) { return { customAction: function (a) { MODS.push([f, a]); } }; }; fn({ addTableModifier: add, addBlockModifier: add }); } };
function on(name) { return function (a, b) { HANDLERS[name] = b || a; }; }
var ItemEvents = { rightClicked: on('use') }, EntityEvents = { spawned: on('spawn') }, FTBQuestsEvents = { customReward: on('quest') };
var PlayerEvents = { inventoryChanged: on('inv'), inventoryOpened: on('open'), loggedIn: on('login') };
var LOOKS = { clothes: ['candlelight:dress', 'sewingkit:wool_shirt'], hat: ['simplehats:hatbag_common', 'sewingkit:wool_hat'], accessory: ['botania:cosmetic_1'] };
function js(v) { return { getAsJsonObject: function () { return this; }, getAsJsonArray: function (k) { return js(v[k]); }, get: function (k) { return js(v[k]); }, has: function (k) { return v[k] !== undefined; }, size: function () { return v.length; }, getAsString: function () { return v; }, getAsInt: function () { return v; } }; }
var JsonIO = { readJson: function (path) { var t = /(\w+)\.json$/.exec(path)[1]; return js({ pools: [{ entries: LOOKS[t].map(function (id) { return { name: id, weight: 2 }; }) }] }); } };
var rareGearRoll = function () { return false; }, rareGearEnchant = function (s) { return s; };
function roll(type, ids, who, size) {
  var list = ids.map(function (id) { return new Stack(id); });
  var loot = { size: function () { return list.length; }, get: function (i) { return list[i]; }, clear: function () { list = []; }, addItem: function (s) { list.push(s); } };
  var ctx = { getParamOrNull: function (k) { return k === 'e' ? who : null; }, getLevel: function () { return LEVEL; }, getRandom: function () { return RND; }, getQueriedLootTableId: function () { return 'test:chest'; } };
  MODS.forEach(function (m) { if (m[0] === type) m[1](ctx, loot); });
  return list.map(function (s) { return s.id; });
}
function worn(ids) { return ids.filter(function (id) { return !!chestRulesWearable(id, LEVEL); }); }

function runTests() {
  var seen = {}, repeats = 0, total = 0, all = 0, i, got, hits, base, q, before, item, cancelled;
  Object.keys(ITEMS).forEach(function (id) { if (chestRulesWearable(id, LEVEL)) all++; });
  for (i = 0; i < 1500; i++) {
    TICK++;
    worn(roll('CHEST', i % 3 ? ['minecraft:bread'] : ['simplehats:h3', 'simplehats:hatbag_common'], P)).forEach(function (id) { total++; if (seen[id]) repeats++; seen[id] = true; });
  }
  check('1500 chests: no repeated piece (' + repeats + ' of ' + total + ')', repeats === 0);
  check('every piece shows up once (' + total + ' of ' + all + ')', total === all);
  TICK++;
  check('all found: the table piece is dropped, the rest stays', roll('FISHING', ['simplehats:h3', 'minecraft:bread'], P).join() === 'minecraft:bread');
  P = player('saved'); P.data.pipinhaCosmeticsFound = 'simplehats:h3;simplehats:h4';
  check('the record is read back from the player', roll('ENTITY', ['simplehats:h4'], P)[0] !== 'simplehats:h4');

  // half of the picks complete the outfit
  hits = 0; base = 0;
  for (i = 0; i < 4000; i++) {
    if (uniquePick(chestRulesCosmeticGroups(LEVEL), CHEST_RULES.cosmeticTypes, { 'meadow:fur_boots': true }, {}, RND)[0].indexOf('meadow:fur_') === 0) hits++;
    if (uniquePick(chestRulesCosmeticGroups(LEVEL), CHEST_RULES.cosmeticTypes, {}, {}, RND)[0].indexOf('meadow:fur_') === 0) base++;
  }
  check('outfit chance rises (' + (base / 40).toFixed(1) + '% -> ' + (hits / 40).toFixed(1) + '%)', hits > base * 2);
  check('outfits: color pair, listed and by name', uniqueSetOf('etcetera:red_hat') === uniqueSetOf('etcetera:red_sweater') && uniqueSetOf('etcetera:red_hat') !== uniqueSetOf('etcetera:blue_hat') && uniqueSetOf('meadow:fur_boots') === uniqueSetOf('meadow:fur_helmet') && !uniqueSetOf('simplehats:h1'));

  // the same roll seen by two loot modifiers keeps its piece; the next tick swaps it
  P = player('b'); TICK++;
  got = roll('littlejoys:dig_spot', ['simplehats:h1'], P);
  check('dig spot gives a new piece as is, twice in the same roll', got[0] === 'simplehats:h1' && roll('littlejoys:dig_spot', got, P)[0] === 'simplehats:h1');
  TICK++;
  check('next dig swaps it for a looks-only piece', ['candlelight:dress', 'sewingkit:wool_shirt', 'simplehats:hatbag_common', 'sewingkit:wool_hat', 'botania:cosmetic_1'].indexOf(roll('littlejoys:dig_spot', ['simplehats:h1'], P)[0]) >= 0);

  // no opener: filtered, not recorded
  P = player('c'); TICK++;
  got = worn(roll('CHEST', ['simplehats:h1'], null));
  check('a chest nobody opened does not count as found', got.length > 0 && !P.data.pipinhaCosmeticsFound);
  HANDLERS.inv({ item: { id: 'simplehats:h1', isEmpty: function () { return false; } }, player: P });
  check('the piece counts once in the inventory', uniqueFound(P)['simplehats:h1'] === true);
  HANDLERS.login({ player: P });
  check('worn in Cosmetic Armor counts, the record survives the login', uniqueFound(P)['beachparty:crocs'] && uniqueFound(P)['simplehats:h1']);
  HANDLERS.open({ player: P, inventoryContainer: { slots: [['simplehats:h7', true], ['simplehats:h8', false]].map(function (s) { return { hasItem: function () { return true; }, mayPickup: function () { return s[1]; }, getItem: function () { return new Stack(s[0]); } }; }) } });
  check('stored pieces count, display slots do not', uniqueFound(P)['simplehats:h7'] && !uniqueFound(P)['simplehats:h8']);

  // hat bag and fishing box
  TICK++;
  HANDLERS.use({ item: { id: 'simplehats:hatbag_common' }, level: LEVEL, player: P });
  item = new Stack('simplehats:h1');
  HANDLERS.spawn({ entity: { getItem: function () { return item; }, setItem: function (s) { item = s; } }, level: LEVEL, cancel: function () { cancelled = true; } });
  check('hat bag gives another hat (' + item.id + ')', item.id !== 'simplehats:h1' && item.id.indexOf('simplehats:h') === 0 && uniqueFound(P)[item.id] && !cancelled);
  TICK++;
  HANDLERS.use({ item: { id: 'aquaculture:box' }, level: LEVEL, player: P });
  roll('aquaculture:box/box', ['candlelight:dress'], null);
  check('fishing box counts for who opened it', uniqueFound(P)['candlelight:dress'] === true);

  // quests: 5 looks, then the full list, never a repeat
  P = player('d'); GIVEN = [];
  q = { player: P, notify: true, reward: { getQuest: function () { return null; } } };
  for (i = 0; i < all + 10; i++) HANDLERS.quest(q);
  before = {};
  check('quest cosmetics never repeat (' + GIVEN.length + ')', GIVEN.length >= all && GIVEN.every(function (id) { var ok = !before[id]; before[id] = true; return ok; }));
}
