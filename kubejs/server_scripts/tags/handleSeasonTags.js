console.info("[SOCIETY] handleSeasonTags.js loaded");

// Remove tags
const stripTags = [
  "veggiesdelight:garlic_clove",
  "minecraft:apple",
  "pamhc2trees:lycheeitem",
  "pamhc2trees:bananaitem",
  "pamhc2trees:peachitem",
  "pamhc2trees:mangoitem",
  "atmospheric:orange",
  "pamhc2trees:plumitem",
  "pamhc2trees:pamdragonfruit",
  "pamhc2trees:starfruititem",
  "pamhc2trees:pampeach",
  "pamhc2trees:dragonfruititem",
  "pamhc2trees:plum_sapling",
  "pamhc2trees:pamapple",
  "pamhc2trees:pamlychee",
  "pamhc2trees:pamplum",
  "pamhc2trees:apple_sapling",
  "pamhc2trees:lychee_sapling",
  "pamhc2trees:cherry_sapling",
  "pamhc2trees:pamcherry",
  "pamhc2trees:pamorange",
  "pamhc2trees:pammango",
  "pamhc2trees:pambanana",
  "pamhc2trees:banana_sapling",
  "pamhc2trees:peach_sapling",
  "pamhc2trees:mango_sapling",
  "pamhc2trees:orange_sapling",
  "pamhc2trees:dragonfruit_sapling",
  "pamhc2trees:pamstarfruit",
  "pamhc2trees:starfruit_sapling",
  "pamhc2trees:cherryitem",
  "pamhc2trees:cinnamon_sapling",
  "pamhc2trees:cinnamonitem",
  "pamhc2trees:pamcinnamon",
  "vintagedelight:peanut",
  "vintagedelight:peanut_crop",
  "vintagedelight:gearo_berry",
  "vintagedelight:gearo_berry_bush",
  "brewery:hops_seeds",
  "pamhc2trees:orangeitem",
  "pamhc2trees:pampassionfruit",
  "pamhc2trees:passionfruit_sapling",
  "minecraft:potatoes",
  "minecraft:carrots",
  "vintagedelight:peanut_crop",
  "veggiesdelight:sweet_potato_crop",
  "farm_and_charm:onion_crop",
  "veggiesdelight:turnip_seeds",
  "veggiesdelight:turnip",
  "veggiesdelight:turnip_crop",
  "veggiesdelight:broccoli_seeds",
  "veggiesdelight:broccoli",
  "veggiesdelight:broccoli_crop",
  "veggiesdelight:cauliflower",
  "veggiesdelight:cauliflower_seeds",
  "veggiesdelight:cauliflower_crop",
  "veggiesdelight:sweet_potato_crop",
  "veggiesdelight:sweet_potato",
  "veggiesdelight:garlic_crop",
  "veggiesdelight:bellpepper_crop",
  "veggiesdelight:bellpepper",
  "veggiesdelight:bellpepper_seeds",
];
const stripSeasons = (e, item) => {
  e.remove("sereneseasons:summer_crops", "vintagedelight:cucumber_crop");
  e.remove("sereneseasons:summer_crops", "vintagedelight:cucumber_seeds");
  e.remove("sereneseasons:spring_crops", "vintagedelight:ghost_pepper_crop");
  e.remove("sereneseasons:spring_crops", "vintagedelight:ghost_pepper_seeds");
  e.remove("sereneseasons:spring_crops", item);
  e.remove("sereneseasons:summer_crops", item);
  e.remove("sereneseasons:autumn_crops", item);
  e.remove("sereneseasons:winter_crops", item);
};
ServerEvents.tags("item", (e) => {
  stripTags.forEach((item) => {
    stripSeasons(e, item);
  });
});

