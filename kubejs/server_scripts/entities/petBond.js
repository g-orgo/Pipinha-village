console.info("[SOCIETY] petBond.js loaded");

// Living with your own animals gives husbandry experience and affection, on top of the daily petting:
// - every minute spent near them, with them following you, or riding one (the time adds up);
// - every order of the pet wheel (petModeWheel.js) and every right click after the daily petting
//   (startup_scripts/forgeEvents/petFirstInteraction.js), with a cooldown and a daily limit per animal.
// Only animals tamed by the player count. Standing still without even looking around does not count.
(function () {
  const DEBUG = true;
  const TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
  const OWNABLE = Java.loadClass("net.minecraft.world.entity.OwnableEntity");
  const SAMPLE_TICKS = 200;
  // 6 samples of 10 seconds: one minute of company per reward.
  const SAMPLES_PER_REWARD = 6;
  const NEAR_RANGE = 8;
  const FOLLOW_RANGE = 16;
  const MODE_FOLLOW = 2;
  const XP = { near: 2, follow: 3, ride: 5, act: 3 };
  const AFFECTION = { follow: 3, ride: 5, act: 3 };
  // Per animal and day: the same as one plain petting, so the daily petting still matters.
  const DAILY_AFFECTION = 30;
  const DAILY_ACTS = 5;
  const ACT_COOLDOWN_TICKS = 1200;
  // 10 hearts. The company never raises affection beyond it.
  const MAX_AFFECTION = 1000;
  // Player uuid -> last position and view, plus the samples of each kind of company.
  const states = {};
  let errorLogged = false;

  const logError = (where, err) => {
    if (errorLogged) return;
    errorLogged = true;
    console.error(`[petBond] ${where} failed: ${err}`);
  };

  // Redomesticate knows its own pets and every TamableAnimal; horses and their kin only have the vanilla owner.
  const ownerOf = (animal) => {
    let owner = TAMEABLE_UTILS.getOwnerUUIDOf(animal);
    if (owner == null && animal instanceof OWNABLE) owner = animal.getOwnerUUID();
    return String(owner);
  };

  const isOwnAnimal = (player, animal) =>
    animal.isAlive() && ownerOf(animal) === String(player.uuid) && global.isPettableAnimal(animal);

  // Clears the counters of the animal when the day changed.
  const refreshDay = (animal) => {
    let data = animal.persistentData;
    let day = Number(global.getDay(animal.level));
    if (Number(data.getInt("bondDay")) === day) return;
    data.putInt("bondDay", day);
    data.putInt("bondAffection", 0);
    data.putInt("bondActs", 0);
  };

  const addAffection = (player, animal, amount) => {
    let data = animal.persistentData;
    let affection = data.getInt("affection");
    let today = 0;
    let gain = 0;
    refreshDay(animal);
    today = data.getInt("bondAffection");
    gain = Math.min(amount, DAILY_AFFECTION - today, MAX_AFFECTION - affection);
    if (gain <= 0) return;
    data.putInt("affection", affection + gain);
    data.putInt("bondAffection", today + gain);
    animal.level.spawnParticles("minecraft:heart", true, animal.x, animal.y + 1.5, animal.z, 0, 0.1, 0, 1, 0.01);
    // A new heart may change the attribute perks of the animal, as in global.handleHusbandryBase.
    if (Math.floor((affection + gain) / 100) > Math.floor(affection / 100)) {
      global.applyAffectionPerks(animal, player, player.server);
    }
  };

  // An order or a right click. Never throws: a failure here must not block the action itself.
  const act = (player, animal, why) => {
    try {
      let data = animal.persistentData;
      let now = Number(animal.level.getLevelData().getGameTime());
      let ready = data.getInt("bondReady");
      if (!isOwnAnimal(player, animal)) return;
      refreshDay(animal);
      // The second test forgives a clock that went back.
      if (now < ready && ready - now <= ACT_COOLDOWN_TICKS) return;
      if (data.getInt("bondActs") >= DAILY_ACTS) return;
      data.putInt("bondReady", now + ACT_COOLDOWN_TICKS);
      data.putInt("bondActs", data.getInt("bondActs") + 1);
      addAffection(player, animal, AFFECTION.act);
      global.giveExperience(player.server, player, "husbandry", XP.act);
      if (DEBUG) console.info(`[petBond] ${why}: player=${player.username} animal=${animal.type} affection=${data.getInt("affection")}`);
    } catch (err) {
      logError(why, err);
    }
  };

  // Adds one sample; true when it completes a minute, which also pays the experience.
  const countSample = (player, state, kind) => {
    state[kind]++;
    if (state[kind] < SAMPLES_PER_REWARD) return false;
    state[kind] = 0;
    global.giveExperience(player.server, player, "husbandry", XP[kind]);
    if (DEBUG) console.info(`[petBond] ${kind}: player=${player.username}`);
    return true;
  };

  const samplePlayer = (player) => {
    let key = String(player.uuid);
    let state = states[key];
    let x = Number(player.x);
    let z = Number(player.z);
    let yaw = Number(player.getYRot());
    let mount = player.getVehicle();
    let moved = false;
    let near = false;
    let followers = [];
    if (!state) {
      states[key] = { x: x, z: z, yaw: yaw, near: 0, follow: 0, ride: 0 };
      return;
    }
    moved = Math.abs(x - state.x) + Math.abs(z - state.z) >= 1;
    if (!moved && yaw === state.yaw) return;
    state.x = x;
    state.z = z;
    state.yaw = yaw;
    if (!player.isAlive() || player.isSpectator()) return;
    if (moved && mount && isOwnAnimal(player, mount) && countSample(player, state, "ride")) {
      addAffection(player, mount, AFFECTION.ride);
    }
    player.level.getEntitiesWithin(player.boundingBox.inflate(FOLLOW_RANGE)).forEach((animal) => {
      if (!isOwnAnimal(player, animal) || (mount && String(animal.uuid) === String(mount.uuid))) return;
      if (animal["distanceTo(net.minecraft.world.entity.Entity)"](player) <= NEAR_RANGE) near = true;
      if (global.isModePetOf(player, animal) && global.runtime.petModeOf(animal) === MODE_FOLLOW) followers.push(animal);
    });
    if (near) countSample(player, state, "near");
    if (moved && followers.length > 0 && countSample(player, state, "follow")) {
      followers.forEach((pet) => addAffection(player, pet, AFFECTION.follow));
    }
  };

  // Server scripts may not write to global itself: the script would stop here.
  global.runtime.petBond = { act: act };

  ServerEvents.tick((e) => {
    if (Number(e.server.tickCount) % SAMPLE_TICKS !== 0) return;
    e.server.players.forEach((player) => {
      try {
        samplePlayer(player);
      } catch (err) {
        logError("company", err);
      }
    });
  });
})();
