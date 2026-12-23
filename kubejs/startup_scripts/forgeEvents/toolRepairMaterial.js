console.info("[SOCIETY] toolRepairMaterial.js loaded");

// Anvil repair with the main material of the item (owner request, 2026-12-23): shears take iron, the
// fishing rod takes sticks, and so on. Materials the item already accepts keep working as before.
// - smithing upgrade: the material of the upgrade;
// - crafting recipe: the most used material (ingots and gems win ties; sticks, strings and the like
//   only count when there is nothing better);
// - items sold only in shops (recipe removed by the pack): REPAIR_SHOP_ITEMS.
// Easy Anvils runs the vanilla anvil event and keeps its result when it differs, so this is enough.
// Same cost as its config: 25% of the durability and 1 level per unit.
const $RepairRegistries = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
const $RepairTagKey = Java.loadClass("net.minecraft.tags.TagKey");
const $RepairItemKey = Java.loadClass("net.minecraft.core.registries.Registries").ITEM;
const $RepairRL = Java.loadClass("net.minecraft.resources.ResourceLocation");
const $RepairComponents = Java.loadClass("net.minecraft.core.component.DataComponents");
const $RepairComponent = Java.loadClass("net.minecraft.network.chat.Component");
const $RepairArrayList = Java.loadClass("java.util.ArrayList");
const $RepairTiered = Java.loadClass("net.minecraft.world.item.TieredItem");
const $RepairArmor = Java.loadClass("net.minecraft.world.item.ArmorItem");

const REPAIR_SHARE = 0.25;
const REPAIR_LEVELS_PER_UNIT = 1;

// Item or #tag, from the original recipe of each mod.
const REPAIR_SHOP_ITEMS = {
  "minecraft:fishing_rod": "#c:rods/wooden",
  "minecraft:flint_and_steel": "minecraft:iron_ingot",
  "netherdepthsupgrade:lava_fishing_rod": "minecraft:blaze_rod",
  "betterarcheology:iron_brush": "minecraft:iron_ingot",
  "betterarcheology:diamond_brush": "minecraft:diamond",
  "betterarcheology:netherite_brush": "minecraft:netherite_ingot",
  "candlelight:cooking_pan": "minecraft:copper_ingot",
  "constructionwand:stone_wand": "#minecraft:stone_tool_materials",
  "etcetera:wrench": "etcetera:bismuth_ingot",
  "moblassos:diamond_lasso": "minecraft:diamond",
  "moblassos:hostile_lasso": "minecraft:leather",
  "refurbished_furniture:knife": "minecraft:iron_ingot",
  "sophisticatedstorage:paintbrush": "#minecraft:wool",
  "unusualfishmod:depth_scythe": "unusualfishmod:depth_claw",
  "unusualfishmod:ripsaw": "unusualfishmod:ripper_tooth",
};

// The server and the client compute the anvil on their own threads: one index for each.
const repairIndexes = { server: null, client: null };

const repairItemId = (stack) => String($RepairRegistries.ITEM.getKey(stack.getItem()));

const repairHasTag = (stack, tag) =>
  stack["is(net.minecraft.tags.TagKey)"]($RepairTagKey.create($RepairItemKey, $RepairRL.parse(tag)));

const repairMatchesRule = (rule, stack) =>
  rule.charAt(0) === "#" ? repairHasTag(stack, rule.substring(1)) : repairItemId(stack) === rule;

// How much an ingredient counts as the main material: handles and bindings stay below any material.
const repairMaterialScore = (stack, count) => {
  let id = repairItemId(stack);
  if (repairHasTag(stack, "c:strings") || repairHasTag(stack, "c:feathers") || /string$/.test(id)) return count * 0.001;
  if (repairHasTag(stack, "c:rods/wooden") || repairHasTag(stack, "c:rods/iron") || /_twig$/.test(id)) return count * 0.01;
  if (id === "minecraft:flint") return count * 0.1;
  if (repairHasTag(stack, "c:ingots") || repairHasTag(stack, "c:gems")) return count + 1.5;
  return count;
};

// Main ingredient of a crafting recipe, or null. Tools used as the base of an upgrade do not count.
const repairMainIngredient = (recipe, resultId) => {
  let list = recipe.getIngredients();
  let groups = {};
  let best = null;
  let bestScore = 0;
  let i, items, first, id, score;
  for (i = 0; i < list.size(); i++) {
    // Ingredient.getItems() is hidden from scripts by KubeJS 7; stackArray is its replacement.
    items = list.get(i).stackArray;
    if (!items.length) continue;
    first = items[0];
    id = repairItemId(first);
    if (id === resultId) return null;
    if (first.isDamageableItem()) continue;
    if (!groups[id]) groups[id] = { ingredient: list.get(i), stack: first, count: 0 };
    groups[id].count++;
  }
  Object.keys(groups).forEach((key) => {
    score = repairMaterialScore(groups[key].stack, groups[key].count);
    if (score > bestScore) {
      bestScore = score;
      best = groups[key].ingredient;
    }
  });
  return best;
};

