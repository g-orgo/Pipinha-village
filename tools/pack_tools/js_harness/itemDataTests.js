// Break and place cycles of the items that keep data. See run_item_data.sh.
function attempt(name, fn) {
  ERRORS = [];
  try { fn(); } catch (e) { check(name + ' threw: ' + e, false); }
  if (ERRORS.length) check(name + ' logged: ' + ERRORS[0], false);
}
function nbtNumber(tag) { return tag ? parseFloat(String(tag.getAsString())) : 0; }
var POND0 = { type: '', quest_id: 0, population: 0, max_population: 3, non_native_fish: 0 };
var PONDP = { facing: 'north', valid: true, mature: false, upgraded: false, quest: false };
function pondState(b) {
  var d = b.be.getData();
  // The scripts keep quest_id as text in some paths, so numbers are read like the scripts do.
  return [d.getString('type')].concat(['population', 'max_population', 'quest_id', 'non_native_fish'].map(function (k) { return nbtNumber(d.get(k)); }), b.properties.get('quest')).join(' ');
}
function place(id, stack, props, initial) {
  var b = makeBlock(id, props, initial);
  fire('placed', id, { block: b, player: makePlayer(stack), server: server, level: level });
  return b;
}

attempt('pond', function () {
  var b = makeBlock('society:fish_pond', PONDP, POND0);
  var p = makePlayer('5x aquaculture:minnow');
  global.handleFishPondRightClick(click(b, p));
  same('pond: first fish goes in', pondState(b), 'aquaculture:minnow 1 3 0 1 false');
  global.handleFishPondRightClick(click(b, p));
  same('pond: second fish of the same kind', pondState(b), 'aquaculture:minnow 2 3 0 2 false');
  same('pond: fish used', p.main.count, 3);
  b.be.reload();
  // Morning tick: one fish is born.
  level.blocks.pond = b;
  ROLL = 0.9;
  global.handleFishPondTick({ block: b, level: level, tick: 1 });
  same('pond: morning tick', pondState(b) + ' ' + b.properties.get('mature'), 'aquaculture:minnow 3 3 0 2 false true');
  b.properties.put('mature', 'false');
  ROLL = 0.5;
  global.handleFishPondTick({ block: b, level: level, tick: 1 });
  check('pond: full pond asks for an item: ' + pondState(b), String(b.properties.get('quest')) === 'true');
  fire('rightClicked', 'society:fish_pond', click(b, makePlayer()));
  check('pond: click shows fish and population: ' + JSON.parse(UI.fishName.text).text, /^3\/3 /.test(JSON.parse(UI.fishName.text).text));
  var before = pondState(b);
  var drops = breakBlock(b);
  same('pond: one drop', drops.length, 1);
  same('pond: tooltip', tooltip('pipinha:fish_pond', drops[0]), 'block.society.fish_pond.fish.type(aquaculture:minnow) | block.society.fish_pond.fish.population(3, 3)');
  var again = place('society:fish_pond', drops[0], PONDP, POND0);
  again.be.reload();
  same('pond: placed again keeps everything', pondState(again), before);
  // Quest delivery and fish taken out still work in the placed pond.
  var quest = global.fishPondDefinitions.get('aquaculture:minnow').quests[0].requestedItems[again.be.getData().getInt('quest_id')];
  var giver = makePlayer('64x ' + quest.item);
  giver.main.count = 64;
  global.handleFishPondRightClick(click(again, giver));
  same('pond: item delivered, population limit goes up', again.be.getData().getInt('max_population') + ' ' + again.properties.get('quest'), '5 false');
  var taker = makePlayer();
  taker.crouching = true;
  global.handleFishPondRightClick(click(again, taker));
  same('pond: fish taken out', taker.given.length + ' ' + taker.given[0].id + ' ' + again.be.getData().getInt('population'), '1 aquaculture:minnow 2');
  again.properties.put('mature', 'true');
  POPPED = [];
  global.handleFishPondRightClick(click(again, makePlayer()));
  check('pond: harvest gives roe: ' + POPPED.map(function (s) { return s.count + 'x ' + s.id; }).join(', '), POPPED.length > 0 && POPPED[0].id === 'society:minnow_roe');
  var tag = Probe.compound();
  H['jade society:fish_pond_jade'][0](tag, { blockEntity: { data: again.be.getData() } });
  same('pond: Jade data', tag.getString('type') + ' ' + global.nbtNum(tag.population) + ' ' + global.nbtNum(tag.max_population), 'aquaculture:minnow 2 5');
  same('pond: empty pond drops a plain item', breakBlock(makeBlock('society:fish_pond', PONDP, POND0))[0].customData.isEmpty(), true);
  var old = place('society:fish_pond', Item.of('society:fish_pond[minecraft:custom_data={type:"minecraft:cod",population:4,max_population:5,quest:true,quest_id:1}]'), PONDP, POND0);
  same('pond: item converted from 1.20.1', pondState(old), 'minecraft:cod 4 5 1 0 true');
  var legacy = makeBlock('society:fish_pond', PONDP, { type: '1', quest_id: '0', population: '2', max_population: '3', non_native_fish: 0 });
  global.handleFishPondTick({ block: legacy, level: level, tick: 1 });
  check('pond: old numeric fish type converted: ' + pondState(legacy), pondState(legacy).indexOf(':') > 0);
});