ServerEvents.tags("block", (e) => {
  stripTags.forEach((item) => {
    stripSeasons(e, item);
  });
});
const springCrops = [
  "society:salmonberry",
  "farm_and_charm:onion",
  "farm_and_charm:strawberry",
  "farm_and_charm:strawberry_crop",
  "farm_and_charm:strawberry_seeds",
  "farm_and_charm:lettuce",
  "farm_and_charm:lettuce_seeds",
  "herbalbrews:coffee_beans",
  "farm_and_charm:onion_crop",
  "farm_and_charm:lettuce_crop",
  "herbalbrews:coffee_plant",
  "farmersdelight:tomato",
  "farmersdelight:budding_tomatoes",
  "farmersdelight:tomatoes",
  "farmersdelight:tomato_seeds",
  "vintagedelight:gearo_berry",
  "vintagedelight:gearo_berry_bush",
  "vinery:cherry",
  "pamhc2trees:pamcherry",
  "pamhc2trees:lycheeitem",
  "pamhc2trees:cherry_sapling",
  "pamhc2trees:lychee_sapling",
  "pamhc2trees:pamlychee",
  "pamhc2trees:pampassionfruit",
  "atmospheric:passion_fruit",
  "pamhc2trees:passionfruit_sapling",
  "pamhc2trees:pamlemon",
  "pamhc2trees:lemon_sapling",
  "pamhc2trees:lemonitem",
  "society:ancient_fruit",
  "society:ancient_fruit_seed",
  "society:sparkpod",
  "society:sparkpod_seed",
  "society:tubabacco_leaf",
  "society:tubabacco_leaf_seed",
  "vintagedelight:cucumber",
  "vintagedelight:cucumber_crop",
  "vintagedelight:cucumber_seeds",
  "herbalbrews:yerba_mate_leaf",
  "herbalbrews:green_tea_leaf",
  "herbalbrews:tea_plant",
  "herbalbrews:tea_blossom",
  "herbalbrews:yerba_mate_plant",
  "veggiesdelight:cauliflower",
  "veggiesdelight:cauliflower_seeds",
  "veggiesdelight:cauliflower_crop",
  "veggiesdelight:garlic_crop",
  "veggiesdelight:garlic_seed",
  "veggiesdelight:garlic",
  "society:potato",
  "society:potato_seed",
  "society:carrot",
  "society:carrot_seed",
  "society:onion",
  "society:onion_seed",
  "veggiesdelight:turnip_seeds",
  "veggiesdelight:turnip",
  "veggiesdelight:turnip_crop",
  "vinery:savanna_grapes_red",
  "vinery:savanna_grapes_white",
  "vinery:savanna_grape_seeds_red",
  "vinery:savanna_grape_seeds_white",
  "vinery:red_grape_seeds",
  "vinery:red_grape",
  "vinery:white_grape_seeds",
  "vinery:white_grape",
  "nethervinery:crimson_grape_seeds",
  "nethervinery:warped_grape",
  "nethervinery:crimson_grape",
  "nethervinery:warped_grape_seeds",
  // External crops whose plant block already has this season in its own mod
  "kaleidoscope_cookery:fresh_tea_leaves",
  // The canonical tomato and its seed are spring crops, like the Farmer's Delight one
  "kaleidoscope_cookery:tomato_crop",
  "kaleidoscope_tavern:green_grape",
];

