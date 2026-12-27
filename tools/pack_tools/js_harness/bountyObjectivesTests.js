// The bounty board only asks for what the player lives. See run_bounty_objectives.sh.
// DATA: real pools, decrees, aliases, tags and the stats given to the test players.
var POOLS = {}, HANDLERS = [], FISHES = DATA.fishes;
Object.keys(DATA.pools).forEach(function (id) {
  var items = Object.keys(DATA.pools[id]).map(function (key) {
    var raw = DATA.pools[id][key];
    return { getId: function () { return id + '.' + key; }, getType: function () { return raw.type; }, getContent: function () { return raw.content; } };
  });
  POOLS[id] = { getItems: function () { return items; } };
});
var DECREES = Object.keys(DATA.decrees).map(function (id) {
  return { getId: function () { return id; }, getObjectives: function () { return DATA.decrees[id]; } };
});
Java.loadClass = function (name) {
  if (name.endsWith('ListTag')) return function () { return Probe.snbt('{l:[]}').getList('l', 8); };
  if (name.endsWith('StringTag')) return { valueOf: function (s) { return Probe.snbt('{s:"' + s + '"}').get('s'); } };
  if (name.endsWith('BountyStack')) return function (stack) { return stack.paper; };
  return { name: name };
};
var LOGGED = [];
console.info = function (m) { LOGGED.push(String(m)); };
var DAY = 20, SEASON = 'spring', PROFESSIONS = ['rancher'], DEMAND = 'demand_rancher_2';
global.mercantilBountifulContent = function () { return { getPoolMap: function () { return { get: function (id) { return POOLS[id]; } }; }, getDecrees: function () { return DECREES; } }; };
global.canonicalItems = DATA.canonical;
global.getDay = function () { return DAY; };
global.getSeasonFromLevel = function () { return SEASON; };
global.getProfessions = function () { return PROFESSIONS; };
global.weeklyDemandOpenTrade = function () { return 'rancher'; };
global.weeklyDemandDecree = function () { return DEMAND; };
Item = {
  exists: function () { return true; },
  of: function (id) { return { getItem: function () { return id; }, getHoverName: function () { return id; }, hasTag: function () { return FISHES.indexOf(id) >= 0; } }; },
};
var Ingredient = { of: function (tag) { return { itemIds: DATA.tags[tag.substring(1)] || [] }; } };
var BlockEvents = { rightClicked: function (id, fn) { HANDLERS.push(fn); } };

function makeTester(stats, npcs) {
  var data = Probe.snbt('{npcData:{' + npcs + '}}');
  return {
    username: 'tester', persistentData: data, papers: [],
    getInventory: function () { var held = this.papers; return { getContainerSize: function () { return held.length; }, getItem: function (i) { return held[i]; } }; },
    stats: {
      getItemsCrafted: function (id) { return stats.crafted[id] || 0; },
      getItemsPickedUp: function (id) { return stats.picked_up[id] || 0; },
      getFishCaught: function () { return stats.fish || 0; },
    },
  };
}
function contentsOf(ids) {
  return ids.map(function (id) { var at = id.indexOf('.'); return DATA.pools[id.substring(0, at)][id.substring(at + 1)].content; });
}
function has(ids, content) { return contentsOf(ids).indexOf(content) >= 0; }