attempt('prize machine', function () {
  var b = makeBlock('society:prize_machine', { facing: 'north' }, { prize: 0 });
  var nbt = b.getEntityData();
  nbt.merge({ data: { prize: 12 } });
  global.setBlockEntityData(b, nbt);
  var drop = breakBlock(b)[0];
  same('prize machine: item', Probe.tag(drop.customData), '{prize:12}');
  same('prize machine: placed again', place('society:prize_machine', drop, {}, { prize: 0 }).be.getData().getInt('prize'), 12);
});

attempt('mana fruit', function () {
  global.getCropQuality = function () { return 2; };
  var b = makeBlock('society:mana_fruit_crop', { age: 7 });
  b.getProperties = function () { return { get: function () { return '7'; } }; };
  level.blocks.pond = b;
  POPPED = [];
  fire('rightClicked', 'society:mana_fruit_crop', click(b, makePlayer(null, null, ['paradise_crop', 'crop_collector'])));
  same('mana fruit: count and quality', POPPED[0].count + ' ' + global.getQualityLevel(POPPED[0]), '4 2');
});

var PLUSH0 = { type: '', quest_id: 0, quality: 0, affection: 0 };
var DUCK = 'perfectplushies:adv_duck_plushie';
function plushState(b) {
  var d = b.be.getData();
  return ['type', 'quest_id', 'affection', 'quality'].map(function (k) { return nbtNumber(d.get(k)); }).join(' ');
}
attempt('plushie', function () {
  ROLL = 0.04; // Best quality of the capsule.
  var p = makePlayer('3x society:plushie_capsule', null, ['the_red_and_the_black', 'women_who_run_with_the_plushies']);
  SPAWNED = [];
  fire('itemRight', 'society:plushie_capsule', { player: p, item: p.main, server: server, level: level, hand: 'MAIN_HAND' });
  var got = SPAWNED[0].item;
  same('capsule: plushie', got.count + ' ' + got.id + ' ' + global.getQualityLevel(got) + ' ' + got.customData.getInt('affection') + ' ' + got.customData.contains('type'), '2 ' + DUCK + ' 3 2 true');
  same('capsule: used', p.main.count, 2);

  var item = global.makePlushieItem(DUCK, 3, '{type:4,quest_id:2,affection:1}');
  check('plushie: tooltip: ' + tooltip('pipinha:plushie', item), tooltip('pipinha:plushie', item).indexOf('sommelier') > 0);
  var b = place(DUCK, item, { facing: 'north' }, PLUSH0);
  b.be.reload();
  same('plushie: placed', plushState(b), '4 2 1 3');
  // Wrong gift: asks for the right one. Right gift: one more heart.
  var wrong = makePlayer('minecraft:dirt');
  global.plushieRightClick(click(b, wrong));
  check('plushie: asks for a gift: ' + wrong.told.join(' | '), wrong.told[0] === 'society.plushie.want_gift');
  global.plushieRightClick(click(b, makePlayer('minecraft:stone')));
  same('plushie: gift accepted', b.be.getData().getInt('affection'), 2);
  global.plushieRightClick(click(b, makePlayer('minecraft:dirt')));
  var before = plushState(b);
  var drop = breakBlock(b)[0];
  same('plushie: placed again keeps everything', plushState(place(DUCK, drop, {}, PLUSH0)), before);
  var tag = Probe.compound();
  H['jade society:plushie_jade'][0](tag, { blockEntity: { data: b.be.getData() } });
  same('plushie: Jade data', global.nbtStr(tag.type) + ' ' + global.nbtNum(tag.affection) + ' ' + global.nbtNum(tag.quality), '4 2 3');
  same('plushie: no data drops a plain item', breakBlock(makeBlock(DUCK, {}, PLUSH0))[0].customData.isEmpty(), true);
  same('plushie: plain item placed', place(DUCK, Item.of(DUCK), {}, PLUSH0).be.getData().getString('type'), '');
});

