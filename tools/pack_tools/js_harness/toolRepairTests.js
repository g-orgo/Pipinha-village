// Tests of toolRepairMaterial.js, run by run_tool_repair.sh.
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? "OK   " : "FAIL ") + name); }
function use(left, damage, right, count, name) {
  var e = Tools.anvil(Tools.stack(left, 1, damage), Tools.stack(right, count, 0), name === undefined ? null : name);
  e.player = { level: Tools.level };
  EVENTS[0](e);
  return e;
}
function fixes(left, right, expected) {
  check(left + (expected ? " takes " : " refuses ") + right, use(left, 50, right, 1).getOutput().isEmpty() !== expected);
}
fixes("minecraft:shears", "minecraft:iron_ingot", true);
fixes("minecraft:shears", "minecraft:gold_ingot", false);
fixes("minecraft:fishing_rod", "minecraft:stick", true);
fixes("minecraft:fishing_rod", "minecraft:string", false);
fixes("minecraft:bow", "minecraft:stick", true);
fixes("minecraft:bow", "minecraft:string", false);
fixes("minecraft:crossbow", "minecraft:iron_ingot", true);
fixes("minecraft:crossbow", "minecraft:stick", false);
fixes("minecraft:brush", "minecraft:copper_ingot", true);
fixes("minecraft:brush", "minecraft:feather", false);
fixes("minecraft:flint_and_steel", "minecraft:iron_ingot", true);
// native materials stay with the vanilla code; trims never repair
fixes("minecraft:iron_pickaxe", "minecraft:iron_ingot", false);
fixes("minecraft:iron_pickaxe", "minecraft:stick", false);
fixes("minecraft:iron_chestplate", "minecraft:redstone", false);
fixes("minecraft:elytra", "minecraft:iron_ingot", false);
// smithing upgrade (same shape as the recipes of addToolRecipes.js): the added material repairs
fixes("minecraft:trident", "minecraft:diamond", false);
Tools.recipe("society:test", '{"type":"minecraft:smithing_transform","template":{"item":"minecraft:paper"},"base":{"item":"minecraft:bow"},"addition":{"item":"minecraft:diamond"},"result":{"id":"minecraft:trident","count":1}}');
fixes("minecraft:trident", "minecraft:diamond", true);
fixes("minecraft:trident", "minecraft:paper", false);

var max = Tools.stack("minecraft:shears", 1, 0).getMaxDamage();
var step = Math.ceil(max / 4);
var e = use("minecraft:shears", max - 1, "minecraft:iron_ingot", 64);
check("worn shears: full repair, 4 iron, 4 levels", e.getOutput().getDamageValue() === 0 && e.material === 4 && e.cost === 4);
e = use("minecraft:shears", max - 1, "minecraft:iron_ingot", 1);
check("1 iron gives back 25%", e.getOutput().getDamageValue() === max - 1 - step && e.material === 1 && e.cost === 1);
check("the input is not changed", e.getLeft().getDamageValue() === max - 1);
check("a new item is ignored", use("minecraft:shears", 0, "minecraft:iron_ingot", 1).getOutput().isEmpty());
e = use("minecraft:shears", 50, "minecraft:iron_ingot", 1, "Tosquia");
check("renames while repairing", String(e.getOutput().getHoverName().getString()) === "Tosquia");
EVENTS[1]({ getServer: function () { return { overworld: function () { return Tools.level; } }; } });
