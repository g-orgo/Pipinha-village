console.info("[SOCIETY] talentsFarmer.js loaded");

// Farmer talent (area sowing) and the farmer pairs. Index = talent tier - 1.
// Area harvesting with a hoe belongs to everybody (Quark + Sunrise).
global.FARMER_TALENT = {
  sowRadius: [1, 1, 2],
  sowMoist: [false, true, true],
  sowAheadChance: [0, 0, 0.25],
  feedChance: 0.25,
  wormChance: 0.2,
  grapeRadius: 2,
  cookQualityChance: 0.15,
};
