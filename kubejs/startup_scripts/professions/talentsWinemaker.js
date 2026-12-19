console.info("[SOCIETY] talentsWinemaker.js loaded");

// Winemaker talent: a wine machine loaded by a winemaker may age one extra stage at a dawn tick.
// The mark is data.vintnerTier (int 1..3, the tier of the player who started the batch) in the
// block entity. 0 or a missing field means no mark. Harvest and a new batch by someone else clear it.
// Players without the profession keep the machines exactly as before.
global.WINEMAKER_TALENT = { extraStageChance: [0.15, 0.25, 0.35] };

// Called by artisanInsert before the batch recipe is written. newBatch is true when the machine
// had no recipe yet. Auto insertions (no player) store nothing.
global.winemakerMarkInsert = (nbt, player, newBatch) => {
  let tier = 0;
  let marked = 0;
  try {
    if (player && !player.isFake()) tier = global.talentTier(player, "winemaker");
    if (tier > 0) {
      nbt.merge({ data: { vintnerTier: tier } });
      console.info(`[professions] winemaker mark tier=${tier}`);
    } else if (newBatch) {
      marked = global.nbtNum(nbt.data.vintnerTier);
      if (marked !== 0) nbt.merge({ data: { vintnerTier: 0 } });
    }
  } catch (err) {
    console.error(`[professions] winemaker insert failed: ${err}`);
  }
};

// Called by artisanHarvest before the block entity is saved. Only writes when a mark exists.
global.winemakerClearMark = (nbt) => {
  try {
    if (global.nbtNum(nbt.data.vintnerTier) !== 0) {
      nbt.merge({ data: { vintnerTier: 0 } });
      console.info("[professions] winemaker mark cleared by harvest");
    }
  } catch (err) {
    console.error(`[professions] winemaker clear failed: ${err}`);
  }
};

// Returns 1 when the dawn tick gives one extra stage, 0 otherwise. stage is the stored stage before
// this tick and matureCut the stage at which the machine is mature. The extra stage is never
// granted when it would go past matureCut.
global.winemakerExtraStage = (block, nbt, stage, matureCut) => {
  let tier = 0;
  let chance = 0;
  let extra = 0;
  try {
    if (!global.vinicultureMachines.includes(String(block.id))) return 0;
    tier = global.nbtNum(nbt.data.vintnerTier);
    if (tier < 1) return 0;
    chance = global.WINEMAKER_TALENT.extraStageChance[Math.min(tier, 3) - 1];
    if (stage + 2 > matureCut) return 0;
    if (Math.random() < chance) {
      extra = 1;
      console.info(`[professions] winemaker extra stage at ${block.id} tier=${tier}`);
    }
  } catch (err) {
    console.error(`[professions] winemaker extra stage failed: ${err}`);
  }
  return extra;
};

// Jade shows the vintner line when a wine machine carries a mark.
global.winemakerIsMarked = (block, nbt) => {
  if (!global.vinicultureMachines.includes(String(block.id))) return false;
  return global.nbtNum(nbt.vintnerTier) > 0;
};
