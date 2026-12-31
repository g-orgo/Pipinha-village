console.info("[SOCIETY] husbandryDefinitions.js loaded");

global.birdEggs = {
  "minecraft:chicken": "minecraft:egg",
  "untitledduckmod:duck": "untitledduckmod:duck_egg",
  "untitledduckmod:goose": "untitledduckmod:goose_egg",
  "autumnity:turkey": "autumnity:turkey_egg",
};

// What the Magic Shears give when the kill loot table of the animal comes out empty, because the animal
// has no drop at all or because the roll gave nothing: [item, max count], from 1 to max. The kill itself
// never uses this. An animal that is not here gets a drop by its kind (global.getMagicShearsFallback).
global.magicShearsDrops = {
  // No drop when killed
  "minecraft:allay": ["minecraft:amethyst_shard", 1],
  "minecraft:armadillo": ["minecraft:armadillo_scute", 1],
  "minecraft:axolotl": ["minecraft:clay_ball", 2],
  "minecraft:bat": ["minecraft:bone_meal", 1],
  "minecraft:bee": ["minecraft:honeycomb", 2],
  "minecraft:camel": ["minecraft:leather", 2],
  "minecraft:fox": ["minecraft:rabbit_hide", 1],
  "minecraft:frog": ["minecraft:slime_ball", 2],
  "minecraft:happy_ghast": ["minecraft:ghast_tear", 1],
  "minecraft:ocelot": ["minecraft:string", 2],
  "minecraft:sniffer": ["minecraft:moss_block", 2],
  "minecraft:tadpole": ["minecraft:slime_ball", 1],
  "minecraft:wolf": ["minecraft:bone", 3],
  "quark:shiba": ["minecraft:bone", 3],
  "quark:toretoise": ["minecraft:flint", 2],
  "rottencreatures:hunter_wolf": ["minecraft:bone", 3],
  "buzzier_bees:grizzly_bear": ["minecraft:salmon", 2],
  "windswept:frostbiter": ["society:frozen_tear", 1],
  "wildernature:hedgehog": ["minecraft:brown_mushroom", 2],
  "wildernature:lion": ["minecraft:leather", 2],
  "wildernature:scorpion": ["minecraft:spider_eye", 1],
  "wildernature:termite": ["minecraft:stick", 2],
  "vinery:mule": ["minecraft:leather", 2],
  "longwings:butterfly": ["minecraft:pink_petals", 2],
  "longwings:moth": ["minecraft:string", 2],
  "crittersandcompanions:dumbo_octopus": ["minecraft:ink_sac", 2],
  "crittersandcompanions:ferret": ["minecraft:rabbit_hide", 1],
  "crittersandcompanions:ladybug": ["minecraft:red_dye", 2],
  "crittersandcompanions:leaf_insect": ["minecraft:oak_leaves", 3],
  "crittersandcompanions:otter": ["minecraft:cod", 1],
  "crittersandcompanions:red_panda": ["minecraft:bamboo", 3],
  "crittersandcompanions:roly_poly": ["minecraft:clay_ball", 2],
  "crittersandcompanions:sea_bunny": ["minecraft:slime_ball", 2],
  "crittersandcompanions:snail": ["autumnity:snail_goo", 2],
  "crittersandcompanions:stag_beetle": ["society:sap", 2],
  "crittersandcompanions:stick_bug": ["minecraft:stick", 3],
  "crittersandcompanions:weevil": ["minecraft:wheat_seeds", 3],
  "faunaandorchestra:beaver": ["minecraft:stick", 3],
  "faunaandorchestra:butterfly": ["minecraft:pink_petals", 2],
  "faunaandorchestra:emperor_penguin": ["faunaandorchestra:penguin_feather", 1],
  "faunaandorchestra:lemur": ["pamhc2trees:bananaitem", 1],
  "faunaandorchestra:macaw": ["faunaandorchestra:macaw_feather", 1],
  "faunaandorchestra:madame_butterfly": ["minecraft:pink_petals", 3],
  "faunaandorchestra:mantis": ["faunaandorchestra:mantis_claw", 1],
  "faunaandorchestra:penguin": ["faunaandorchestra:penguin_feather", 1],
  "faunaandorchestra:quirky_frog": ["minecraft:slime_ball", 2],
  "faunaandorchestra:red_panda": ["minecraft:bamboo", 3],
  "faunaandorchestra:sea_lion": ["minecraft:cod", 1],
  "unusualfishmod:blackcap_snail": ["autumnity:snail_shell_piece", 2],
  "unusualfishmod:brick_snail": ["autumnity:snail_shell_piece", 2],
  "unusualfishmod:celestial": ["minecraft:glowstone_dust", 2],
  "unusualfishmod:clownthorn_shark": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:coral_skrimp": ["crabbersdelight:shrimp", 2],
  "unusualfishmod:deep_crawler": ["quark:crab_leg", 1],
  "unusualfishmod:freshwater_mantis": ["crabbersdelight:shrimp", 2],
  "unusualfishmod:frostyfin": ["unusualfishmod:raw_frosty_fin", 1],
  "unusualfishmod:jungleshark": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:kalappa": ["quark:crab_leg", 1],
  "unusualfishmod:muddytop": ["autumnity:snail_shell_piece", 2],
  "unusualfishmod:rhino_tetra": ["unusualfishmod:raw_rhino_tetra", 1],
  "unusualfishmod:roughback_guitarfish": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:sea_mosquito": ["minecraft:spider_eye", 1],
  "unusualfishmod:sea_pancake": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:sea_spider": ["minecraft:string", 2],
  "unusualfishmod:skipper": ["minecraft:bone_meal", 1],
  "unusualfishmod:spoon_shark": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:squoddle": ["minecraft:ink_sac", 2],
  "unusualfishmod:stout_bichir": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:tiger_puffer": ["minecraft:pufferfish", 1],
  "unusualfishmod:tribble": ["minecraft:bone_meal", 1],
  "unusualfishmod:volt_angler": ["unusualfishmod:unusual_fillet", 1],
  "unusualfishmod:wizard_jelly": ["aquaculture:jellyfish", 1],
  "unusualfishmod:zebra_cornetfish": ["unusualfishmod:unusual_fillet", 1],
  // The kill roll can come out empty: the common drop of the animal, never the rare one
  "minecraft:cat": ["minecraft:string", 1],
  "minecraft:dolphin": ["minecraft:cod", 1],
  "minecraft:donkey": ["minecraft:leather", 1],
  "minecraft:goat": ["windswept:goat", 1],
  "minecraft:horse": ["minecraft:leather", 1],
  "minecraft:llama": ["minecraft:leather", 1],
  "minecraft:mule": ["minecraft:leather", 1],
  "minecraft:nautilus": ["minecraft:kelp", 2],
  "minecraft:polar_bear": ["minecraft:cod", 1],
  "minecraft:skeleton_horse": ["minecraft:bone", 1],
  "minecraft:trader_llama": ["minecraft:leather", 1],
  "minecraft:turtle": ["minecraft:seagrass", 1],
  "minecraft:zombie_horse": ["minecraft:rotten_flesh", 1],
  "minecraft:zombie_nautilus": ["minecraft:rotten_flesh", 1],
  "autumnity:snail": ["autumnity:snail_goo", 1],
  "crittersandcompanions:dragonfly": ["minecraft:string", 1],
  "crittersandcompanions:jumping_spider": ["minecraft:spider_eye", 1],
  "crittersandcompanions:shima_enaga": ["minecraft:feather", 1],
  "hearthandharvest:crow": ["hearthandharvest:crow_feather", 1],
  "wildernature:giraffe": ["wildernature:thick_leather", 1],
  "wildernature:raccoon": ["aquaculture:fish_bones", 1],
  "wildernature:squirrel": ["pamhc2trees:hazelnutitem", 1],
};

