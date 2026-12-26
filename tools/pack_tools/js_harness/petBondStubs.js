// Stubs for server_scripts/entities/petBond.js, on top of petOrdersStubs.js.
var XP_GIVEN = [], PERKS = 0, DAY = 3, GAME_TIME = 5000;
global.getDay = function () { return DAY; };
global.isPettableAnimal = global.isSocietyPet = function () { return true; };
global.applyAffectionPerks = function () { PERKS++; };
global.giveExperience = function (server, player, tree, xp) { XP_GIVEN.push(tree + ':' + xp); };
LEVEL.getLevelData = function () { return { getGameTime: function () { return GAME_TIME; } }; };
LEVEL.spawnParticles = function () {};
ME.x = 0; ME.z = 0; ME.yaw = 0; ME.vehicle = null;
ME.isAlive = function () { return true; };
ME.getYRot = function () { return ME.yaw; };
ME.getVehicle = function () { return ME.vehicle; };
function bondAnimal(id, name, owner, affection) {
  var pet = animal(id, name, owner, 0, false, false), data = { affection: affection };
  pet.persistentData = {
    getInt: function (k) { return data[k] || 0; },
    putInt: function (k, v) { data[k] = v; },
  };
  return pet;
}
// A horse: Redomesticate does not know its owner, only vanilla does.
CLASSES['net.minecraft.world.entity.OwnableEntity'] = Horse;
function bondHorse(id, name, owner, affection) {
  var pet = bondAnimal(id, name, owner, affection), horse = new Horse();
  Object.keys(pet).forEach(function (k) { horse[k] = pet[k]; });
  horse.owner = null;
  horse.getOwnerUUID = function () { return owner; };
  WORLD[WORLD.length - 1] = horse;
  return horse;
}
function order(pet, action, target) {
  var data = { action: action, uuid: pet.uuid, target: target || 0 };
  RECEIVE({ player: ME, data: { getString: function (k) { return data[k]; }, getInt: function (k) { return data[k]; } } });
}
function affectionOf(pet) { return pet.persistentData.getInt('affection'); }
// Ten seconds per sample: walk moves the player, look only turns the head.
function samples(count, walk, look) {
  for (var i = 0; i < count; i++) {
    if (walk) ME.x += 5;
    if (look) ME.yaw += 10;
    TICKS.forEach(function (fn) { fn({ server: { tickCount: 200, players: [ME] } }); });
  }
}
function takeXp() { var given = XP_GIVEN.join(','); XP_GIVEN = []; return given; }