attempt('plushie with animal', function () {
  global.checkEntityTag = function () { return true; };
  var cow = level.createEntity('minecraft:cow');
  cow.customName = Text.of("Mimosa d'Água");
  cow.setRemoved = nop;
  cow.persistentData.merge({ affection: 1000, ageLastMilked: 12, clockwork: false, bff: true });
  cow.nbt.merge({ Variant: 'blue' });
  function catchCow(affection) {
    var p = makePlayer('2x society:sunlit_crystal', global.makePlushieItem(DUCK, 2, '{type:6,quest_id:0,affection:' + affection + '}'));
    fire('entity', '*', { hand: 'MAIN_HAND', level: level, target: cow, item: p.main, player: p, server: server });
    return p;
  }
  same('crystal: refuses a plushie with 3 hearts', catchCow(3).given.length, 0);
  var full = catchCow(4).given[0];
  same('crystal: plushie keeps its quality', global.getQualityLevel(full), 2);
  check('crystal: animal data: ' + full.customData, full.customData.getCompound('animal').getString('name') === "Mimosa d'Água" && full.customData.getCompound('animal').getBoolean('bff') && !full.customData.getCompound('animal').contains('clockwork'));
  var b = place(DUCK, full, {}, PLUSH0);
  b.be.reload();
  var drop = breakBlock(b)[0];
  same('plushie with animal: broken and equal to the first item', Probe.tag(drop.customData), Probe.tag(full.customData));
  same('plushie with animal: same quality', global.getQualityLevel(drop), 2);
  var tip = tooltip('pipinha:plushie', drop);
  check('plushie with animal: tooltip: ' + tip, tip.indexOf("Mimosa d'Água") > 0 && tip.indexOf('entity.minecraft.cow') > 0);
  same('plushie with animal: left click of the wand', (function () { POPPED = []; fire('leftClicked', DUCK, { block: b, player: makePlayer('society:plushie_wand'), level: level, server: server }); return POPPED[0].customData.contains('animal') + ' ' + b.id; })(), 'true minecraft:air');
  b = place(DUCK, full, {}, PLUSH0);
  SPAWNED = [];
  POPPED = [];
  var wand = makePlayer('society:plushie_wand');
  H['rightClicked ' + DUCK].forEach(function (fn) { try { fn(click(b, wand)); } catch (e) { if (String(e).indexOf('executePlushie') < 0) throw e; } });
  same('wand: animal back', SPAWNED[0].type + ' ' + SPAWNED[0].customName + ' ' + SPAWNED[0].nbt.getString('Variant') + ' ' + SPAWNED[0].persistentData.getInt('ageLastMilked') + ' ' + SPAWNED[0].persistentData.getBoolean('bff'), "minecraft:cow Mimosa d'Água blue 12 true");
  same('wand: plushie without the animal', POPPED[0].customData.contains('animal') + ' ' + POPPED[0].customData.getInt('affection') + ' ' + global.getQualityLevel(POPPED[0]), 'false 4 2');
  var frog = makeBlock('whimsy_deco:sunlit_singing_frog', {}, { type: 3, quest_id: 1, affection: 2, quality: 1 });
  var f = breakBlock(frog)[0];
  same('singing frog: data', f.id + ' ' + f.customData.getInt('type') + ' ' + f.customData.getInt('affection') + ' ' + global.getQualityLevel(f), 'whimsy_deco:adv_singing_frog_plushie 3 2 1');
});