const truffleForage = [
  {
    item: "society:truffle",
    countMult: 1,
    chance: 0.3,
    minHearts: 1,
    hasQuality: true,
    stage: {
      name: "triple_truffle",
      locale: "Triple Truffle",
      newCountMult: 3,
    },
  },
];

const fineWoolForage = [
  {
    item: "society:fine_wool",
    countMult: 1,
    chance: 0.5,
    minHearts: 1,
    hasQuality: true,
  },
];

global.husbandryForagingDefinitions = [
  { animal: "minecraft:pig", forages: truffleForage },
  { animal: "snowpig:snow_pig", forages: truffleForage },
  {
    animal: "minecraft:mooshroom",
    forages: [
      {
        item: "society:truffle",
        countMult: 1,
        chance: 0.3,
        minHearts: 1,
        hasQuality: true,
        stage: {
          name: "triple_truffle",
          locale: "Triple Truffle",
          newCountMult: 3,
        },
      },
      {
        itemPool: [
          "tanukidecor:brown_mushroom_log_stool",
          "tanukidecor:red_mushroom_log_stool",
          "tanukidecor:brown_mushroom_stool",
          "tanukidecor:red_mushroom_stool",
        ],
        countMult: 1,
        chance: 0.04,
        minHearts: 8,
      },
    ],
  },

  { animal: "minecraft:sheep", forages: fineWoolForage },
  { animal: "meadow:wooly_sheep", forages: fineWoolForage },
  {
    animal: "snuffles:snuffle",
    forages: [
      {
        item: "society:fine_wool",
        countMult: 1,
        chance: 0.5,
        minHearts: 1,
        hasQuality: true,
      },
      {
        item: "species:frozen_hair",
        countMult: 4,
        chance: 0.2,
        minHearts: 7,
      },
    ],
  },
  {
    animal: "wildernature:minisheep",
    forages: [
      {
        item: "society:fine_wool",
        countMult: 1,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "society:no_name_for_the_sheep",
        countMult: 1,
        chance: 0.01,
        minHearts: 1,
      },
    ],
  },
  {
    animal: "minecraft:rabbit",
    forages: [
      {
        item: "society:fine_wool",
        countMult: 1,
        chance: 0.33,
        minHearts: 1,
        hasQuality: true,
        stage: { name: "coopmaster", locale: "Coopmaster", newCountMult: 2 },
      },
      {
        item: "minecraft:rabbit_foot",
        countMult: 1,
        chance: 0.16,
        minHearts: 5,
        hasQuality: true,
        stage: { name: "coopmaster", locale: "Coopmaster", newCountMult: 2 },
      },
      {
        item: "wildernature:bunny_stalker_banner",
        countMult: 1,
        chance: 0.01,
        minHearts: 10,
      },
    ],
  },
  {
    animal: "buzzier_bees:moobloom",
    forages: [
      {
        item: "betterarcheology:growth_totem",
        countMult: 1,
        chance: 0.05,
        minHearts: 10,
      },
    ],
  },
  {
    animal: "autumnity:snail",
    forages: [
      {
        item: "autumnity:snail_shell_piece",
        countMult: 2,
        chance: 1,
        minHearts: 1,
      },
      {
        item: "farm_and_charm:strawberry",
        countMult: 5,
        chance: 1,
        minHearts: 6,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "minecraft:sniffer",
    forages: [
      {
        item: "betterarcheology:artifact_shards",
        countMult: 6,
        chance: 1,
        minHearts: 2,
      },
      {
        item: "minecraft:sniffer_egg",
        countMult: 1,
        chance: 0.25,
        minHearts: 5,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "species:goober",
    forages: [
      {
        item: "species:petrified_egg",
        countMult: 1,
        chance: 0.25,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "species:cruncher",
    forages: [
      {
        item: "society:scavenged_food_bag",
        countMult: 1,
        chance: 0.4,
        minHearts: 1
      },
      {
        item: "etcetera:raw_bismuth",
        countMult: 4,
        chance: 0.25,
        minHearts: 5
      },
      {
        item: "quark:dragon_scale",
        countMult: 1,
        chance: 0.04,
        minHearts: 7,
        hasQuality: true,
      },
      {
        item: "species:cruncher_egg",
        countMult: 1,
        chance: 0.15,
        minHearts: 8,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "minecraft:panda",
    forages: [
      {
        itemPool: [
          "pamhc2trees:mangoitem",
          "atmospheric:orange",
          "pamhc2trees:peachitem",
          "pamhc2trees:pawpawitem",
          "pamhc2trees:bananaitem",
        ],
        countMult: 2,
        chance: 0.75,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "crittersandcompanions:red_panda",
    forages: [
      {
        item: "society:ruby",
        countMult: 3,
        chance: 0.3,
        minHearts: 1,
      },
      {
        item: "society:pristine_ruby",
        countMult: 1,
        chance: 0.1,
        minHearts: 10,
      },
    ],
  },
  {
    animal: "wildernature:squirrel",
    forages: [
      {
        item: "pamhc2trees:hazelnutitem",
        countMult: 4,
        chance: 0.25,
        minHearts: 6,
        hasQuality: true,
      },
      {
        itemPool: [
          "society:salmonberry",
          "society:boysenberry",
          "society:cranberry",
          "society:crystalberry",
        ],
        countMult: 16,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "wildernature:deer",
    forages: [
      {
        itemPool: [
          "society:dried_sweet_berries",
          "society:dried_foul_berries",
          "society:dried_blueberry",
          "society:dried_strawberry",
          "society:dried_gearo_berry",
          "society:dried_glow_berries",
        ],
        countMult: 6,
        chance: 0.25,
        minHearts: 1,
      },
    ],
  },
  {
    animal: "wildernature:raccoon",
    forages: [
      {
        itemPool: [
          "furniture:trash_bag",
          "society:scavenged_food_bag",
          "vinery:rotten_cherry",
          "farmersdelight:rotten_tomato",
          "aquaculture:tin_can",
          "society:artifact_trove",
        ],
        countMult: 1,
        chance: 0.5,
        minHearts: 1,
      },
    ],
  },
  {
    animal: "minecraft:frog",
    forages: [
      {
        item: "society:sap",
        countMult: 8,
        chance: 0.3,
        minHearts: 1,
      },
      {
        item: "crabbersdelight:raw_frog_leg",
        countMult: 4,
        chance: 0.1,
        minHearts: 5,
        hasQuality: true,
      },
      {
        item: "society:ribbit_gadget",
        countMult: 1,
        chance: 0.05,
        minHearts: 7,
      },
      {
        itemPool: [
          "minecraft:ochre_froglight",
          "minecraft:verdant_froglight",
          "minecraft:pearlescent_froglight",
        ],
        countMult: 8,
        chance: 0.25,
        minHearts: 5,
      },
    ],
  },
  {
    animal: "atmospheric:cochineal",
    forages: [
      {
        item: "atmospheric:carmine_husk",
        countMult: 8,
        chance: 1,
        minHearts: 1,
      },
      {
        item: "pamhc2trees:dragonfruititem",
        countMult: 4,
        chance: 0.5,
        minHearts: 6,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "minecraft:squid",
    forages: [
      {
        item: "crabbersdelight:raw_squid_tentacles",
        countMult: 1,
        chance: 0.2,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "supplementaries:antique_ink",
        countMult: 1,
        chance: 0.1,
        minHearts: 8,
      },
    ],
  },
  {
    animal: "minecraft:glow_squid",
    forages: [
      {
        item: "crabbersdelight:raw_glow_squid_tentacles",
        countMult: 1,
        chance: 0.1,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "society:legendary_ink",
        countMult: 1,
        chance: 0.1,
        minHearts: 8,
      },
    ],
  },
  {
    animal: "minecraft:chicken",
    forages: [
      {
        item: "minecraft:egg",
        countMult: 1,
        chance: 1,
        minHearts: 0,
        hasQuality: true,
        tamedOnly: true,
        petOnly: true,
      },
      {
        item: "society:large_egg",
        countMult: 1,
        chance: 1,
        minHearts: 4,
        hasQuality: true,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "untitledduckmod:duck",
    forages: [
      {
        item: "untitledduckmod:duck_egg",
        countMult: 1,
        chance: 1,
        minHearts: 0,
        hasQuality: true,
        tamedOnly: true,
        petOnly: true,
      },
      {
        item: "society:large_duck_egg",
        countMult: 1,
        chance: 1,
        minHearts: 4,
        hasQuality: true,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "untitledduckmod:goose",
    forages: [
      {
        item: "untitledduckmod:goose_egg",
        countMult: 1,
        chance: 1,
        minHearts: 0,
        hasQuality: true,
        tamedOnly: true,
        petOnly: true,
      },
      {
        item: "society:large_goose_egg",
        countMult: 1,
        chance: 1,
        minHearts: 4,
        hasQuality: true,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "autumnity:turkey",
    forages: [
      {
        item: "autumnity:turkey_egg",
        countMult: 1,
        chance: 1,
        minHearts: 0,
        hasQuality: true,
        tamedOnly: true,
        petOnly: true,
      },
      {
        item: "society:large_turkey_egg",
        countMult: 1,
        chance: 1,
        minHearts: 4,
        hasQuality: true,
        tamedOnly: true,
      },
      {
        item: "windswept:elder_feather",
        countMult: 1,
        chance: 0.2,
        minHearts: 8,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "species:wraptor",
    forages: [
      {
        item: "species:wraptor_egg",
        countMult: 2,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "wildernature:flamingo",
    forages: [
      {
        item: "society:flamingo_egg",
        countMult: 1,
        chance: 1,
        minHearts: 1,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "wildernature:penguin",
    forages: [
      {
        item: "society:penguin_egg",
        countMult: 1,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "windswept:frostbiter",
    forages: [
      {
        item: "windswept:frozen_branch",
        countMult: 1,
        chance: 0.15,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "betterarcheology:artifact_shards",
        countMult: 12,
        chance: 1,
        minHearts: 10,
      },
    ],
  },
  {
    animal: "minecraft:bat",
    forages: [
      {
        item: "pamhc2trees:plumitem",
        countMult: 2,
        chance: 0.15,
        minHearts: 4,
        hasQuality: true,
      },
      {
        item: "atmospheric:passion_fruit",
        countMult: 2,
        chance: 0.10,
        minHearts: 8,
        hasQuality: true,
      },
      {
        itemPool: [
          "minecraft:apple",
          "pamhc2trees:lycheeitem",
          "pamhc2trees:bananaitem",
        ],
        countMult: 3,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "crittersandcompanions:shima_enaga",
    forages: [
      {
        item: "atmospheric:currant",
        countMult: 8,
        chance: 1,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "vinery:cherry",
        countMult: 1,
        chance: 0.65,
        minHearts: 4,
        hasQuality: true,
      },
      {
        item: "society:mossberry",
        countMult: 1,
        chance: 0.1,
        minHearts: 10,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "minecraft:turtle",
    forages: [
      {
        item: "minecraft:turtle_egg",
        countMult: 2,
        chance: 0.25,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "crittersandcompanions:dragonfly_wing",
        countMult: 1,
        chance: 0.1,
        minHearts: 9,
      },
      {
        item: "pamhc2trees:starfruititem",
        countMult: 3,
        chance: 0.12,
        minHearts: 10,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "minecraft:cow",
    forages: [
      {
        item: "farm_and_charm:fertilizer",
        countMult: 2,
        chance: 0.5,
        minHearts: 1,
        hasQuality: false,
      },
      {
        item: "farm_and_charm:fertilizer",
        countMult: 4,
        chance: 0.5,
        minHearts: 8,
        hasQuality: false,
      },
    ],
  },
  {
    animal: "minecraft:goat",
    forages: [
      {
        item: "minecraft:amethyst_shard",
        countMult: 2,
        chance: 0.3,
        minHearts: 2,
        hasQuality: false,
      },
      {
        item: "minecraft:amethyst_shard",
        countMult: 4,
        chance: 0.3,
        minHearts: 9,
        hasQuality: false,
      },
    ],
  },
  {
    animal: "meadow:water_buffalo",
    forages: [
      {
        item: "meadow:alpine_salt",
        countMult: 2,
        chance: 0.4,
        minHearts: 1,
        hasQuality: false,
      },
      {
        item: "meadow:alpine_salt",
        countMult: 4,
        chance: 0.4,
        minHearts: 8,
        hasQuality: false,
      },
    ],
  },
  {
    animal: "meadow:wooly_cow",
    forages: [
      {
        item: "society:fine_wool",
        countMult: 1,
        chance: 0.25,
        minHearts: 1,
        hasQuality: true,
      },
    ],
  },
  {
    animal: "wildernature:bison",
    forages: [
      {
        item: "society:fine_wool",
        countMult: 1,
        chance: 0.2,
        minHearts: 2,
        hasQuality: true,
      },
      {
        item: "minecraft:leather",
        countMult: 3,
        chance: 0.3,
        minHearts: 7,
        hasQuality: false,
      },
    ],
  },
  {
    animal: "etcetera:chapple",
    forages: [
      {
        item: "minecraft:apple",
        countMult: 2,
        chance: 0.5,
        minHearts: 1,
        hasQuality: false,
      },
      {
        item: "minecraft:golden_apple",
        countMult: 1,
        chance: 0.1,
        minHearts: 9,
        hasQuality: false,
      },
    ],
  },
  // Daily finds of the pets that are not farm animals (global.petTraits.dailyFinds): only a tamed one,
  // on the first petting of the day. More hearts unlock more rolls.
  {
    animal: "hearthandharvest:crow",
    forages: [
      {
        item: "minecraft:gold_nugget",
        countMult: 3,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:gold_nugget",
        countMult: 6,
        chance: 0.5,
        minHearts: 8,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:emerald",
        countMult: 1,
        chance: 0.2,
        minHearts: 10,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "minecraft:bee",
    forages: [
      {
        item: "minecraft:honeycomb",
        countMult: 2,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:honey_bottle",
        countMult: 1,
        chance: 0.5,
        minHearts: 8,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "minecraft:fox",
    forages: [
      {
        item: "minecraft:sweet_berries",
        countMult: 4,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:rabbit_hide",
        countMult: 2,
        chance: 0.4,
        minHearts: 7,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:rabbit_foot",
        countMult: 1,
        chance: 0.15,
        minHearts: 10,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "minecraft:armadillo",
    forages: [
      {
        item: "minecraft:armadillo_scute",
        countMult: 1,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:armadillo_scute",
        countMult: 2,
        chance: 0.5,
        minHearts: 9,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "wildernature:hedgehog",
    forages: [
      {
        itemPool: ["minecraft:brown_mushroom", "minecraft:red_mushroom"],
        countMult: 2,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "wildernature:beaver",
    forages: [
      {
        itemPool: ["minecraft:oak_log", "minecraft:birch_log", "minecraft:spruce_log"],
        countMult: 4,
        chance: 0.6,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "crittersandcompanions:otter",
    forages: [
      {
        item: "crittersandcompanions:clam",
        countMult: 1,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "crabbersdelight:pearl",
        countMult: 1,
        chance: 0.25,
        minHearts: 9,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "crittersandcompanions:stick_bug",
    forages: [
      {
        item: "minecraft:stick",
        countMult: 8,
        chance: 0.6,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:apple",
        countMult: 2,
        chance: 0.4,
        minHearts: 8,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "crittersandcompanions:leaf_insect",
    forages: [
      {
        itemPool: ["minecraft:oak_sapling", "minecraft:birch_sapling", "minecraft:cherry_sapling"],
        countMult: 2,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "faunaandorchestra:butterfly",
    forages: [
      {
        itemPool: ["minecraft:poppy", "minecraft:dandelion", "minecraft:cornflower", "minecraft:allium"],
        countMult: 3,
        chance: 0.6,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "youkaishomecoming:boar",
    forages: [
      {
        item: "society:truffle",
        countMult: 1,
        chance: 0.3,
        minHearts: 2,
        hasQuality: true,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "youkaishomecoming:crab",
    forages: [
      {
        item: "minecraft:clay_ball",
        countMult: 4,
        chance: 0.6,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "minecraft:nautilus_shell",
        countMult: 1,
        chance: 0.15,
        minHearts: 9,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
  {
    animal: "crabbersdelight:crab",
    forages: [
      {
        item: "crabbersdelight:clam",
        countMult: 1,
        chance: 0.5,
        minHearts: 2,
        hasQuality: false,
        tamedOnly: true,
      },
      {
        item: "crabbersdelight:pearl",
        countMult: 1,
        chance: 0.25,
        minHearts: 8,
        hasQuality: false,
        tamedOnly: true,
      },
    ],
  },
];

const cowMilk = { sm: "society:milk", lg: "society:large_milk" };

const sheepMilk = { sm: "society:sheep_milk", lg: "society:large_sheep_milk" };

global.husbandryMilkingDefinitions = [
  { animal: "minecraft:cow", cooldown: 1, milk: cowMilk },
  { animal: "minecraft:mooshroom", cooldown: 1, milk: cowMilk },
  {
    animal: "buzzier_bees:moobloom",
    cooldown: 1,
    milk: { sm: "society:amethyst_milk", lg: "society:large_amethyst_milk" },
  },
  { animal: "meadow:wooly_cow", warped: false, cooldown: 1, milk: cowMilk },
  {
    animal: "meadow:wooly_cow",
    warped: true,
    cooldown: 2,
    milk: { sm: "society:warped_milk", lg: "society:large_warped_milk" },
  },
  { animal: "minecraft:sheep", cooldown: 2, milk: sheepMilk },
  { animal: "meadow:wooly_sheep", cooldown: 2, milk: sheepMilk },
  { animal: "wildernature:minisheep", cooldown: 2, milk: sheepMilk },
  {
    animal: "minecraft:goat",
    cooldown: 1,
    milk: { sm: "society:goat_milk", lg: "society:large_goat_milk" },
  },
  {
    animal: "meadow:water_buffalo",
    cooldown: 1,
    milk: { sm: "society:buffalo_milk", lg: "society:large_buffalo_milk" },
  },
  {
    animal: "wildernature:bison",
    cooldown: 1,
    milk: { sm: "society:buffalo_milk", lg: "society:large_buffalo_milk" },
  },
  {
    cooldown: 1,
    milk: { sm: "society:tri_bull_milk", lg: "society:large_tri_bull_milk" },
  },
  {
    animal: "minecraft:squid",
    cooldown: 1,
    milk: { sm: "minecraft:ink_sac", lg: "minecraft:ink_sac" },
  },
  {
    animal: "minecraft:glow_squid",
    cooldown: 1,
    milk: { sm: "minecraft:glow_ink_sac", lg: "minecraft:glow_ink_sac" },
  },
  {
    animal: "species:mammutilation",
    cooldown: 2,
    milk: { sm: "species:ichor_bottle", lg: "species:ichor_bottle" },
  },
  {
    animal: "windswept:frostbiter",
    cooldown: 1,
    milk: cowMilk,
  },
];

global.petGifts = [
  { animal: "buzzier_bees:grizzly_bear", gifts: ["society:beemonican_seal"] },
  {
    animal: "minecraft:wolf",
    gifts: ["simplehats:longfoxears", "betterarcheology:wolf_fossil"],
  },
  {
    animal: "minecraft:cat",
    gifts: ["simplehats:nekoears", "betterarcheology:ocelot_fossil"],
  },
  { animal: "quark:foxhound", gifts: ["simplehats:fireworks"] },
  { animal: "quark:shiba", gifts: ["simplehats:eevee_ears"] },
  { animal: "minecraft:allay", gifts: ["simplehats:chi_ears"] },
  { animal: "minecraft:horse", gifts: ["minecraft:saddle"] },
  { animal: "minecraft:polar_bear", gifts: ["simplehats:teddy_bear"] },
  { animal: "wildernature:hedgehog", gifts: ["simplehats:sonichood"] },
  {
    animal: "wildernature:red_wolf",
    gifts: ["betterarcheology:wolf_fossil", "wildernature:wolf_trapper_banner"],
  },
  { animal: "wildernature:owl", gifts: ["tanukidecor:owl_clock"] },
  { animal: "wildernature:dog", gifts: ["betterarcheology:sheep_fossil"] },
  {
    animal: "minecraft:axolotl",
    gifts: ["simplehats:axolotl_on_head", "beachparty:rubber_ring_axolotl"],
  },
  {
    animal: "crittersandcompanions:ferret",
    gifts: ["crittersandcompanions:jumping_spider_spawn_egg"],
  }
];
