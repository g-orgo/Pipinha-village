console.info("[SOCIETY] petAuras.js loaded");

// Effect that a tamed animal gives to its owner from 5 hearts on (table and numbers in
// startup_scripts/petTraits.js). Any mode of the pet wheel counts; only the distance matters.
(function () {
  const TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
  const OWNABLE = Java.loadClass("net.minecraft.world.entity.OwnableEntity");
  const INTERVAL_TICKS = 100;
  // Over 200 ticks left at every refresh, or night vision would flicker.
  const DURATION_TICKS = 400;
  const MAX_RADIUS = 18;
  let errorLogged = false;

  const ownerOf = (animal) => {
    let owner = TAMEABLE_UTILS.getOwnerUUIDOf(animal);
    if (owner == null && animal instanceof OWNABLE) owner = animal.getOwnerUUID();
    return String(owner);
  };

  const applyAuras = (player) => {
    if (!player.isAlive() || player.isSpectator()) return;
    // Effect -> best amplifier among the animals around.
    let best = {};
    player.level.getEntitiesWithin(player.boundingBox.inflate(MAX_RADIUS)).forEach((animal) => {
      let aura = null;
      if (!animal.isLiving() || animal.isPlayer() || !animal.isAlive()) return;
      aura = global.petTraits.auraOf(animal);
      if (!aura || ownerOf(animal) !== String(player.uuid)) return;
      if (animal["distanceTo(net.minecraft.world.entity.Entity)"](player) > aura.radius) return;
      if (best[aura.effect] === undefined || best[aura.effect] < aura.amplifier) best[aura.effect] = aura.amplifier;
    });
    Object.keys(best).forEach((effect) => {
      player.potionEffects.add(effect, DURATION_TICKS, best[effect], true, false);
    });
  };

  ServerEvents.tick((e) => {
    if (Number(e.server.tickCount) % INTERVAL_TICKS !== 0) return;
    e.server.players.forEach((player) => {
      try {
        applyAuras(player);
      } catch (err) {
        if (errorLogged) return;
        errorLogged = true;
        console.error(`[petAuras] failed: ${err}`);
      }
    });
  });
})();
