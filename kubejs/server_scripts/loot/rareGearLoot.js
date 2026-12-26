// priority: -15
console.info("[SOCIETY] rareGearLoot.js loaded");

// Tools, weapons and armor in loot (owner request, 2026-12-26): very rare to find, but well enchanted,
// almost always with Mending plus something else. Runs after every table and mod loot modifier and before
// chestRulesLoot.js, whose combat armor cosmetics follow the same chance and enchantments.
// - One roll per container, not per item: when it passes, a single piece of gear stays; when it fails, none does.
// - Gear = anything with durability, plus combat armor. Clothes, accessories (Curios), elytra, animal
//   armor, relics and enchanted books are not gear and stay as they were.
// - A container left empty gets a mob drop, since every container must have loot.
// Covers chests (any container), fishing, archaeology and vaults. Diagnostic log: [rareGear].
const $RareGearEnch = Java.loadClass("net.minecraft.world.item.enchantment.EnchantmentHelper");
const $RareGearEnchantments = Java.loadClass("net.minecraft.world.item.enchantment.Enchantments");
const $RareGearEnchTags = Java.loadClass("net.minecraft.tags.EnchantmentTags");
const $RareGearRegistries = Java.loadClass("net.minecraft.core.registries.Registries");
const $RareGearArmorItem = Java.loadClass("net.minecraft.world.item.ArmorItem");
const $RareGearAnimalArmor = Java.loadClass("net.minecraft.world.item.AnimalArmorItem");
const $RareGearCurios = Java.loadClass("top.theillusivec4.curios.api.CuriosApi");

const RARE_GEAR = {
  debug: true,
  // the starter kit keeps its tools
  skip: ["minecraft:chests/spawn_bonus_chest"],
  // chance of a container that rolled gear to keep one piece
  keepChance: 0.02,
  mendingChance: 0.9,
  enchantLevels: [25, 35],
  // have durability, but are not tools
  notGearIds: ["create:sand_paper", "create:red_sand_paper"],
  notGearMods: ["relics"],
};

const rareGearRoll = (rnd) => rnd.nextFloat() < RARE_GEAR.keepChance;

const rareGearIs = (stack, level) => {
  let id = String(stack.getId());
  let item = stack.getItem();
  if (stack.isEmpty() || RARE_GEAR.notGearIds.indexOf(id) >= 0 || RARE_GEAR.notGearMods.indexOf(id.split(":")[0]) >= 0) return false;
  if (CHEST_RULES.cosmeticClothes.indexOf(id) >= 0) return false;
  if (item instanceof $RareGearAnimalArmor) return false;
  if (item instanceof $RareGearArmorItem) return chestRulesArmorKind(stack) !== "cloth";
  if (!stack.isDamageableItem() || chestRulesArmorSlot(stack)) return false;
  return $RareGearCurios["getItemStackSlots(net.minecraft.world.item.ItemStack,net.minecraft.world.level.Level)"](stack, level).isEmpty();
};

// Removes curses, completes the enchantments the table gave and adds Mending when it fits.
const rareGearEnchant = (stack, rnd, level) => {
  let registry = level.registryAccess().registryOrThrow($RareGearRegistries.ENCHANTMENT);
  let mending = registry.getHolderOrThrow($RareGearEnchantments.MENDING);
  let unbreaking = registry.getHolderOrThrow($RareGearEnchantments.UNBREAKING);
  let curses = registry.getTag($RareGearEnchTags.CURSE).get();
  let lo = RARE_GEAR.enchantLevels[0];
  let power = lo + rnd.nextInt(RARE_GEAR.enchantLevels[1] - lo + 1);
  let withMending = rnd.nextFloat() < RARE_GEAR.mendingChance && stack.supportsEnchantment(mending);
  $RareGearEnch.updateEnchantments(stack, (ench) => {
    let extras = () => ench.keySet().size() - (ench.getLevel(mending) > 0 ? 1 : 0);
    let add = (holder, lvl) => {
      if (ench.getLevel(holder) > 0 || $RareGearEnch.isEnchantmentCompatible(ench.keySet(), holder)) ench.upgrade(holder, lvl);
    };
    ench.removeIf((holder) => curses.contains(holder));
    // Mending first, so an exclusive one (Infinity) does not take its place
    if (withMending) add(mending, 1);
    if (extras() < 2) {
      $RareGearEnch.selectEnchantment(rnd, stack, power, registry.getTag($RareGearEnchTags.IN_ENCHANTING_TABLE).get().stream()).forEach((roll) => add(roll.enchantment, roll.level));
    }
    if (extras() < 1 && stack.supportsEnchantment(unbreaking)) add(unbreaking, 3);
  });
  return stack;
};

const rareGearApply = (context, loot) => {
  let table = String(context.getQueriedLootTableId());
  let level = context.getLevel();
  let rnd = context.getRandom();
  let gear = [];
  let others = [];
  let kept = null;
  let pools = null;
  let filler = null;
  let i = 0;
  if (RARE_GEAR.skip.indexOf(table) >= 0) return;
  for (i = 0; i < loot.size(); i++) (rareGearIs(loot.get(i), level) ? gear : others).push(loot.get(i));
  if (!gear.length) return;
  if (rareGearRoll(rnd)) {
    kept = rareGearEnchant(gear[rnd.nextInt(gear.length)], rnd, level);
    others.push(kept);
  }
  if (!others.length && typeof sunlitLootPools === "function") {
    pools = sunlitLootPools();
    filler = sunlitLootPick(pools.mob, rnd, 2);
    if (filler && !filler.isEmpty()) others.push(filler);
  }
  loot.clear();
  others.forEach((s) => loot.addItem(s));
  if (RARE_GEAR.debug) {
    console.info(`[rareGear] ${table} rolled=${gear.map((s) => String(s.getId())).join(",")} kept=${kept ? `${kept.getId()} ${kept.getEnchantments()}` : "-"}`);
  }
};

LootJS.modifiers((e) => {
  [LootType.CHEST, LootType.FISHING, LootType.ARCHAEOLOGY, LootType.VAULT].forEach((type) => {
    e.addTableModifier(type).customAction((context, loot) => {
      try {
        rareGearApply(context, loot);
      } catch (err) {
        console.error(`[rareGear] failed: ${err}`);
      }
    });
  });
});
