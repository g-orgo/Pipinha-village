// Server side of the pet mode wheel (see startup_scripts/forgeEvents/petModeWheel.js).
// Redomesticate commands: 0 wander, 1 sit, 2 follow. Other TamableAnimals only toggle sit.
// Follow mode keeps the pet close: see the PlayerEvents.tick below.
(function () {
  const PET_MODE_CHANNEL = "society.pet_mode_wheel";
  // The client picks at 5 blocks from the eyes; entity-to-entity distance can be a bit more.
  const PET_MODE_RANGE = 6;
  const PET_MODE_COMMANDS = 3;
  const PET_MODE_WHITELIST = "redomesticate:command_whitelist";
  const PET_MODE_LANG = ["society.pet_mode.wander", "society.pet_mode.sit", "society.pet_mode.follow"];
  const PET_MODE_COMPONENT = Java.loadClass("net.minecraft.network.chat.Component");
  const PET_MODE_TAMABLE = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
  const PET_MODE_FOX = Java.loadClass("net.minecraft.world.entity.animal.Fox");
  const PET_FOLLOW_INTERVAL = 10;
  const PET_FOLLOW_START = 5;
  const PET_FOLLOW_SCAN = 16;
  const PET_FOLLOW_SPEED = 1.0;
  let followErrorLogged = false;

  const modeOf = (pet) => {
    if (global.checkEntityTag(pet, PET_MODE_WHITELIST)) return Number(pet["redomesticate$getCommand"]());
    return pet.isOrderedToSit() ? 1 : 2;
  };

  // Same as Redomesticate's ICommandableMob.playerSetCommand: the command, then the sit state,
  // so a pet leaving "sit" stands up instead of keeping the sitting pose.
  const applyMode = (pet, mode) => {
    let sit = mode === 1;
    if (global.checkEntityTag(pet, PET_MODE_WHITELIST)) pet["redomesticate$setCommand"](mode);
    if (pet instanceof PET_MODE_TAMABLE) {
      pet.setOrderedToSit(sit);
      pet.setInSittingPose(sit);
    } else if (pet instanceof PET_MODE_FOX) {
      pet.setSitting(sit);
    }
    pet.getNavigation().stop();
  };

  // Vanilla FollowOwnerGoal only starts beyond 10 blocks, so a "follow" pet nearby looks like it
  // is wandering. Every PET_FOLLOW_INTERVAL ticks, follow-mode pets farther than PET_FOLLOW_START
  // blocks walk back to the owner (teleport beyond 12 blocks stays with the mod). Only Redomesticate
  // command pets: other mods' pets may have their own modes that "not sitting" does not describe.
  PlayerEvents.tick((e) => {
    let player = e.player;
    let pets = null;
    if (!player || player.isFake() || player.isSpectator() || global.playerTicks(player) % PET_FOLLOW_INTERVAL != 0) return;
    try {
      pets = player.level.getEntitiesWithin(player.boundingBox.inflate(PET_FOLLOW_SCAN));
      pets.forEach((pet) => {
        let dist = 0;
        if (pet === player || !global.checkEntityTag(pet, PET_MODE_WHITELIST) || !global.isModePetOf(player, pet) || modeOf(pet) !== 2) return;
        if (pet.getTarget() || pet.isLeashed()) return;
        dist = pet["distanceTo(net.minecraft.world.entity.Entity)"](player);
        if (dist > PET_FOLLOW_START && dist < PET_FOLLOW_SCAN) pet.getNavigation()["moveTo(net.minecraft.world.entity.Entity,double)"](player, PET_FOLLOW_SPEED);
      });
    } catch (err) {
      if (!followErrorLogged) {
        followErrorLogged = true;
        console.error(`[SOCIETY] pet follow failed: ${err}`);
      }
    }
  });

  NetworkEvents.dataReceived(PET_MODE_CHANNEL, (e) => {
    const player = e.player;
    if (!player || player.isFake()) return;
    const uuid = String(e.data.getString("uuid"));
    const step = String(e.data.getString("dir")) === "up" ? 1 : -1;
    const box = player.boundingBox.inflate(PET_MODE_RANGE);
    const pets = player.level.getEntitiesWithin(box);
    let pet = null;
    pets.forEach((candidate) => {
      if (!pet && String(candidate.uuid) === uuid) pet = candidate;
    });
    if (!pet || !global.isModePetOf(player, pet) || pet["distanceTo(net.minecraft.world.entity.Entity)"](player) > PET_MODE_RANGE) return;
    // Non-command pets have no wander state: they only toggle between sit (1) and follow (2).
    const next = global.checkEntityTag(pet, PET_MODE_WHITELIST)
      ? (((modeOf(pet) + step) % PET_MODE_COMMANDS) + PET_MODE_COMMANDS) % PET_MODE_COMMANDS
      : (pet.isOrderedToSit() ? 2 : 1);
    applyMode(pet, next);
    player.displayClientMessage(PET_MODE_COMPONENT.translatable(PET_MODE_LANG[next]), true);
  });
})();