const summerCrops = [
  "minecraft:melon_slice",
  "society:boysenberry",
  "farm_and_charm:oat_crop",
  "farm_and_charm:corn_crop",
  "farm_and_charm:oat",
  "farm_and_charm:kernels",
  "farm_and_charm:corn",
  "society:blueberry",
  "society:blueberry_seed",
  "farm_and_charm:oat_seeds",
  "herbalbrews:rooibos_leaf",
  "herbalbrews:rooibos_plant",
  "beachparty:palm_sprout",
  "pamhc2trees:bananaitem",
  "pamhc2trees:peachitem",
  "atmospheric:orange",
  "pamhc2trees:mangoitem",
  "pamhc2trees:banana_sapling",
  "pamhc2trees:peach_sapling",
  "pamhc2trees:mango_sapling",
  "pamhc2trees:orange_sapling",
  "pamhc2trees:pambanana",
  "pamhc2trees:pampeach",
  "pamhc2trees:pammango",
  "pamhc2trees:pamorange",
  "pamhc2trees:pamlemon",
  "pamhc2trees:lemon_sapling",
  "pamhc2trees:lemonitem",
  "farmersdelight:rice_panicle",
  "farmersdelight:tomato",
  "farmersdelight:budding_tomatoes",
  "supplementaries:stick_tomatoes",
  "farmersdelight:tomatoes",
  "farmersdelight:tomato_seeds",
  "vintagedelight:ghost_pepper_seeds",
  "vintagedelight:ghost_pepper",
  "vintagedelight:ghost_pepper_crop",
  "society:ancient_fruit",
  "society:ancient_fruit_seed",
  "etcetera:cotton",
  "etcetera:cotton_flower",
  "etcetera:cotton_seeds",
  "brewery:hops",
  "brewery:hop_trellis_seed",
  "brewery:hop_trellis",
  "moreminecarts:glass_cactus",
  "atmospheric:aloe_vera",
  "atmospheric:aloe_kernels",
  "atmospheric:aloe_leaves",
  "atmospheric:yucca_branch",
  "atmospheric:yucca_bundle",
  "atmospheric:yucca_fruit",
  "atmospheric:yucca_sapling",
  "herbalbrews:yerba_mate_leaf",
  "herbalbrews:green_tea_leaf",
  "herbalbrews:tea_plant",
  "herbalbrews:yerba_mate_plant",
  "herbalbrews:tea_blossom",
  "veggiesdelight:bellpepper_crop",
  "veggiesdelight:bellpepper",
  "veggiesdelight:bellpepper_seeds",
  "veggiesdelight:zucchini",
  "veggiesdelight:zucchini_crop",
  "vinery:jungle_grapes_red",
  "vinery:jungle_grape_seeds_red",
  "vinery:jungle_grape_seeds_white",
  "vinery:jungle_grapes_white",
  "vinery:savanna_grapes_red",
  "vinery:savanna_grapes_white",
  "vinery:savanna_grape_seeds_red",
  "vinery:savanna_grape_seeds_white",
  // External crops whose plant block already has this season in its own mod
  "kaleidoscope_cookery:red_chili",
  "kaleidoscope_cookery:green_chili",
  "kaleidoscope_cookery:fresh_tea_leaves",
  "kaleidoscope_tavern:grape",
  "kaleidoscope_tavern:green_grape",
  "kaleidoscope_tavern:gold_grape",
  "youkaishomecoming:black_grape",
  "youkaishomecoming:white_grape",
];
const autumnCrops = [
  "society:cranberry",
  "society:cranberry_seed",
  "society:mossberry",
  "farm_and_charm:barley_crop",
  "farm_and_charm:corn_crop",
  "minecraft:beetroot",
  "farm_and_charm:kernels",
  "farm_and_charm:corn",
  "farm_and_charm:barley_seeds",
  "farm_and_charm:barley",
  "vintagedelight:peanut",
  "vintagedelight:peanut_crop",
  "farmersdelight:rice_panicle",
  "farmersdelight:cabbage",
  "farmersdelight:tomato",
  "farmersdelight:budding_tomatoes",
  "farmersdelight:tomatoes",
  "farmersdelight:tomato_seeds",
  "autumnity:foul_berries",
  "autumnity:tall_foul_berry_bush",
  "minecraft:apple",
  "pamhc2trees:pamapple",
  "pamhc2trees:plumitem",
  "pamhc2trees:pamplum",
  "pamhc2trees:apple_sapling",
  "pamhc2trees:plum_sapling",
  "society:ancient_fruit",
  "society:ancient_fruit_seed",
  "pamhc2trees:cinnamon_sapling",
  "pamhc2trees:cinnamonitem",
  "pamhc2trees:pamcinnamon",
  "herbalbrews:yerba_mate_leaf",
  "herbalbrews:green_tea_leaf",
  "herbalbrews:tea_plant",
  "herbalbrews:tea_blossom",
  "herbalbrews:yerba_mate_plant",
  "veggiesdelight:sweet_potato_crop",
  "veggiesdelight:sweet_potato",
  "society:eggplant",
  "society:eggplant_seed",
  "pamhc2trees:pampawpaw",
  "pamhc2trees:pawpaw_sapling",
  "pamhc2trees:pawpawitem",
  "pamhc2trees:hazelnut_sapling",
  "pamhc2trees:pamhazelnut",
  "pamhc2trees:hazelnutitem",
  "society:carrot",
  "society:carrot_seed",
  "society:peanut",
  "society:peanut_seed",
  "society:sweet_potato",
  "society:sweet_potato_seed",
  "veggiesdelight:broccoli_seeds",
  "veggiesdelight:broccoli",
  "veggiesdelight:broccoli_crop",
  "vinery:red_grape_seeds",
  "vinery:red_grape",
  "vinery:white_grape_seeds",
  "vinery:white_grape",
  "nethervinery:crimson_grape_seeds",
  "nethervinery:warped_grape",
  "nethervinery:crimson_grape",
  "nethervinery:warped_grape_seeds",
  // External crops whose plant block already has this season in its own mod
  "kaleidoscope_cookery:red_chili",
  "kaleidoscope_cookery:green_chili",
  "kaleidoscope_cookery:lettuce",
  "kaleidoscope_cookery:fresh_tea_leaves",
  "kaleidoscope_tavern:green_grape",
  "youkaishomecoming:pods",
];
const winterCrops = [
  "society:crystalberry",
  "farm_and_charm:barley_crop",
  "farm_and_charm:barley_seeds",
  "farm_and_charm:barley",
  "snowyspirit:ginger",
  "snowyspirit:ginger_flower",
  "quark:ancient_sapling",
  "farmersdelight:cabbage",
  "pamhc2trees:dragonfruit_sapling",
  "pamhc2trees:pamdragonfruit",
  "pamhc2trees:dragonfruititem",
  "pamhc2trees:cinnamon_sapling",
  "pamhc2trees:cinnamonitem",
  "pamhc2trees:pamcinnamon",
  "society:tubabacco_leaf",
  "society:tubabacco_leaf_seed",
  "atmospheric:kousa_sapling",
  "windswept:wild_berry_bush",
  "windswept:wild_berries",
  "vinery:taiga_grape_seeds_red",
  "vinery:taiga_grapes_red",
  "vinery:taiga_grapes_white",
  "vinery:taiga_grape_seeds_white",
  // External crops whose plant block already has this season in its own mod
  "kaleidoscope_tavern:ice_grape",
];
const allSeasonCrops = [
  // Biomes O' Plenty and Oh The Biomes We've Gone saplings ship their own season tags; in the
  // pack every modded sapling grows all year, like the ones below.
  "biomesoplenty:cypress_sapling",
  "biomesoplenty:dead_sapling",
  "biomesoplenty:empyreal_sapling",
  "biomesoplenty:fir_sapling",
  "biomesoplenty:flowering_oak_sapling",
  "biomesoplenty:hellbark_sapling",
  "biomesoplenty:jacaranda_sapling",
  "biomesoplenty:magic_sapling",
  "biomesoplenty:mahogany_sapling",
  "biomesoplenty:orange_maple_sapling",
  "biomesoplenty:origin_sapling",
  "biomesoplenty:palm_sapling",
  "biomesoplenty:pine_sapling",
  "biomesoplenty:rainbow_birch_sapling",
  "biomesoplenty:red_maple_sapling",
  "biomesoplenty:redwood_sapling",
  "biomesoplenty:snowblossom_sapling",
  "biomesoplenty:umbran_sapling",
  "biomesoplenty:willow_sapling",
  "biomesoplenty:yellow_maple_sapling",
  "biomeswevegone:araucaria_sapling",
  "biomeswevegone:baobab_sapling",
  "biomeswevegone:blue_enchanted_sapling",
  "biomeswevegone:blue_spruce_sapling",
  "biomeswevegone:brown_birch_sapling",
  "biomeswevegone:brown_zelkova_sapling",
  "biomeswevegone:cika_sapling",
  "biomeswevegone:cypress_sapling",
  "biomeswevegone:ebony_sapling",
  "biomeswevegone:fir_sapling",
  "biomeswevegone:green_enchanted_sapling",
  "biomeswevegone:holly_sapling",
  "biomeswevegone:indigo_jacaranda_sapling",
  "biomeswevegone:ironwood_sapling",
  "biomeswevegone:jacaranda_sapling",
  "biomeswevegone:mahogany_sapling",
  "biomeswevegone:maple_sapling",
  "biomeswevegone:orange_birch_sapling",
  "biomeswevegone:orange_spruce_sapling",
  "biomeswevegone:orchard_sapling",
  "biomeswevegone:palm_sapling",
  "biomeswevegone:palo_verde_sapling",
  "biomeswevegone:pine_sapling",
  "biomeswevegone:rainbow_eucalyptus_sapling",
  "biomeswevegone:red_birch_sapling",
  "biomeswevegone:red_spruce_sapling",
  "biomeswevegone:redwood_sapling",
  "biomeswevegone:silver_maple_sapling",
  "biomeswevegone:skyris_sapling",
  "biomeswevegone:spirit_sapling",
  "biomeswevegone:white_mangrove_sapling",
  "biomeswevegone:white_sakura_sapling",
  "biomeswevegone:willow_sapling",
  "biomeswevegone:witch_hazel_sapling",
  "biomeswevegone:yellow_birch_sapling",
  "biomeswevegone:yellow_sakura_sapling",
  "biomeswevegone:yellow_spruce_sapling",
  "biomeswevegone:yucca_sapling",
  "biomeswevegone:zelkova_sapling",
  "cluttered:willow_sapling",
  "cluttered:poplar_sapling",
  "cluttered:crabapple_sapling",
  "cluttered:sycamore_sapling",
  "cluttered:fluorescent_maple_sapling",
  "society:mana_fruit",
  "society:mana_fruit_crop",
  "atmospheric:laurel_sapling",
  "atmospheric:dry_laurel_sapling",
  "atmospheric:grimwood_sapling",
  "atmospheric:aspen_sapling",
  "atmospheric:green_aspen_sapling",
  "atmospheric:rosewood_sapling",
  "atmospheric:yucca_sapling",
  "atmospheric:morado_sapling",
  "autumnity:red_maple_sapling",
  "autumnity:yellow_maple_sapling",
  "autumnity:orange_maple_sapling",
  "autumnity:maple_sapling",
  "vinery:apple_tree_sapling",
  "vinery:dark_cherry_sapling",
  "quark:yellow_blossom_sapling",
  "quark:lavender_blossom_sapling",
  "quark:blue_blossom_sapling",
  "quark:orange_blossom_sapling",
  "meadow:pine_sapling",
  "quark:red_blossom_sapling",
  "pamhc2trees:starfruititem",
  "pamhc2trees:starfruit_sapling",
  "pamhc2trees:pamstarfruit",
  "vintagedelight:magic_peanut",
  "atmospheric:currant",
  "atmospheric:currant_stalk",
  "atmospheric:hanging_currant",
  "atmospheric:currant_seedling",
  "minecraft:chorus_flower",
  "minecraft:chorus_fruit",
  "minecraft:pale_oak_sapling",
  "botania_seeds:white_mystical_flower_seed",
  "botania_seeds:orange_mystical_flower_seed",
  "botania_seeds:magenta_mystical_flower_seed",
  "botania_seeds:light_blue_mystical_flower_seed",
  "botania_seeds:yellow_mystical_flower_seed",
  "botania_seeds:lime_mystical_flower_seed",
  "botania_seeds:pink_mystical_flower_seed",
  "botania_seeds:gray_mystical_flower_seed",
  "botania_seeds:light_gray_mystical_flower_seed",
  "botania_seeds:cyan_mystical_flower_seed",
  "botania_seeds:purple_mystical_flower_seed",
  "botania_seeds:blue_mystical_flower_seed",
  "botania_seeds:brown_mystical_flower_seed",
  "botania_seeds:green_mystical_flower_seed",
  "botania_seeds:red_mystical_flower_seed",
  "botania_seeds:black_mystical_flower_seed",
  "botania_seeds:white_mystical_flower_crop",
  "botania_seeds:orange_mystical_flower_crop",
  "botania_seeds:magenta_mystical_flower_crop",
  "botania_seeds:light_blue_mystical_flower_crop",
  "botania_seeds:yellow_mystical_flower_crop",
  "botania_seeds:lime_mystical_flower_crop",
  "botania_seeds:pink_mystical_flower_crop",
  "botania_seeds:gray_mystical_flower_crop",
  "botania_seeds:light_gray_mystical_flower_crop",
  "botania_seeds:cyan_mystical_flower_crop",
  "botania_seeds:purple_mystical_flower_crop",
  "botania_seeds:blue_mystical_flower_crop",
  "botania_seeds:brown_mystical_flower_crop",
  "botania_seeds:green_mystical_flower_crop",
  "botania_seeds:red_mystical_flower_crop",
  "botania_seeds:black_mystical_flower_crop",
];

