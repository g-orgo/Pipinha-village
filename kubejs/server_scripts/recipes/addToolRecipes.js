console.info("[SOCIETY] addToolRecipes.js loaded");

const TERASTEEL_RESULT_EVENT = "society:terrasteel_upgrade";

const copyManasteelDataToTerrasteel = (event) => {
  let i;
  let input;
  try {
    for (i = 0; i < event.grid.size(); i++) {
      input = event.grid.getItem(i);
      if (String(input.id).indexOf("botania:manasteel_") === 0) {
        // Enchantments, name, lore, repair cost and damage are data components in 1.21.1.
        event.item["applyComponents(net.minecraft.core.component.DataComponentPatch)"](
          input.getComponentsPatch()
        );
        break;
      }
    }
  } catch (err) {
    console.error("[SOCIETY] terrasteel data propagation failed; preserving normal recipe result:", err);
  }
  event.exit();
};

ServerEvents.modifyRecipeResult(TERASTEEL_RESULT_EVENT, copyManasteelDataToTerrasteel);

ServerEvents.recipes((e) => {
  const toolTypes = ["pickaxe", "shovel", "hoe", "sword", "axe"];
  const armorTypes = ["helmet", "chestplate", "leggings", "boots"];

  const upgradeTool = (type, modId, armor) => {
    if (!armor) {
      if (type !== "watering_can") {
        e.smithing(
          `${modId}:stone_${type}`,
          "numismatics:cog",
          `${modId}:wooden_${type}`,
          "#minecraft:stone_tool_materials"
        );
        e.smithing(
          `${modId}:iron_${type}`,
          "society:iron_upgrade_smithing_template",
          `${modId}:stone_${type}`,
          "minecraft:iron_ingot"
        );
      }
    } else {
      e.smithing(
        `${modId}:chainmail_${type}`,
        "numismatics:cog",
        `${modId}:leather_${type}`,
        "minecraft:chain"
      );
      e.smithing(
        `${modId}:iron_${type}`,
        "society:iron_upgrade_smithing_template",
        `${modId}:chainmail_${type}`,
        "minecraft:iron_ingot"
      );
    }
    e.smithing(
      `${modId}:gold${modId === "minecraft" ? "en" : ""}_${type}`,
      `society:gold_upgrade_smithing_template`,
      `${modId}:iron_${type}`,
      "minecraft:gold_ingot"
    );
    e.smithing(
      `${modId}:diamond_${type}`,
      `society:diamond_upgrade_smithing_template`,
      `${modId}:gold${modId === "minecraft" ? "en" : ""}_${type}`,
      "minecraft:diamond"
    );
    if (modId !== "aquaculture") {
      e.smithing(
        `${modId}:netherite_${type}`,
        "minecraft:netherite_upgrade_smithing_template",
        `${modId}:diamond_${type}`,
        "minecraft:netherite_ingot"
      );
    }
  };
  e.smithing(
    "society:galaxy_sword",
    "minecraft:netherite_upgrade_smithing_template",
    "minecraft:netherite_sword",
    "society:prismatic_shard"
  );
  e.smithing(
    "society:meowmageddon",
    "simplehats:nekoears",
    "society:galaxy_sword",
    "society:prismatic_shard"
  );

  const manasteelUpgrades = (type) => {
    e.smithing(
      `botania:manasteel_${type === "pickaxe" ? "pick" : type}`,
      "society:botanical_tribute",
      `minecraft:golden_${type}`,
      "botania:manasteel_ingot"
    );
  };
  const elementiumUpgrades = (type) => {
    e.smithing(
      `botania:elementium_${type}`,
      "society:botanical_tribute",
      `botania:manasteel_${type === "pickaxe" ? "pick" : type}`,
      "botania:elementium_ingot"
    );
  };
  e.smithing(
    "botania:glass_pickaxe",
    "society:botanical_tribute",
    "botania:manasteel_pick",
    "botania:mana_glass"
  );
  const runes = ["spring", "summer", "autumn", "winter"];
  const terrasteelUpgrades = (type, runeIndex) => {
    e.shaped(`botania:terrasteel_${type}`, ["crc", "mTm", "cmc"], {
      T: Item.of(`botania:manasteel_${type}`),
      m: "botania:terrasteel_ingot",
      c: "society:botanical_tribute",
      r: `botania:rune_${runes[runeIndex]}`,
    })
      .id(`society:tools/terrasteel_${type}_upgrade`)
      .modifyResult(TERASTEEL_RESULT_EVENT);
  };
  const neptuniumUpgrades = (type) => {
    e.smithing(
      `aquaculture:neptunium_${type}`,
      `society:neptunium_upgrade_smithing_template`,
      `minecraft:diamond_${type}`,
      "aquaculture:neptunium_ingot"
    );
  };
  toolTypes.forEach((type) => {
    upgradeTool(type, "minecraft");
    neptuniumUpgrades(type);
    manasteelUpgrades(type);
    elementiumUpgrades(type);
  });
  armorTypes.forEach((type, index) => {
    upgradeTool(type, "minecraft", true);
    neptuniumUpgrades(type);
    manasteelUpgrades(type);
    elementiumUpgrades(type);
    terrasteelUpgrades(type, index);
  });
  e.smithing(
    `aquaculture:neptunium_bow`,
    `society:neptunium_upgrade_smithing_template`,
    `minecraft:bow`,
    "aquaculture:neptunium_ingot"
  );
  // Knives
  const knifeTiers = ["flint", "iron", "gold", "diamond", "netherite"];
  knifeTiers.forEach((tier, index) => {
    if (index > 0) {
      e.smithing(
        `farmersdelight:${tier === "gold" ? "golden" : tier}_knife`,
        tier === "netherite"
          ? "minecraft:netherite_upgrade_smithing_template"
          : `society:${tier}_upgrade_smithing_template`,
        `farmersdelight:${tier === "diamond" ? "golden" : knifeTiers[index - 1]}_knife`,
        `minecraft:${tier}${tier === "diamond" ? "" : "_ingot"}`
      );
    }
  });
  const rodTiers = ["normal", "iron", "gold", "diamond", "neptunium"];
  rodTiers.forEach((tier, index) => {
    if (index > 0) {
      e.smithing(
        `aquaculture:${tier}_fishing_rod`,
        tier === "netherite"
          ? "minecraft:netherite_upgrade_smithing_template"
          : `society:${tier}_upgrade_smithing_template`,
        tier === "iron"
          ? "minecraft:fishing_rod"
          : `aquaculture:${rodTiers[index - 1]}_fishing_rod`,
        tier === "neptunium"
          ? "aquaculture:neptunium_ingot"
          : `minecraft:${tier}${tier === "diamond" ? "" : "_ingot"}`
      );
    }
  });
  e.smithing(
    "constructionwand:iron_wand",
    "society:iron_upgrade_smithing_template",
    "constructionwand:stone_wand",
    "minecraft:iron_ingot"
  );
  e.smithing(
    "constructionwand:diamond_wand",
    "society:diamond_upgrade_smithing_template",
    "constructionwand:iron_wand",
    "minecraft:diamond"
  );
  e.smithing(
    "constructionwand:netherite_wand",
    "minecraft:netherite_upgrade_smithing_template",
    "constructionwand:diamond_wand",
    "minecraft:netherite_ingot"
  );
  e.smithing(
    "constructionwand:infinity_wand",
    "minecraft:netherite_upgrade_smithing_template",
    "constructionwand:netherite_wand",
    "minecraft:netherite_ingot"
  );
  // Misc
  e.smithing(
    "create:netherite_backtank",
    "minecraft:netherite_upgrade_smithing_template",
    "create:copper_backtank",
    "minecraft:netherite_ingot"
  );
  e.smithing(
    "create:netherite_diving_helmet",
    "minecraft:netherite_upgrade_smithing_template",
    "create:copper_diving_helmet",
    "minecraft:netherite_ingot"
  );
  e.smithing(
    "create:netherite_diving_boots",
    "minecraft:netherite_upgrade_smithing_template",
    "create:copper_diving_boots",
    "minecraft:netherite_ingot"
  );
  // Wool armor
  const upgradeWool = (type, mappedType) => {
    e.smithing(
      `minecraft:chainmail_${mappedType}`,
      "numismatics:cog",
      `sewingkit:wool_${type}`,
      "minecraft:chain"
    );
  };
  [
    { wool: "hat", upgrade: "helmet" },
    { wool: "shirt", upgrade: "chestplate" },
    { wool: "pants", upgrade: "leggings" },
    { wool: "shoes", upgrade: "boots" },
  ].forEach((entry) => {
    upgradeWool(entry.wool, entry.upgrade);
  });
  e.smithing(
    "society:dragontooth_axe",
    "minecraft:netherite_upgrade_smithing_template",
    "minecraft:diamond_axe",
    "minecraft:bone_block"
  );
  // Watering Cans
  e.smithing(
    "dew_drop_watering_cans:iron_watering_can",
    "society:iron_upgrade_smithing_template",
    "dew_drop_watering_cans:copper_watering_can",
    "minecraft:iron_ingot"
  );
  upgradeTool("watering_can", "dew_drop_watering_cans");
  // The wooden hook is required in quest chapter I, so it is craftable (the mod's own recipe uses the removed wood_chain).
  e.shaped("rehooked:wood_hook", ["WWP", " RW", "R W"], {
    W: "#c:rods/wooden",
    P: "minecraft:wooden_pickaxe",
    R: "#c:ropes",
  }).id("society:tools/rehooked_wood_hook");
  // Rehooked grappling hooks upgrade at the smithing table like the other tools.
  // The mod's crafting recipes (and the old coin-gated overrides) are removed by id in removeRecipes.js.
  [
    ["iron_hook", "society:iron_upgrade_smithing_template", "wood_hook", "minecraft:iron_ingot"],
    ["diamond_hook", "society:diamond_upgrade_smithing_template", "iron_hook", "minecraft:diamond"],
    ["blaze_hook", "minecraft:netherite_upgrade_smithing_template", "diamond_hook", "minecraft:blaze_rod"],
    ["ender_hook", "minecraft:netherite_upgrade_smithing_template", "diamond_hook", "minecraft:ender_eye"],
    ["red_hook", "minecraft:netherite_upgrade_smithing_template", "diamond_hook", "society:prismatic_shard"],
  ].forEach((hook) => {
    e.smithing(`rehooked:${hook[0]}`, hook[1], `rehooked:${hook[2]}`, hook[3]).id(
      `society:tools/rehooked_${hook[0]}_smithing`
    );
  });
  // Materials and tools added by the 1.21.1 mods.
  // Copper sits between stone/leather and iron, silver is the iron tier sibling and
  // steel is the gold tier sibling. Electrum (diamond tier -> electrum) ships with Oreganized.
  const templates = {
    stone: "numismatics:cog",
    iron: "society:iron_upgrade_smithing_template",
    gold: "society:gold_upgrade_smithing_template",
    diamond: "society:diamond_upgrade_smithing_template",
    netherite: "minecraft:netherite_upgrade_smithing_template",
  };
  const upgradeSiblingMaterials = (type, baseItem) => {
    e.smithing(`minecraft:copper_${type}`, templates.stone, baseItem, "minecraft:copper_ingot");
    e.smithing(`minecraft:iron_${type}`, templates.iron, `minecraft:copper_${type}`, "minecraft:iron_ingot");
  };
  const upgradeSilverAndSteel = (type, previousItems) => {
    previousItems.forEach((previous) => {
      e.smithing(`oreganized:silver_${type}`, templates.iron, previous, "oreganized:silver_ingot");
    });
    [`minecraft:iron_${type}`, `oreganized:silver_${type}`].forEach((previous) => {
      e.smithing(`mapperbase:steel_${type}`, templates.gold, previous, "mapperbase:steel_ingot");
    });
    e.smithing(`minecraft:golden_${type}`, templates.gold, `oreganized:silver_${type}`, "minecraft:gold_ingot");
    e.smithing(`minecraft:diamond_${type}`, templates.diamond, `mapperbase:steel_${type}`, "minecraft:diamond");
  };
  toolTypes.forEach((type) => {
    upgradeSiblingMaterials(type, `minecraft:stone_${type}`);
    upgradeSilverAndSteel(type, [`minecraft:stone_${type}`, `minecraft:copper_${type}`]);
  });
  armorTypes.forEach((type) => {
    upgradeSiblingMaterials(type, `minecraft:leather_${type}`);
    upgradeSilverAndSteel(type, [`minecraft:chainmail_${type}`, `minecraft:copper_${type}`]);
  });
  upgradeTool("spear", "minecraft");
  upgradeSiblingMaterials("spear", "minecraft:stone_spear");
  e.smithing("mapperbase:steel_horse_armor", templates.gold, "minecraft:iron_horse_armor", "mapperbase:steel_ingot");
  e.smithing("minecraft:diamond_horse_armor", templates.diamond, "mapperbase:steel_horse_armor", "minecraft:diamond");
  e.smithing(
    "mapperbase:reinforced_flatter_hammer",
    templates.gold,
    "mapperbase:flatter_hammer",
    "mapperbase:steel_ingot"
  );
  // The machete has no base tool in the pack, so it continues from the electrum knife
  e.smithing(
    "oreganized:electrum_machete",
    "oreganized:electrum_upgrade_smithing_template",
    "oreganized:electrum_knife",
    "oreganized:electrum_ingot"
  );
  // Tool lines that only had bench recipes: [tier, material] in upgrade order
  const upgradeLine = (idOf, baseTier, steps) => {
    let previous = baseTier;
    steps.forEach((step) => {
      e.smithing(idOf(step[0]), templates[step[0]], idOf(previous), step[1]);
      previous = step[0];
    });
  };
  // Iron is the base tier here; the netherite upgrade ships with the mod
  upgradeLine((tier) => `kaleidoscope_cookery:${tier}_kitchen_knife`, "iron", [
    ["gold", "minecraft:gold_ingot"],
    ["diamond", "minecraft:diamond"],
  ]);
  upgradeLine((tier) => `ftbstuff:${tier}_hammer`, "stone", [
    ["iron", "minecraft:iron_ingot"],
    ["gold", "minecraft:gold_ingot"],
    ["diamond", "minecraft:diamond"],
    ["netherite", "minecraft:netherite_ingot"],
  ]);
  e.smithing(
    "botania:manasteel_shears",
    "society:botanical_tribute",
    "minecraft:shears",
    "botania:manasteel_ingot"
  );
  e.smithing(
    "botania:elementium_shears",
    "society:botanical_tribute",
    "botania:manasteel_shears",
    "botania:elementium_ingot"
  );
  // Smithing keeps the item components, so the canteen water and enchantments carry over
  e.smithing(
    "legendarysurvivaloverhaul:large_canteen",
    templates.netherite,
    "legendarysurvivaloverhaul:canteen",
    "minecraft:netherite_ingot"
  );
  // The thermal coats only join a cooling and a heating coat of the same level, so they stay at the bench
  ["cooling", "heating"].forEach((kind) => {
    const coat = `legendarysurvivaloverhaul:${kind}_coat_`;
    e.smithing(`${coat}2`, templates.diamond, `${coat}1`, "minecraft:diamond");
    e.smithing(`${coat}3`, templates.netherite, `${coat}2`, "minecraft:netherite_ingot");
  });
  ["cobblestone", "basalt"].forEach((kind) => {
    upgradeLine((tier) => `ftbstuff:${tier}_${kind}_generator`, "stone", [
      ["iron", "minecraft:iron_ingot"],
      ["gold", "minecraft:gold_ingot"],
      ["diamond", "minecraft:diamond"],
      ["netherite", "minecraft:netherite_ingot"],
    ]);
  });
  ["door", "trapdoor"].forEach((kind) => {
    e.smithing(
      `supplementaries:netherite_${kind}`,
      templates.netherite,
      `supplementaries:gold_${kind}`,
      "minecraft:netherite_ingot"
    );
  });
});
