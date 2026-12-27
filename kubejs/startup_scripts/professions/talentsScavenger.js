console.info("[SOCIETY] talentsScavenger.js loaded");

// Scavenger talent: crouching points to the nearest loot container the player has not opened yet
// (server_scripts/professions/talentsScavenger.js). hintRadius, in blocks: index = talent tier - 1.
// scavengerLoot(player, menu, stacks): called by catador.js once per loot container, on its first opening.
//   Notes the finds of the trade (everybody, so signing the contract later loses nothing), signs them and
//   rolls the scavenger pairs.
global.SCAVENGER_TALENT = { hintRadius: [16, 24, 32] };
global.SCAVENGER_PAIR_CHANCE = 0.25;
// Second profession -> [item, count].
global.SCAVENGER_PAIRS = {
  farmer: ["minecraft:bone_meal", 8],
  rancher: ["society:animal_feed", 8],
  fisher: ["aquaculture:worm", 4],
  winemaker: ["vinery:wine_bottle", 4],
  cook: ["meadow:alpine_salt", 4],
};
const SCAVENGER_FINDS_KEY = "pipinhaScavengerFinds"; // read by bountyMade (bountyObjectives.js)

global.scavengerLoot = (player, menu, stacks) => {
  let goods = global.bountyPoolItems("scavenger_objs");
  let finds = player.persistentData.getCompound(SCAVENGER_FINDS_KEY);
  let signed = 0;
  stacks.forEach((stack) => {
    let id = String(stack.id);
    if (goods.indexOf(id) < 0) return;
    finds.putBoolean(id, true);
    if (global.signProduct(player, "scavenger", stack)) signed++;
  });
  player.persistentData.put(SCAVENGER_FINDS_KEY, finds);
  if (signed > 0) menu.broadcastChanges();
  Object.keys(global.SCAVENGER_PAIRS).forEach((id) => {
    let gift = global.SCAVENGER_PAIRS[id];
    if (!global.hasProfessionCombo(player, "scavenger", id) || Math.random() >= global.SCAVENGER_PAIR_CHANCE) return;
    player.give(Item.of(gift[0], gift[1]));
  });
};