ServerEvents.tags("item", (e) => {
  springCrops.forEach((crop) => {
    e.add("sereneseasons:spring_crops", crop);
  });
  summerCrops.forEach((crop) => {
    e.add("sereneseasons:summer_crops", crop);
  });
  autumnCrops.forEach((crop) => {
    e.add("sereneseasons:autumn_crops", crop);
  });
  winterCrops.forEach((crop) => {
    e.add("sereneseasons:winter_crops", crop);
  });
  allSeasonCrops.forEach((crop) => {
    e.add("sereneseasons:spring_crops", crop);
    e.add("sereneseasons:autumn_crops", crop);
    e.add("sereneseasons:summer_crops", crop);
    e.add("sereneseasons:winter_crops", crop);
  });
});

ServerEvents.tags("block", (e) => {
  springCrops.forEach((crop) => {
    // The strawberry plant is a block only as farm_and_charm:strawberry_crop (listed
    // in springCrops too); the bare item id stays in the item tags above.
    if (crop === "farm_and_charm:strawberry") return;
    e.add("sereneseasons:spring_crops", crop);
  });
  summerCrops.forEach((crop) => {
    e.add("sereneseasons:summer_crops", crop);
  });
  autumnCrops.forEach((crop) => {
    e.add("sereneseasons:autumn_crops", crop);
  });
  winterCrops.forEach((crop) => {
    e.add("sereneseasons:winter_crops", crop);
  });
  allSeasonCrops.forEach((crop) => {
    e.add("sereneseasons:spring_crops", crop);
    e.add("sereneseasons:autumn_crops", crop);
    e.add("sereneseasons:summer_crops", crop);
    e.add("sereneseasons:winter_crops", crop);
  });
});