// Item id -> list of tests, for every damageable item with a recipe.
const buildRepairIndex = (level) => {
  let manager = level.getRecipeManager();
  let holders = new $RepairArrayList(manager.getRecipes());
  let rules = {};
  let failed = 0;
  let i, recipe, type, smithing, result, id, main;
  for (i = 0; i < holders.size(); i++) {
    try {
      recipe = holders.get(i).value();
      type = String($RepairRegistries.RECIPE_TYPE.getKey(recipe.getType()));
      smithing = type === "minecraft:smithing";
      if (!smithing && type !== "minecraft:crafting" && type !== "create:mechanical_crafting") continue;
      // Armor trims are smithing recipes too, but they do not make the item.
      if (smithing && String($RepairRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer())) !== "minecraft:smithing_transform") continue;
      result = recipe.getResultItem(level.registryAccess());
      if (!result || result.isEmpty() || !result.isDamageableItem()) continue;
      id = repairItemId(result);
      main = smithing ? recipe : repairMainIngredient(recipe, id);
      if (!main) continue;
      if (!rules[id]) rules[id] = [];
      rules[id].push({ smithing: smithing, source: main });
    } catch (err) {
      failed++;
      if (failed <= 3) console.warn(`[toolRepair] recipe skipped: ${err}`);
    }
  }
  return { manager: manager, size: holders.size(), rules: rules };
};

const getRepairIndex = (level) => {
  let side = level.isClientSide() ? "client" : "server";
  let index = repairIndexes[side];
  let manager = level.getRecipeManager();
  if (!index || index.manager !== manager || index.size !== manager.getRecipes().size()) {
    index = buildRepairIndex(level);
    repairIndexes[side] = index;
  }
  return index;
};

const isMainRepairMaterial = (level, left, right) => {
  let id = repairItemId(left);
  let shop = REPAIR_SHOP_ITEMS[id];
  let rules;
  if (shop && repairMatchesRule(shop, right)) return true;
  rules = getRepairIndex(level).rules[id];
  return !!rules && rules.some((r) => (r.smithing ? r.source.isAdditionIngredient(right) : r.source.test(right)));
};

global.handleToolRepairMaterial = (e) => {
  let left = e.getLeft();
  let right = e.getRight();
  let output, damage, step, units, name;
  if (left.isEmpty() || right.isEmpty() || !e.getOutput().isEmpty()) return;
  if (!left.isDamageableItem() || left.getDamageValue() <= 0 || right.isDamageableItem()) return;
  if (left.getItem().isValidRepairItem(left, right)) return;
  if (!isMainRepairMaterial(e.getPlayer().level, left, right)) return;

  damage = left.getDamageValue();
  step = Math.max(1, Math.ceil(left.getMaxDamage() * REPAIR_SHARE));
  units = Math.min(right.getCount(), Math.ceil(damage / step));
  output = left.copy();
  output.setDamageValue(Math.max(0, damage - step * units));
  // The name field of the anvil still renames the item.
  name = e.getName();
  if (name !== null && name !== undefined) {
    name = String(name);
    if (!name.trim()) output.remove($RepairComponents.CUSTOM_NAME);
    else if (name !== String(left.getHoverName().getString())) output.set($RepairComponents.CUSTOM_NAME, $RepairComponent.literal(name));
  }
  e.setOutput(output);
  e.setCost(units * REPAIR_LEVELS_PER_UNIT);
  e.setMaterialCost(units);
};

NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.event.AnvilUpdateEvent"), (e) => {
  try {
    global.handleToolRepairMaterial(e);
  } catch (err) {
    console.error(`[toolRepair] anvil failed: ${err}`);
  }
});

// Diagnostic: damageable items that no recipe covers and that are not plain tier tools or armor.
global.logToolRepairCoverage = (level) => {
  let rules = getRepairIndex(level).rules;
  let ids = new $RepairArrayList($RepairRegistries.ITEM.keySet());
  let missing = [];
  let i, id, item;
  for (i = 0; i < ids.size(); i++) {
    id = String(ids.get(i));
    item = $RepairRegistries.ITEM.get(ids.get(i));
    if (rules[id] || REPAIR_SHOP_ITEMS[id] || item instanceof $RepairTiered || item instanceof $RepairArmor) continue;
    if (item.getDefaultInstance().isDamageableItem()) missing.push(id);
  }
  console.info(`[toolRepair] ${Object.keys(rules).length} items by recipe, ${missing.length} without a rule: ${missing.join(", ")}`);
};

NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.event.server.ServerStartedEvent"), (e) => {
  try {
    global.logToolRepairCoverage(e.getServer().overworld());
  } catch (err) {
    console.error(`[toolRepair] coverage log failed: ${err}`);
  }
});
