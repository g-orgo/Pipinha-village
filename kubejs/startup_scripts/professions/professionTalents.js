console.info("[SOCIETY] professionTalents.js loaded");

// Shared core of the profession talents, titles and pair combos (global.*):
// talentTier(player, id): 0 without the profession, 1 once the contract is
//   signed, 2 with Specialty I and 3 with Specialty II of the profession's own
//   tree. Talents always work at tier 1; the tree only makes them stronger.
// professionTitleKey(player, id): translation key of the current title
//   (apprentice, professional, master), or null without the profession.
// hasProfessionCombo(player, a, b): true when the player follows both.
// Nothing here gates content: players without a profession keep every vanilla
// and pack mechanic exactly as it was.

global.PROFESSION_TITLES = ["apprentice", "professional", "master"];

global.talentTier = (player, id) => {
  if (!player || !player.stages || player.isFake()) return 0;
  if (!global.professions[id] || !global.hasProfession(player, id)) return 0;
  return 1 + global.specialtyTier(player, global.professions[id].tree);
};

global.professionTitleKey = (player, id) => {
  let tier = global.talentTier(player, id);
  return tier === 0 ? null : `society.profession.title.${global.PROFESSION_TITLES[tier - 1]}`;
};

global.hasProfessionCombo = (player, a, b) =>
  global.talentTier(player, a) > 0 && global.talentTier(player, b) > 0;

// Every pair of professions, in the order of global.professionIds. The effects
// live in the talents*.js files; texts in society.profession.combo.<a>_<b>.
global.PROFESSION_COMBOS = [
  ["farmer", "rancher"],
  ["farmer", "fisher"],
  ["farmer", "winemaker"],
  ["farmer", "cook"],
  ["rancher", "fisher"],
  ["rancher", "winemaker"],
  ["rancher", "cook"],
  ["fisher", "winemaker"],
  ["fisher", "cook"],
  ["winemaker", "cook"],
  ["farmer", "blacksmith"],
  ["rancher", "blacksmith"],
  ["fisher", "blacksmith"],
  ["winemaker", "blacksmith"],
  ["cook", "blacksmith"],
  ["farmer", "scavenger"],
  ["rancher", "scavenger"],
  ["fisher", "scavenger"],
  ["winemaker", "scavenger"],
  ["cook", "scavenger"],
  ["blacksmith", "scavenger"],
];