// Bonus-only seasons for external crops whose plant grows all year or is a tree. The sale bonus
// (global.getSeasonalMultiplier) reads these tags too, so the crop follows its pack equivalent
// without a Serene Seasons tag, which would lock the block or show a false fertile season.
// See docs/context/decisions.md and conventions.md#hortas.
const bonusSeasonCrops = {
  spring: [
    "hearthandharvest:cherry",
    "farmersrespite:black_tea_leaves",
    "farmersrespite:green_tea_leaves",
    "farmersrespite:yellow_tea_leaves",
    "farmersrespite:tea_seeds",
    "farmersrespite:coffee_berries",
    "youkaishomecoming:udumbara_flower",
    "youkaishomecoming:udumbara_seeds",
  ],
  summer: [
    "hearthandharvest:blueberries",
    "biomeswevegone:blueberries",
    "hearthandharvest:raspberry",
    "hearthandharvest:sunflower_seeds",
    "culturaldelights:avocado",
    "minecraft:wheat",
    "farmersrespite:black_tea_leaves",
    "farmersrespite:green_tea_leaves",
    "farmersrespite:yellow_tea_leaves",
    "farmersrespite:tea_seeds",
  ],
  autumn: [
    "culturaldelights:white_eggplant",
    "biomeswevegone:green_apple",
    "minecraft:wheat",
    "windswept:chestnuts",
    "farmersrespite:black_tea_leaves",
    "farmersrespite:green_tea_leaves",
    "farmersrespite:yellow_tea_leaves",
    "farmersrespite:tea_seeds",
    "farmersrespite:rose_hips",
    "youkaishomecoming:mandrake_flower",
    "youkaishomecoming:mandrake_root",
  ],
};

