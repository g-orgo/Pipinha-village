// priority: -10
console.info("[SOCIETY] talentsFarmer.js (server) loaded");

// Farmer talent: planting a seed also sows the farmland around it, one seed per
// block. Pairs: rancher (feed when harvesting), fisher (worm when tilling),
// winemaker (picks the grape bushes around) and cook (better crops).
// Neighbours go through gameMode.useItemOn, so seasons, claims and mod rules
// apply to each block; farmerTalentBusy keeps those clicks from starting again.
const $FarmerBlockItem = Java.loadClass("net.minecraft.world.item.BlockItem");
const $FarmerCropBlock = Java.loadClass("net.minecraft.world.level.block.CropBlock");
const $FarmerHitResult = Java.loadClass("net.minecraft.world.phys.BlockHitResult");
const $FarmerVec3 = Java.loadClass("net.minecraft.world.phys.Vec3");
const $FarmerDirection = Java.loadClass("net.minecraft.core.Direction");
const $FarmerHand = Java.loadClass("net.minecraft.world.InteractionHand");
const $FarmerDew = Java.loadClass("cool.bot.botslib.util.Util");
const $FarmerUltimine = Java.loadClass("dev.ftb.mods.ftbultimine.FTBUltimine");
const $FarmerLootParams = Java.loadClass("net.minecraft.world.level.storage.loot.parameters.LootContextParams");
const FARMER_GRAPE_BUSH = /^(nether)?vinery:[a-z]+_grape_bush(_[a-z]+)?$/;
const farmerTalentBusy = {};

const farmerPart = (label, fn) => {
  try {
    fn();
  } catch (err) {
    console.error(`[professions] farmer ${label} failed: ${err}`);
  }
};

const farmerUse = (player, level, pos) => {
  let hit = new $FarmerHitResult(
    new $FarmerVec3(pos.x + 0.5, pos.y + 1, pos.z + 0.5), $FarmerDirection.UP, pos, false
  );
  player.gameMode.useItemOn(player, level, player.getMainHandItem(), $FarmerHand.MAIN_HAND, hit);
};

// Runs fn(pos) for every block around center, center excluded, with the busy flag on.
const farmerAround = (player, center, radius, height, fn) => {
  let key = String(player.uuid);
  let dx, dy, dz;
  farmerTalentBusy[key] = true;
  try {
    for (dy = -height; dy <= height; dy++) {
      for (dx = -radius; dx <= radius; dx++) {
        for (dz = -radius; dz <= radius; dz++) {
          if (dx !== 0 || dy !== 0 || dz !== 0) fn(center.offset(dx, dy, dz));
        }
      }
    }
  } finally {
    delete farmerTalentBusy[key];
  }
};

const farmerIsMature = (level, pos) => {
  let state = level.getBlockState(pos);
  return state.block instanceof $FarmerCropBlock && state.block.isMaxAge(state);
};

// Moist soil (tier 2) and a head start (tier 3) on a block sown by the talent.
const farmerImprove = (level, soil, tier) => {
  let talent = global.FARMER_TALENT;
  let crop, props;
  if (talent.sowMoist[tier - 1] && $FarmerDew.isDryWaterable(level, soil)) $FarmerDew.setMoist(level, soil);
  if (Math.random() >= talent.sowAheadChance[tier - 1]) return;
  crop = level.getBlock(soil.above());
  props = crop.getProperties();
  if (String(props.age) !== "0") return;
  props.age = "1";
  crop.set(crop.id, props);
};

