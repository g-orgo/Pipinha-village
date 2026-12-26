console.info("[SOCIETY] petModeWheel.js loaded");

// Tamed pet behaviour modes are changed in the pet wheel: hold Shift and right click an owned pet
// (the client script is client_scripts/petWheel.js, the server side is
// server_scripts/entities/petModeWheel.js). Shift + mouse wheel scrolls the hotbar as usual. A quick
// Shift + right click still goes to Carry On (petFirstInteraction.js). The server checks ownership and
// distance again before it applies any mode.
const PET_MODE_TAMABLE = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
const PET_MODE_HORSE = Java.loadClass("net.minecraft.world.entity.animal.horse.AbstractHorse");
const PET_MODE_TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
const PET_MODE_WHITELIST = "redomesticate:command_whitelist";

// Mounts and musicians (pet guide "command_exclude"): their empty-hand click does something else
// (riding, taking back the instrument), so it is never touched (petFirstInteraction.js).
global.keepsOwnClick = (pet) => global.checkEntityTag(pet, "society:pet_mode_exclude");

// A pet that obeys the Redomesticate commands (wander, sit, follow): the whitelisted ones, plus the
// mounts tamed by Redomesticate itself (elephant, giraffe, pig, strider...), which get the same pet
// AI. Those stay out of the whitelist only because it also makes the mod take over their click.
global.isCommandPet = (pet) =>
  global.checkEntityTag(pet, PET_MODE_WHITELIST) ||
  (global.keepsOwnClick(pet) && !(pet instanceof PET_MODE_TAMABLE) && !(pet instanceof PET_MODE_HORSE) && !!PET_MODE_TAMEABLE_UTILS.isTamed(pet));

// A pet whose mode the owner can change: a command pet or any other TamableAnimal, except the
// musicians. Horses and their kin are excluded: they have no pet AI to obey the mode.
global.isModePet = (pet) => {
  if (!pet || pet instanceof PET_MODE_HORSE) return false;
  if (!global.isCommandPet(pet) && (!(pet instanceof PET_MODE_TAMABLE) || global.keepsOwnClick(pet))) return false;
  return !!PET_MODE_TAMEABLE_UTILS.isTamed(pet);
};

global.isModePetOf = (player, pet) => {
  if (!global.isModePet(pet) || pet.isPassenger() || pet.isVehicle()) return false;
  return String(PET_MODE_TAMEABLE_UTILS.getOwnerUUIDOf(pet)) === String(player.uuid);
};

// Mode snapshot of an owned pet: Redomesticate command (whitelisted pets) and vanilla sit.
global.petModeSnapshot = (pet) => ({
  command: global.isCommandPet(pet) ? Number(pet["redomesticate$getCommand"]()) : -1,
  sit: pet instanceof PET_MODE_TAMABLE ? !!pet.isOrderedToSit() : null,
});

// Puts back the mode a right click changed (petFirstInteraction.js), one tick after the click,
// and clears Redomesticate's "<pet> is ..." action bar line when it did.
global.petModeKeepAfterClick = (player, pet) => {
  let before = global.petModeSnapshot(pet);
  player.server.scheduleInTicks(1, () => {
    let after = null;
    let changed = false;
    try {
      if (!pet.isAlive()) return;
      after = global.petModeSnapshot(pet);
      if (before.command >= 0 && after.command !== before.command) {
        pet["redomesticate$setCommand"](before.command);
        changed = true;
      }
      if (before.sit !== null && (changed || after.sit !== before.sit)) {
        pet.setOrderedToSit(before.sit);
        pet.setInSittingPose(before.sit);
        changed = changed || after.sit !== before.sit;
      }
      if (changed) player.displayClientMessage(Text.empty(), true);
    } catch (err) {
      console.error(`[SOCIETY] petModeKeepAfterClick failed: ${err}`);
    }
  });
};
