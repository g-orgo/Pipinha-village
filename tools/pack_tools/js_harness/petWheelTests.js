// Runs after petModeWheel.js, which replaces the isModePetOf stub: which pets take the wheel modes.
var TAGS = {};
global.checkEntityTag = function (t, tag) { return !!(t.tags && t.tags[tag]); };
function pet(owner, vanilla, tag) {
  var p = mob(!!owner, owner, vanilla);
  p.tags = {};
  if (tag) p.tags[tag] = true;
  p.isPassenger = p.isVehicle = function () { return false; };
  return p;
}
var WL = 'redomesticate:command_whitelist', EX = 'society:pet_mode_exclude', me = { uuid: 'p1' };
check('tamed lion takes the modes', global.isModePetOf(me, pet('p1', false, WL)));
check('wild lion does not', !global.isModePetOf(me, pet(null, false, WL)));
check("another player's lion does not", !global.isModePetOf(me, pet('p2', false, WL)));
check('tamed elephant (excluded click) takes the modes', global.isModePetOf(me, pet('p1', false, EX)));
check('and keeps its own click', global.keepsOwnClick(pet('p1', false, EX)));
check('wild elephant does not', !global.isModePetOf(me, pet(null, false, EX)));
check('orchestra musician (TamableAnimal, excluded) does not', !global.isModePetOf(me, pet('p1', true, EX)));
check('other TamableAnimal still does', global.isModePetOf(me, pet('p1', true, null)));
