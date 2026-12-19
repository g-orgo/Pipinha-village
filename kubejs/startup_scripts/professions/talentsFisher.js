console.info("[SOCIETY] talentsFisher.js loaded");

// Fisher talent numbers. Index = talentTier (1 to 3); tier 0 means no profession.
// barSize: pixels added to stardew_fishing:bar_size (default 36).
// lineStrength: added to stardew_fishing:line_strength (default 1.0, so 0.05 is +5%).
// pairTreasure: added to stardew_fishing:treasure_chance_bonus with fisher + winemaker.
global.FISHER_TALENT = {
  barSize: [0, 4, 8, 12],
  lineStrength: [0, 0.05, 0.1, 0.15],
  pairTreasure: 0.05,
};

// Fisher + cook: sneaking when the catch comes in turns each fish with a fillet amount into
// raw fillets, keeping the quality. Runs on the drops that the fishing handler already holds.
global.FISHER_FILLET_ITEM = "aquaculture:fish_fillet_raw";

global.fisherFilletDrops = (e) => {
  let player = e.getEntity();
  let drops = e.getDrops();
  let fishData = null;
  let changed = 0;
  let i = 0;
  let drop = null;
  let item = null;
  let perFish = 0;
  let stack = null;
  if (!player || player.isFake() || !player.isCrouching()) return 0;
  if (!global.hasProfessionCombo(player, "fisher", "cook")) return 0;
  fishData = Java.loadClass("com.teammetallurgy.aquaculture.api.AquacultureAPI").FISH_DATA;
  for (i = 0; i < drops.size(); i++) {
    drop = drops.get(i);
    if (!drop.hasTag("minecraft:fishes")) continue;
    item = drop.getItem();
    if (!fishData.hasFilletAmount(item)) continue;
    perFish = fishData["getFilletAmount(net.minecraft.world.item.Item)"](item);
    if (perFish <= 0) continue;
    stack = Item.of(global.FISHER_FILLET_ITEM, perFish * drop.count);
    global.setQualityLevel(stack, global.getQualityLevel(drop));
    drops.set(i, stack);
    changed++;
  }
  if (changed > 0) console.info(`[professions] fisher fillets: ${changed} fish cut`);
  return changed;
};

// Runs after the original global.handleExtraFishing (fishingSkills.js, loaded earlier because
// "forgeEvents" sorts before "professions"), which is redefined on every startup reload.
const fisherPreviousFishing = global.handleExtraFishing;
global.handleExtraFishing = (e) => {
  fisherPreviousFishing(e);
  try {
    global.fisherFilletDrops(e);
  } catch (err) {
    console.error(`[professions] fisher fillets failed: ${err}`);
  }
};
