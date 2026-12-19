// priority: -20
console.info("[SOCIETY] signatureLoot.js loaded");

// Farmer signature on crops with quality. Runs after farmingLoot.js,
// professionLoot.js and talentsFarmer.js, which decide the quality.
const $SignLootParams = Java.loadClass("net.minecraft.world.level.storage.loot.parameters.LootContextParams");

LootJS.modifiers((e) => {
  e.addBlockModifier(global.cropList).customAction((context, loot) => {
    let player;
    try {
      player = context.getParamOrNull($SignLootParams.THIS_ENTITY);
      if (!player || !player.isPlayer() || global.talentTier(player, "farmer") === 0) return;
      loot.modifyItems((item) => {
        if (!String(item.id).includes("seed") && global.getQualityLevel(item) >= 1) global.signProduct(player, "farmer", item);
        return item;
      });
    } catch (err) {
      console.error(`[professions] crop signature failed: ${err}`);
    }
  });
});
