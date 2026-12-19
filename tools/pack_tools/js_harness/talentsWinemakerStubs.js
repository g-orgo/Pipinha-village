// Stubs for the winemaker harness (run_talents_winemaker.sh). The handlers are the real cut sections.
const artMachineProgTime = 20;
const artMachineTickRate = 200;
global.setBlockEntityData = function () {};
global.talentTier = function (player, id) { return id === 'winemaker' ? player.tier : 0; };
global.vinicultureMachines = ['society:wine_keg', 'society:aging_cask', 'society:ancient_cask'];
global.getQualityLevel = function () { return 0; };
// Plain JS NBT: nbtNum and nbtStr read numbers and strings directly.
function makeNbt(stage, recipe, tier) {
  return {
    data: { stage: stage, recipe: recipe, vintnerTier: tier },
    merge: function (o) { mergeInto(this, o); },
  };
}
function mergeInto(target, src) {
  Object.keys(src).forEach(function (k) {
    if (src[k] && typeof src[k] === 'object' && !Array.isArray(src[k])) {
      if (!target[k]) target[k] = {};
      mergeInto(target[k], src[k]);
    } else {
      target[k] = src[k];
    }
  });
}
function makeBlock(id, stage, tier, upgraded) {
  var nbt = makeNbt(stage, 'society:wine', tier);
  var props = { working: 'true', mature: 'false', upgraded: upgraded ? 'true' : 'false' };
  var block = {
    id: id, pos: { x: 0, y: 0, z: 0 }, x: 0, y: 0, z: 0, nbt: nbt, props: props,
    getEntityData: function () { return this.nbt; },
    getProperties: function () { props.get = getter; return props; },
    set: function (bid, p) { this.props = p; },
  };
  function getter(k) { return { toLowerCase: function () { return String(props[k]); } }; }
  return block;
}
function makeLevel(block) {
  return { getDayTime: function () { return 100; }, getBlock: function () { return block; } };
}
var RND = 0;
Math.random = function () { return RND; };
// Runs one dawn tick and returns the block after it.
function dawn(block, time, halve) {
  var level = makeLevel(block);
  var recipes = { get: function () { return { time: time }; } };
  global.handleBETick({ level: level, block: block }, recipes, 4, halve, false);
  return block;
}
