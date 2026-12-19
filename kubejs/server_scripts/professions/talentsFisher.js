console.info("[SOCIETY] talentsFisher.js (server) loaded");

// Fixed modifier ids, so re-applying replaces the same entry and never stacks.
const FISHER_MOD_BAR = "society:talent_fisher_bar";
const FISHER_MOD_LINE = "society:talent_fisher_line";
const FISHER_MOD_TREASURE = "society:talent_fisher_treasure";

const $AttributeModifier = Java.loadClass("net.minecraft.world.entity.ai.attributes.AttributeModifier");
const $Operation = Java.loadClass("net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation");
const $SFAttributes = Java.loadClass("com.bonker.stardewfishing.common.init.SFAttributes");

// Sets (or clears, when value is 0) one ADD_VALUE modifier on a Stardew Fishing attribute.
// Returns true only when the modifier actually changed.
function fisherSetModifier(player, attrHolder, modId, value) {
  let inst = player.getAttribute(attrHolder);
  if (!inst) return false;
  let current = inst.getModifier(modId);
  if (value === 0) {
    if (current) inst["removeModifier(net.minecraft.resources.ResourceLocation)"](modId);
    return !!current;
  }
  if (current && Math.abs(current.amount() - value) < 0.000001) return false;
  if (current) inst["removeModifier(net.minecraft.resources.ResourceLocation)"](modId);
  inst.addTransientModifier(new $AttributeModifier(modId, value, $Operation.ADD_VALUE));
  return true;
}

// Brings the three fisher modifiers in line with the player's profession and pair combos.
const syncFisherTalent = (player) => {
  let tier = 0;
  let treasure = 0;
  let changed = 0;
  let pairs = global.FISHER_TALENT;
  if (!player || player.isFake()) return 0;
  tier = global.talentTier(player, "fisher");
  if (tier > 0) {
    if (fisherSetModifier(player, $SFAttributes.BAR_SIZE, FISHER_MOD_BAR, pairs.barSize[tier])) changed++;
    if (fisherSetModifier(player, $SFAttributes.LINE_STRENGTH, FISHER_MOD_LINE, pairs.lineStrength[tier])) changed++;
  } else {
    if (fisherSetModifier(player, $SFAttributes.BAR_SIZE, FISHER_MOD_BAR, 0)) changed++;
    if (fisherSetModifier(player, $SFAttributes.LINE_STRENGTH, FISHER_MOD_LINE, 0)) changed++;
  }
  if (tier > 0 && global.hasProfessionCombo(player, "fisher", "winemaker")) treasure = pairs.pairTreasure;
  if (fisherSetModifier(player, $SFAttributes.TREASURE_CHANCE_BONUS, FISHER_MOD_TREASURE, treasure)) changed++;
  return changed;
};

function fisherSafeSync(player, where) {
  try {
    let changed = syncFisherTalent(player);
    if (changed > 0) console.info(`[professions] fisher talent ${where}: ${changed} modifier(s) updated`);
  } catch (err) {
    console.error(`[professions] fisher talent ${where} failed: ${err}`);
  }
}

PlayerEvents.loggedIn((e) => fisherSafeSync(e.player, "login"));
PlayerEvents.respawned((e) => fisherSafeSync(e.player, "respawn"));
PlayerEvents.tick((e) => {
  if (global.playerTicks(e.player) % 100 !== 0) return;
  fisherSafeSync(e.player, "tick");
});
