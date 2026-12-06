// Server side of the pet mode wheel (see startup_scripts/forgeEvents/petModeWheel.js).
// Redomesticate commands: 0 wander, 1 sit, 2 follow. Other TamableAnimals only toggle sit.
(function () {
  const PET_MODE_CHANNEL = "society.pet_mode_wheel";
  // The client picks at 5 blocks from the eyes; entity-to-entity distance can be a bit more.
  const PET_MODE_RANGE = 6;
  const PET_MODE_COMMANDS = 3;
  const PET_MODE_WHITELIST = "redomesticate:command_whitelist";
  const PET_MODE_LANG = ["society.pet_mode.wander", "society.pet_mode.sit", "society.pet_mode.follow"];
  const PET_MODE_COMPONENT = Java.loadClass("net.minecraft.network.chat.Component");

  const modeOf = (pet) => {
    if (global.checkEntityTag(pet, PET_MODE_WHITELIST)) return Number(pet["redomesticate$getCommand"]());
    return pet.isOrderedToSit() ? 1 : 2;
  };

  const applyMode = (pet, mode) => {
    if (global.checkEntityTag(pet, PET_MODE_WHITELIST)) {
      pet["redomesticate$setCommand"](mode);
      return;
    }
    pet.setOrderedToSit(mode === 1);
  };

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