attempt('plushie debug', function () {
  var p = makePlayer('minecraft:stick');
  fire('entity', 'etcetera:wrench', { target: { type: 'minecraft:cow' }, player: p });
  same('debug wrench: one plushie per trait', p.given.length + ' ' + p.given[14].customData.getInt('type') + ' ' + global.getQualityLevel(p.given[14]), '15 14 3');
});

attempt('endless entrana', function () {
  ROLL = 0.005;
  var p = makePlayer('society:tubasmoke_stick');
  function smoke(stack) { p.given = []; fire('itemRight', 'society:tubasmoke_stick', { server: server, player: p, item: stack, hand: 'MAIN_HAND', level: level }); return p.given; }
  var first = smoke(Item.of('2x society:tubasmoke_stick'))[0];
  same('entrana: edition 1', first.customData.getInt('edition'), 1);
  check('entrana: name is a component: ' + Probe.name(first), Probe.name(first).indexOf('translation{') === 0);
  ROLL = 0.5;
  same('entrana: next edition', smoke(Item.of('2x society:tubasmoke_stick[minecraft:custom_data={edition:1}]')).map(function (s) { return s.customData.getInt('edition'); }).join(), '2');
});

attempt('longwing eggs', function () {
  ROLL = 0.5;
  var a = level.createEntity('longwings:butterfly');
  var b = level.createEntity('longwings:butterfly');
  a.nbt.merge({ Variant: 'monarch', size: 1.1 });
  b.nbt.merge({ Variant: 'glasswing', size: 0.9 });
  a.x = a.y = a.z = 0;
  a.boundingBox = { inflate: nop };
  a.level = level;
  b['distanceToSqr(net.minecraft.world.entity.Entity)'] = function () { return 1; };
  level.getEntitiesWithin = function () { return [a, b]; };
  BlockPos.betweenClosed = function () { return [1, 2, 3, 4, 5, 6, 7, 8]; };
  var oldGet = level.getBlock;
  level.getBlock = function (n) { return { id: 'flower' + n, hasTag: function () { return true; } }; };
  ROLL = 0.2;
  SPAWNED = [];
  global.handleLongwings(a, 'society:butterfly_amber');
  level.getBlock = oldGet;
  var eggs = SPAWNED[1].item;
  same('eggs: item', eggs.id + ' ' + Probe.tag(eggs.customData.get('parent')) + Probe.tag(eggs.customData.get('coparent')), 'society:caterpillar_eggs "monarch""glasswing"');
  check('eggs: tooltip: ' + tooltip('pipinha:caterpillar_eggs', eggs), tooltip('pipinha:caterpillar_eggs', eggs).indexOf('item.longwings.' + eggs.customData.getString('child')) > 0);
  SPAWNED = [];
  var child = eggs.customData.getString('child');
  global.handleCaterpillarBox({ level: level, block: { x: 0, y: 0, z: 0 }, inventory: { getSlots: function () { return 1; }, isEmpty: function () { return false; }, getStackInSlot: function () { return eggs; } } });
  same('eggs: longwing born', SPAWNED[0].nbt.getString('Variant') + ' ' + (SPAWNED[0].nbt.getFloat('size') > 0.2) + ' ' + eggs.count, child + ' true 0');
});

