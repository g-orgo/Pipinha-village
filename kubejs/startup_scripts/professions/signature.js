// priority: -10
// Profession signature: a product made by a professional carries pipinha_maker in its custom data
// ({ id, name, tier }) and sells a bit better, by the tier stored in the stack.
// Loads after professionGlobals.js (priority below 0) so the specialty globals can be wrapped here.

// Machines whose output the farmer signs.
global.SIGNATURE_FARMER_MACHINES = ["society:preserves_jar", "society:dehydrator"];
// Goods some shop takes as payment: society_trading compares components, so a signed one would be
// refused. They stay unsigned.
global.SIGNATURE_SKIP = [
  "society:aged_dark_brew", "society:aged_netherite_nectar", "society:aged_starcardi",
  "society:aged_whiskey_highland_hearth", "society:double_aged_ancient_cider", "society:beer_london",
  "society:dried_alphacene_mushroom", "society:dried_blue_roundhead", "society:dried_glow_shroom",
  "society:dried_lemon", "society:dried_toadstool", "society:mango_preserves", "society:truffle_tea",
  "society:smoked_shrimp", "society:pink_energy_drink", "bakery:sweetberry_cake",
];
global.SIGNATURE_TIER_MULTIPLIER = [1, 1.05, 1.08, 1.12];

// Writes the signature in place, keeping the other custom data. Returns true when it signed the stack.
global.signProduct = (player, id, stack) => {
  let tier = 0;
  let tag = undefined;
  let name = "";
  if (!player || player.isFake() || !stack || stack.isEmpty()) return false;
  if (global.SIGNATURE_SKIP.includes(String(stack.id))) return false;
  try {
    tier = global.talentTier(player, id);
    if (tier < 1) return false;
    tag = stack.customData;
    if (tag.contains("pipinha_maker")) return false;
    name = String(player.username);
    tag.merge({ pipinha_maker: { id: String(id), name: name, tier: tier } });
    stack.setCustomData(tag);
    console.info(`[professions] signed ${id} tier ${tier} for ${name}`);
    return true;
  } catch (err) {
    console.error(`[professions] signProduct failed: ${err}`);
    return false;
  }
};

// Reads the signature back: { id, name, tier } or null when the stack is not signed.
global.signatureInfo = (stack) => {
  let tag = undefined;
  let sig = undefined;
  if (!stack || stack.isEmpty()) return null;
  tag = stack.customData;
  if (!tag || !tag.contains("pipinha_maker")) return null;
  sig = tag.getCompound("pipinha_maker");
  return {
    id: sig.getString("id"),
    name: sig.getString("name"),
    tier: sig.getInt("tier"),
  };
};

// Sale factor for a signed stack by its stored tier (1.0 when unsigned).
global.signatureMultiplier = (stack) => {
  let info = global.signatureInfo(stack);
  if (!info || info.tier < 1 || info.tier > 3) return 1;
  return global.SIGNATURE_TIER_MULTIPLIER[info.tier];
};

// Signs "count" units of an item the player has just made, already in the inventory or on the
// cursor. The signed part goes back through player.give, so it joins the signed stack it fits in.
global.signTaken = (player, id, itemId, count) => {
  let left = count;
  let slot, stack, part, carried;
  let inventory = player.getInventory();
  if (global.talentTier(player, id) === 0 || global.SIGNATURE_SKIP.includes(String(itemId))) return;
  carried = player.containerMenu.getCarried();
  if (!carried.isEmpty() && String(carried.id) === itemId && carried.count <= left && !global.signatureInfo(carried)) {
    left -= carried.count;
    global.signProduct(player, id, carried);
  }
  for (slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
    stack = inventory.getItem(slot);
    if (stack.isEmpty() || String(stack.id) !== itemId || global.signatureInfo(stack)) continue;
    part = stack.copy();
    part.count = Math.min(left, stack.count);
    left -= part.count;
    stack.count = stack.count - part.count;
    global.signProduct(player, id, part);
    player.give(part);
  }
};

// Wrap the specialty globals once. Each wrapper keeps the original behavior and then signs the output.
// professionGlobals.js redefines them on every startup reload, so no "already wrapped" flag is kept.
const signPrevArtisan = global.applySpecialtyArtisan;
const signPrevHusbandry = global.applySpecialtyHusbandry;
const signPrevFishing = global.applySpecialtyFishing;

global.applySpecialtyArtisan = (blockId, player, stack) => {
  let result = undefined;
  let maker = null;
  try {
    result = signPrevArtisan(blockId, player, stack);
    if (global.vinicultureMachines.includes(String(blockId))) maker = "winemaker";
    if (global.SIGNATURE_FARMER_MACHINES.includes(String(blockId))) maker = "farmer";
    if (maker) global.signProduct(player, maker, stack);
  } catch (err) {
    console.error(`[professions] signature artisan failed: ${err}`);
  }
  return result;
};

global.applySpecialtyHusbandry = (player, stack, canHaveQuality) => {
  let result = signPrevHusbandry(player, stack, canHaveQuality);
  try {
    if (result && !result.isEmpty() && global.getQualityLevel(result) >= 1) {
      global.signProduct(player, "rancher", result);
    }
  } catch (err) {
    console.error(`[professions] signature husbandry failed: ${err}`);
  }
  return result;
};

global.applySpecialtyFishing = (player, drops) => {
  let result = signPrevFishing(player, drops);
  try {
    if (drops) {
      drops.forEach((drop) => {
        if (drop.hasTag("minecraft:fishes") && global.getQualityLevel(drop) >= 1) {
          global.signProduct(player, "fisher", drop);
        }
      });
    }
  } catch (err) {
    console.error(`[professions] signature fishing failed: ${err}`);
  }
  return result;
};
