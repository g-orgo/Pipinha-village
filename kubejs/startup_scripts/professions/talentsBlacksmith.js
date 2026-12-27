console.info("[SOCIETY] talentsBlacksmith.js loaded");

// Blacksmith talent (crouch as you mine an ore and the metal comes out in ingots) and the blacksmith
// pairs (ores also yield something of the other trade). Applied by
// server_scripts/professions/talentsBlacksmith.js. ingotExtra: index = talent tier - 1.
global.BLACKSMITH_TALENT = {
  ingotExtra: [0, 0.15, 0.3],
};
global.BLACKSMITH_INGOTS = {
  "minecraft:raw_copper": "minecraft:copper_ingot",
  "minecraft:raw_iron": "minecraft:iron_ingot",
  "minecraft:raw_gold": "minecraft:gold_ingot",
  "create:raw_zinc": "create:zinc_ingot",
  "etcetera:raw_bismuth": "etcetera:bismuth_ingot",
  "oreganized:raw_lead": "oreganized:lead_ingot",
  "oreganized:raw_silver": "oreganized:silver_ingot",
};
// Second profession -> [item, count, chance].
global.BLACKSMITH_PAIRS = {
  farmer: ["minecraft:bone_meal", 2, 0.1],
  rancher: ["society:animal_feed", 1, 0.1],
  fisher: ["aquaculture:worm", 1, 0.1],
  winemaker: ["vinery:wine_bottle", 1, 0.1],
  cook: ["meadow:alpine_salt", 1, 0.1],
  scavenger: ["betterarcheology:artifact_shards", 1, 0.05],
};
