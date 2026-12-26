console.info("[SOCIETY] addHammerRecipes.js loaded");

ServerEvents.recipes((e) => {
  const materials = ["stone", "iron", "gold", "diamond", "netherite"];
  const cores = ["", "impact_"];

  // Only the stone hammer is made at the bench
  e.shaped("justhammers:stone_hammer", ["BcB", "BsB", " s "], {
    B: "minecraft:stone",
    s: "minecraft:stick",
    c: "justhammers:small_core",
  });

  materials.forEach((material, materialIndex) => {
    // Material upgrades happen at the smithing table, for each core
    if (materialIndex > 0) {
      cores.forEach((core) => {
        e.smithing(
          `justhammers:${material}_${core}hammer`,
          material === "netherite"
            ? "minecraft:netherite_upgrade_smithing_template"
            : `society:${material}_upgrade_smithing_template`,
          `justhammers:${materials[materialIndex - 1]}_${core}hammer`,
          `minecraft:${material}${material === "diamond" ? "" : "_ingot"}`
        );
      });
    }
    // Core upgrade
    e.shapeless(`justhammers:${material}_impact_hammer`, [
      `justhammers:${material}_hammer`,
      "justhammers:impact_core",
    ]);
  });
});