ServerEvents.tags("item", (e) => {
  Object.keys(bonusSeasonCrops).forEach((season) => {
    bonusSeasonCrops[season].forEach((crop) => {
      e.add(`society:${season}_bonus_crops`, crop);
    });
  });
});

// Serene Seasons tags that mod jars changed in the 1.21.1 port. They are fixed here so each crop
// grows in the same seasons as in the 1.20.1 pack. See docs/context/decisions.md (2026-11-14).
// Hearth & Harvest 1.4 ships its own season tags; in the pack its plants grow all year, as with
// the 1.20.1 jar (no tags), and the sale bonus comes from bonusSeasonCrops.
const jarSeasonStrip = {
  block: [
    "hearthandharvest:blueberry_bush",
    "hearthandharvest:raspberry_bush",
    "hearthandharvest:crop_trellis",
    "hearthandharvest:cotton",
    "hearthandharvest:peanuts",
    "hearthandharvest:corn_stalk",
  ],
  item: [
    "hearthandharvest:blueberries",
    "hearthandharvest:raspberry",
    "hearthandharvest:peanut",
    "hearthandharvest:red_grapes",
    "hearthandharvest:green_grapes",
    "hearthandharvest:hops",
    "hearthandharvest:cotton_seeds",
    "hearthandharvest:corn_kernels",
  ],
};

