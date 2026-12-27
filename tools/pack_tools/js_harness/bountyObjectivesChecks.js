var NPCS = 'shepherd:{friendship:120,dayLastGifted:10},banker:{friendship:40,dayLastGifted:18},market:{friendship:-1,dayLastGifted:-4},wise_oak:{friendship:90,dayLastGifted:-4}';
var real = makeTester(DATA.save, NPCS);
var ids = global.bountyObjectives(real, {}, ['husbandry', DEMAND]);
check('rancher is asked for the milk already taken', has(ids, 'society:milk') && has(ids, 'society:sheep_milk'));
check('no mayonnaise before the first one', !contentsOf(ids).some(function (c) { return c.indexOf('mayonnaise') >= 0; }));
check('no cheese before the first one', !contentsOf(ids).some(function (c) { return c.indexOf('cheese') >= 0; }));
check('gift for a known villager', has(ids, 'society:gift/shepherd'));
check('no gift within 3 days of the last', !has(ids, 'society:gift/banker'));
check('no gift for who was not met', !has(ids, 'society:gift/market') && !has(ids, 'society:gift/witch') && !has(ids, 'society:gift/wise_oak'));
OUT.push('     real save, rancher: ' + contentsOf(ids).join(', '));
var maker = makeTester({ crafted: {}, picked_up: { 'society:turkey_mayonnaise': 1 } }, '');
check('mayonnaise is asked once made, by its demand entry', global.bountyObjectives(maker, {}, ['husbandry', DEMAND]).indexOf('demand_rancher_2.demand_rancher_2') >= 0);
var novice = makeTester({ crafted: {}, picked_up: {} }, '');
ids = global.bountyObjectives(novice, {}, ['spring', DEMAND]);
check('new player gets the crops of the season', ids.length > 4 && has(ids, 'minecraft:carrot'));
check('new player who never fished gets no fish', !has(ids, 'minecraft:cod'));
PROFESSIONS.concat(['farming', 'fishing', 'cooking', 'vinicultura', 'autumn', 'winter', 'summer']).forEach(function (d) {
  check('never empty: ' + d, global.bountyObjectives(novice, {}, [d]).length > 0);
});
var alias = Object.keys(DATA.canonical).filter(function (k) { return DATA.canonical[k] === 'minecraft:carrot' || DATA.pools.farming_objs_shipping && Object.keys(DATA.pools.farming_objs_shipping).some(function (e) { return DATA.pools.farming_objs_shipping[e].content === DATA.canonical[k]; }); })[0];
var dup = { crafted: {}, picked_up: {} };
dup.picked_up[alias] = 1;
check('duplicate ' + alias + ' counts as ' + DATA.canonical[alias], has(global.bountyObjectives(makeTester(dup, ''), {}, ['farming']), DATA.canonical[alias]));

// The board, on real NBT.
var NBT = Probe.snbt('{decree_inv:{Items:[{Slot:0b,id:"bountiful:decree",components:{"bountiful:decree_data":{ids:["armorer"],rank:1}}}]},bounty_inv:{Items:[{Slot:1b,id:"bountiful:bounty"}]},lastUpdated:5L}');
var SAVES = 0, STORE = Probe.compound();
global.setBlockEntityData = function (block, nbt) { SAVES++; };
function click() {
  ERRORS = [];
  SAVES = 0;
  HANDLERS[0]({ level: { dimension: 'minecraft:overworld', getLevelData: function () { return { getGameTime: function () { return 100000; } }; } }, player: real, server: { persistentData: STORE },
    block: { x: 1, y: 2, z: 3, getEntityData: function () { return NBT; } } });
  if (ERRORS.length) check('board logged: ' + ERRORS[0], false);
}
function papers() { return NBT.getCompound('bounty_inv').getList('Items', 10).size(); }
click();
check('first click: list written, papers dropped, board saved', NBT.getList('pipinhaObjectives', 8).size() > 2 && papers() === 0 && SAVES === 1);
click();
check('second click on the same day changes nothing', SAVES === 0);
var paper = function (npc) { return '{Slot:1b,id:"bountiful:bounty",components:{"bountiful:bounty_objs":[{content:"society:gift/' + npc + '"}]}}'; };
NBT.put('bounty_inv', Probe.snbt('{Items:[' + paper('shepherd') + ',' + paper('banker') + ',{Slot:4b,id:"bountiful:bounty"}]}'));
click();
check('only the paper of the villager gifted recently leaves', papers() === 2 && SAVES === 1);
NBT.remove('pipinhaObjectives');
click();
check('board from before the update starts over', papers() === 0 && NBT.contains('pipinhaObjectives'));

// Gift accepted: one contract advances once.
function giftPaper(npc) {
  var state = { done: 0, alerts: 0 };
  var entry = { getContent: function () { return 'society:gift/' + npc; }, getAmount: function () { return 1; }, getId: function () { return 'x'; } };
  state.isEmpty = function () { return false; };
  state.id = 'bountiful:bounty';
  state.paper = { getObjs: function () { return [entry]; }, progressOf: function () { return state.done; }, 'advance(java.lang.String)': function () { state.done++; }, checkForCompletionAndAlert: function () { state.alerts++; } };
  return state;
}
var first = giftPaper('shepherd'), second = giftPaper('shepherd');
real.papers = [first, second];
check('contract in hand: no second one for the same villager', !has(global.bountyObjectives(real, {}, ['husbandry']), 'society:gift/shepherd'));
global.advanceGiftBounties(real, 'banker');
check('gift to another villager does not count', first.done === 0);
global.advanceGiftBounties(real, 'shepherd');
check('one gift completes one contract', first.done === 1 && first.alerts === 1 && second.done === 0);