attempt('terrasteel', function () {
  var tool = Probe.enchanted(Item.of('botania:manasteel_pick[minecraft:custom_name=\'"Velha"\',minecraft:custom_data={SunlitWear:3},minecraft:max_damage=300,minecraft:max_stack_size=1]'), 'minecraft:efficiency', 4);
  var ev = { grid: { size: function () { return 2; }, getItem: function (i) { return i ? tool : Item.of('minecraft:stone'); } }, item: Item.of('botania:terrasteel_pick'), exit: nop };
  fire('recipe', 'society:terrasteel_upgrade', ev);
  same('terrasteel: keeps name, data, damage and enchantments', ev.item.id + ' ' + Probe.samePatch(ev.item, tool) + ' ' + ev.item.getEnchantmentLevel('minecraft:efficiency'), 'botania:terrasteel_pick true 4');
});

attempt('fishing rod', function () {
  ROLL = 0;
  var rod = Item.of('aquaculture:gold_fishing_rod');
  var p = { getHeldItem: function () { return rod; }, level: level, tell: nop };
  var ev = { getEntity: function () { return p; } };
  var fish = H['native net.neoforged.neoforge.event.entity.player.ItemFishedEvent'][0];
  fish(ev);
  fish(ev);
  same('fishing rod: lure goes up', rod.getEnchantmentLevel('minecraft:lure'), 2);
});

attempt('silk touch', function () {
  ['mining', 'mastery'].forEach(function (c) {
    var silk = Probe.enchanted(Item.of('minecraft:iron_pickaxe'), 'minecraft:silk_touch', 1);
    same('silk touch: no ore experience in ' + c, Probe.silkTouch('/w/' + c + '.json', silk) + ' ' + Probe.silkTouch('/w/' + c + '.json', Item.of('minecraft:iron_pickaxe')), 'true false');
  });
});

attempt('pond machines', function () {
  ROLL = 0.5;
  var b = makeBlock('society:fish_pond', PONDP, { type: 'aquaculture:minnow', quest_id: 0, population: 5, max_population: 5, non_native_fish: 0 });
  b.properties.put('mature', 'true');
  var machine = makeBlock('society:fish_pond_basket', { upgraded: true }, {});
  var got = [];
  global.getBlockEntityStages = function () { return { has: function () { return false; } }; };
  global.inventoryHasItems = global.useInventoryItems = function () { return 1; };
  global.inventoryBelowHasRoom = function () { return true; };
  global.checkSparkstoneRecyclers = function () { return true; };
  global.insertBelow = function (l, k, item) { got.push(Item.of(item).id); };
  level.getBlock = function (pos) { return pos === 'machine' ? machine : b; };
  machine.pos = 'machine';
  global.runFishPondBasket({ level: level, block: machine, inventory: {} }, 'pond', null);
  check('fish pond basket: roe and fish: ' + got.join(', ') + ', ' + pondState(b), got.indexOf('society:minnow_roe') >= 0 && got[got.length - 1] === 'aquaculture:minnow' && pondState(b) === 'aquaculture:minnow 4 5 0 0 false');
  b.properties.put('quest', 'true');
  var used = '';
  global.hasInventoryItems = function () { return true; };
  global.inventoryUseItems = function (inv, item, n) { used = n + 'x ' + item; };
  global.handleManagerQuestSubmission({ level: level, block: machine, inventory: {} }, 'pond', makePlayer(), 1);
  check('fish pond manager: delivers the item: ' + used + ', ' + pondState(b), used !== '' && pondState(b) === 'aquaculture:minnow 4 7 0 0 false');
});