// Youkai's Homecoming 4.x only generates its season tags in datagen and the jar ships none,
// so its crops grew all year. These are the values of the 1.20.1 jar.
const jarSeasonRestore = {
  block: {
    spring: ["youkaishomecoming:tea", "youkaishomecoming:cucumber"],
    summer: ["youkaishomecoming:coffea", "youkaishomecoming:red_grape"],
    autumn: ["youkaishomecoming:soybean"],
    winter: ["youkaishomecoming:redbean"],
  },
  item: {
    spring: ["youkaishomecoming:tea_seeds", "youkaishomecoming:cucumber_seeds"],
    summer: [
      "youkaishomecoming:green_coffee_bean",
      "youkaishomecoming:black_grape_seeds",
      "youkaishomecoming:white_grape_seeds",
      "youkaishomecoming:red_grape_seeds",
    ],
    autumn: ["youkaishomecoming:soybean"],
    winter: ["youkaishomecoming:redbean"],
  },
};

const applyJarSeasonFixes = (e, kind) => {
  jarSeasonStrip[kind].forEach((id) => {
    ["spring", "summer", "autumn", "winter"].forEach((season) => {
      e.remove(`sereneseasons:${season}_crops`, id);
    });
  });
  Object.keys(jarSeasonRestore[kind]).forEach((season) => {
    jarSeasonRestore[kind][season].forEach((id) => {
      e.add(`sereneseasons:${season}_crops`, id);
    });
  });
};

ServerEvents.tags("block", (e) => applyJarSeasonFixes(e, "block"));
ServerEvents.tags("item", (e) => applyJarSeasonFixes(e, "item"));
