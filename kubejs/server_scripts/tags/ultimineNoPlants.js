console.info("[SOCIETY] ultimineNoPlants.js loaded");

// FTB Ultimine never works on trees or crops (2026-12-19, owner request): skills, talents,
// hoes and TreeChop already cover them, and Ultimine skipped all of that.
// ftbultimine:excluded_blocks holds for every shape, for breaking and for the right click.
// The rule looks at the block and not at a list, so crops and trees of new mods are covered:
// - trees: logs, leaves, saplings, huge mushrooms and the chopped log of TreeChop;
// - crops: any block that grows by stages (a property called "age"), plus what stems give.
const ULTIMINE_PLANT_EXCLUDED = "ftbultimine:excluded_blocks";
const ULTIMINE_PLANT_TAGS = [
  "#minecraft:logs", "#minecraft:leaves", "#minecraft:saplings", "#minecraft:crops",
  "#sunrisegardening:cancel_random_tick",
];
const ULTIMINE_PLANT_IDS = [
  "treechop:chopped_log", "minecraft:melon", "minecraft:pumpkin",
  "minecraft:attached_melon_stem", "minecraft:attached_pumpkin_stem",
  "minecraft:brown_mushroom_block", "minecraft:red_mushroom_block", "minecraft:mushroom_stem",
];
// Blocks with "age" that are not plants.
const ULTIMINE_PLANT_NOT = ["minecraft:fire", "minecraft:frosted_ice"];

ServerEvents.tags("block", (e) => {
  let Registries = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
  let Leaves = Java.loadClass("net.minecraft.world.level.block.LeavesBlock");
  let Sapling = Java.loadClass("net.minecraft.world.level.block.SaplingBlock");
  let Crop = Java.loadClass("net.minecraft.world.level.block.CropBlock");
  let found = [];
  ULTIMINE_PLANT_TAGS.forEach((tag) => e.add(ULTIMINE_PLANT_EXCLUDED, tag));
  ULTIMINE_PLANT_IDS.forEach((id) => e.add(ULTIMINE_PLANT_EXCLUDED, id));
  Registries.BLOCK.forEach((block) => {
    let id = String(Registries.BLOCK.getKey(block));
    let grows = block instanceof Leaves || block instanceof Sapling || block instanceof Crop;
    if (ULTIMINE_PLANT_NOT.indexOf(id) >= 0) return;
    if (!grows) {
      block.defaultBlockState().getProperties().forEach((property) => {
        if (String(property.getName()) === "age") grows = true;
      });
    }
    if (grows) found.push(id);
  });
  found.forEach((id) => e.add(ULTIMINE_PLANT_EXCLUDED, id));
  console.info(`[ultimineplants] ${found.length} plant blocks excluded from Ultimine`);
});
