// priority: -30
console.info("[SOCIETY] talentsRancher.js loaded");

// Rancher talent: the daily petting of a farm animal reaches the same kind of
// animal around it and gives more affection. Index = talent tier - 1.
// Loads after zz_port_globals_misc.js, which defines the petting, and after
// signature.js, so the quality of the cook pair is decided before signing.
global.RANCHER_TALENT = {
  radius: [4, 6, 8],
  maxAnimals: [4, 8, 16],
  affectionBonus: [0.1, 0.2, 0.3],
  winemakerAffection: 5,
  wormChance: 0.2,
  cookQualityChance: 0.15,
};

// Adds the bonus over the affection gained since "before". Losses get nothing.
const rancherBonus = (player, target, before, tier) => {
  let data = target.persistentData;
  let now = data.getInt("affection");
  let bonus;
  if (now <= before) return;
  bonus = Math.ceil((now - before) * global.RANCHER_TALENT.affectionBonus[tier - 1]);
  if (global.hasProfessionCombo(player, "rancher", "winemaker")) bonus += global.RANCHER_TALENT.winemakerAffection;
  data.putInt("affection", now + bonus);
};

global.rancherAfterPetting = (player, target, level, server, before, tier) => {
  let talent = global.RANCHER_TALENT;
  let type = String(target.type);
  let petted = 0;
  rancherBonus(player, target, before, tier);
  if (global.hasProfessionCombo(player, "rancher", "fisher") && Math.random() < talent.wormChance) player.give("aquaculture:worm");
  level.getEntitiesWithin(target.boundingBox.inflate(talent.radius[tier - 1])).forEach((near) => {
    let old;
    if (petted >= talent.maxAnimals[tier - 1] || String(near.type) !== type || String(near.uuid) === String(target.uuid)) return;
    old = near.persistentData.getInt("affection");
    if (!global.petNeighbour(near, player, level, server)) return;
    rancherBonus(player, near, old, tier);
    petted++;
  });
  if (petted > 0) console.info(`[professions] rancher petted ${petted} more ${type} tier ${tier}: ${player.username}`);
};

const rancherPreviousHusbandry = global.handleHusbandryBase;
global.handleHusbandryBase = (hand, player, item, target, level, server) => {
  let tier = hand == "MAIN_HAND" ? global.talentTier(player, "rancher") : 0;
  let before, pettedDay;
  if (tier > 0 && global.checkEntityTag(target, "society:husbandry_animal")) {
    before = target.persistentData.getInt("affection");
    pettedDay = target.persistentData.getInt("ageLastPet");
  }
  rancherPreviousHusbandry(hand, player, item, target, level, server);
  if (before === undefined) return;
  // The petting itself runs one tick later.
  server.scheduleInTicks(2, () => {
    try {
      if (target.persistentData.getInt("ageLastPet") <= pettedDay) return;
      global.rancherAfterPetting(player, target, level, server, before, tier);
    } catch (err) {
      console.error(`[professions] rancher petting failed: ${err}`);
    }
  });
};

const rancherPreviousProduct = global.applySpecialtyHusbandry;
global.applySpecialtyHusbandry = (player, stack, canHaveQuality) => {
  try {
    if (canHaveQuality && global.hasProfessionCombo(player, "rancher", "cook") && Math.random() < global.RANCHER_TALENT.cookQualityChance) {
      global.bumpQuality(stack);
    }
  } catch (err) {
    console.error(`[professions] rancher quality failed: ${err}`);
  }
  return rancherPreviousProduct(player, stack, canHaveQuality);
};