const farmerSow = (player, level, center, seedId, tier) => {
  let sown = 0;
  // Whatever the click really planted is the crop expected on the other blocks.
  let cropId = String(level.getBlock(center.above()).id);
  if (!(level.getBlockState(center.above()).block instanceof $FarmerCropBlock)) return;
  farmerImprove(level, center, tier);
  farmerAround(player, center, global.FARMER_TALENT.sowRadius[tier - 1], 0, (soil) => {
    let held = player.getMainHandItem();
    if (held.isEmpty() || String(held.id) !== seedId) return;
    if (!level.getBlock(soil).hasTag("dewdrop:waterable")) return;
    if (!level.getBlockState(soil.above()).isAir()) return;
    farmerUse(player, level, soil);
    if (String(level.getBlock(soil.above()).id) !== cropId) return;
    farmerImprove(level, soil, tier);
    sown++;
  });
  if (sown > 0) console.info(`[professions] farmer sowed ${sown} ${seedId} tier ${tier}: ${player.username}`);
};

BlockEvents.rightClicked((e) => {
  let { player, level, server, block, item, hand } = e;
  if (hand != "MAIN_HAND" || !player || player.isFake() || farmerTalentBusy[String(player.uuid)]) return;
  let tier = global.talentTier(player, "farmer");
  if (tier === 0) return;
  farmerPart("click", () => {
    let pos = block.pos.immutable();
    let blockId = String(block.id);
    let talent = global.FARMER_TALENT;
    let seedItem = item.item;
    let seedId = String(item.id);
    let oldAge;

    if (block.hasTag("dewdrop:waterable") && seedItem instanceof $FarmerBlockItem) {
      if (!(seedItem.getBlock() instanceof $FarmerCropBlock) || player.isCrouching()) return;
      if (!level.getBlockState(pos.above()).isAir()) return;
      if ($FarmerUltimine.getInstance().getOrCreatePlayerData(player).isPressed()) return;
      server.scheduleInTicks(1, () => farmerPart("sowing", () => farmerSow(player, level, pos, seedId, tier)));
      return;
    }
    if (item.hasTag("minecraft:hoes") && block.hasTag("minecraft:dirt") && global.hasProfessionCombo(player, "farmer", "fisher")) {
      server.scheduleInTicks(1, () => farmerPart("worm", () => {
        if (!level.getBlock(pos).hasTag("dewdrop:waterable") || Math.random() >= talent.wormChance) return;
        level.getBlock(pos).popItemFromFace(Item.of("aquaculture:worm"), "up");
      }));
      return;
    }
    if (farmerIsMature(level, pos) && global.hasProfessionCombo(player, "farmer", "rancher")) {
      server.scheduleInTicks(2, () => farmerPart("feed", () => {
        if (farmerIsMature(level, pos) || Math.random() >= talent.feedChance) return;
        level.getBlock(pos).popItemFromFace(Item.of("society:animal_feed"), "up");
      }));
      return;
    }
    if (FARMER_GRAPE_BUSH.test(blockId) && global.hasProfessionCombo(player, "farmer", "winemaker")) {
      oldAge = Number(block.getProperties().get("age"));
      server.scheduleInTicks(2, () => farmerPart("grapes", () => {
        let picked = level.getBlock(pos);
        if (String(picked.id) !== blockId || !(Number(picked.getProperties().get("age")) < oldAge)) return;
        farmerAround(player, pos, talent.grapeRadius, 1, (near) => {
          let bush = level.getBlock(near);
          if (String(bush.id) === blockId && Number(bush.getProperties().get("age")) >= oldAge) farmerUse(player, level, near);
        });
      }));
    }
  });
});

LootJS.modifiers((e) => {
  e.addBlockModifier(global.cropList).customAction((context, loot) => farmerPart("quality", () => {
    let player = context.getParamOrNull($FarmerLootParams.THIS_ENTITY);
    let state = context.getParamOrNull($FarmerLootParams.BLOCK_STATE);
    if (!player || !player.isPlayer() || player.isFake()) return;
    if (!global.hasProfessionCombo(player, "farmer", "cook")) return;
    if (!state || !(state.block instanceof $FarmerCropBlock) || !state.block.isMaxAge(state)) return;
    if (Math.random() >= global.FARMER_TALENT.cookQualityChance) return;
    loot.modifyItems((item) => {
      if (!String(item.id).includes("seed")) global.bumpQuality(item);
      return item;
    });
  }));
});
