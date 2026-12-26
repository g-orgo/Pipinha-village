// Server side of the pet wheel (client_scripts/petWheel.js, channel "society.pet_wheel").
// Redomesticate commands: 0 wander, 1 stay (sit), 2 follow. Other TamableAnimals only know sitting, so
// their wander is a mark read by the PetFollow class of pipinha_deerfix, which also makes every pet in
// follow mode walk back or teleport to its owner.
// The attack and whistle actions live in server_scripts/entities/petAssistOwner.js (global.runtime.petAssist).
(function () {
  const PET_WHEEL_CHANNEL = "society.pet_wheel";
  // The client picks at 15 blocks from the eyes; the server accepts a bit more for the pet's size.
  const PET_WHEEL_RANGE = 16;
  // The aim stays open while the pet is already away fighting: attack orders reach as far as its lock
  // (LOST_DISTANCE in petAssistOwner.js).
  const PET_ATTACK_RANGE = 64;
  const PET_MODE_LANG = ["society.pet_mode.wander", "society.pet_mode.sit", "society.pet_mode.follow"];
  const PET_MODE_COMPONENT = Java.loadClass("net.minecraft.network.chat.Component");
  const PET_MODE_TAMABLE = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
  const PET_MODE_FOX = Java.loadClass("net.minecraft.world.entity.animal.Fox");
  const PET_FOLLOW = Java.loadClass("com.pipinha.deerfix.PetFollow");
  const PET_MODE_WANDER = 0;
  const PET_MODE_STAY = 1;
  const PET_MODE_FOLLOW = 2;

  const modeOf = (pet) => {
    if (global.isCommandPet(pet)) return Number(pet["redomesticate$getCommand"]());
    if (pet.isOrderedToSit()) return PET_MODE_STAY;
    return PET_FOLLOW.isWandering(pet) ? PET_MODE_WANDER : PET_MODE_FOLLOW;
  };

  // Same as Redomesticate's ICommandableMob.playerSetCommand: the command, then the sit state,
  // so a pet leaving "sit" stands up instead of keeping the sitting pose.
  // Exported as global.runtime.petApplyMode (server scripts may not write to global itself): petAssistOwner.js uses it too (command, whistle).
  const applyMode = (pet, mode) => {
    let sit = mode === PET_MODE_STAY;
    if (global.isCommandPet(pet)) pet["redomesticate$setCommand"](mode);
    else PET_FOLLOW.setWandering(pet, mode === PET_MODE_WANDER);
    if (pet instanceof PET_MODE_TAMABLE) {
      pet.setOrderedToSit(sit);
      pet.setInSittingPose(sit);
    } else if (pet instanceof PET_MODE_FOX) {
      pet.setSitting(sit);
    }
    pet.getNavigation().stop();
  };
  global.runtime.petApplyMode = applyMode;
  // Read by petBond.js: only a pet in follow mode keeps the owner company on the move.
  global.runtime.petModeOf = modeOf;

  // Hearts shown in the wheel: the same rule as heartsOf in startup_scripts/forgeEvents/petMobScare.js.
  const heartsOf = (pet) => {
    let affection = pet.persistentData.getInt("affection");
    let hearts = Math.floor((affection > 1000 ? 1000 : affection) / 100);
    return hearts < 0 ? 0 : hearts;
  };

  // The owned pet with this UUID within range of the player, or null.
  const findPet = (player, uuid, range) => {
    let found = null;
    player.level.getEntitiesWithin(player.boundingBox.inflate(range)).forEach((candidate) => {
      if (!found && String(candidate.uuid) === uuid) found = candidate;
    });
    if (!found || !global.isModePetOf(player, found)) return null;
    if (found["distanceTo(net.minecraft.world.entity.Entity)"](player) > range) return null;
    return found;
  };

  const modeMessage = (player, mode) => {
    player.displayClientMessage(PET_MODE_COMPONENT.translatable(PET_MODE_LANG[mode]), true);
  };

  NetworkEvents.dataReceived(PET_WHEEL_CHANNEL, (e) => {
    const player = e.player;
    if (!player || player.isFake()) return;
    const action = String(e.data.getString("action"));
    const pet = findPet(player, String(e.data.getString("uuid")), action === "attack" ? PET_ATTACK_RANGE : PET_WHEEL_RANGE);
    let obeyed = true;
    if (!pet) return;
    if (action === "open") {
      // The wheel reads the state once.
      player.sendData(PET_WHEEL_CHANNEL, {
        uuid: String(pet.uuid),
        hearts: heartsOf(pet),
        mode: modeOf(pet),
      });
      obeyed = false;
    } else if (action === "follow") {
      global.runtime.petAssist.release(pet, "follow");
      applyMode(pet, PET_MODE_FOLLOW);
      modeMessage(player, PET_MODE_FOLLOW);
    } else if (action === "wander") {
      global.runtime.petAssist.release(pet, "wander");
      applyMode(pet, PET_MODE_WANDER);
      modeMessage(player, PET_MODE_WANDER);
    } else if (action === "stay") {
      applyMode(pet, PET_MODE_STAY);
      modeMessage(player, PET_MODE_STAY);
    } else if (action === "attack") {
      obeyed = global.runtime.petAssist.command(player, pet, Number(e.data.getInt("target"))) === true;
    } else if (action === "whistle") {
      global.runtime.petAssist.whistle(player, pet);
    } else {
      obeyed = false;
    }
    if (obeyed && global.runtime.petBond) global.runtime.petBond.act(player, pet, action);
  });
})();
