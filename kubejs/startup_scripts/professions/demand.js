// Weekly demand products per profession trade. The block between the markers is generated;
// edit tools/pack_tools/gen_weekly_demand.py instead of this block.
// BEGIN GENERATED WEEKLY_DEMAND (tools/pack_tools/gen_weekly_demand.py)
global.WEEKLY_DEMAND = {
  farmer: ["society:pickled_carrot", "society:pickled_bellpepper", "society:pickled_eggplant", "society:pickled_cauliflower", "society:melon_preserves", "society:onion_preserves", "society:strawberry_preserves", "society:pumpkin_preserves"],
  rancher: ["meadow:grain_cheese_slice", "society:turkey_mayonnaise", "society:large_duck_mayonnaise", "meadow:goat_cheese_slice", "society:large_turkey_mayonnaise", "meadow:buffalo_cheese_wheel", "society:petrified_mayonnaise", "society:flamingo_mayonnaise"],
  fisher: ["aquaculture:carp", "aquaculture:pink_salmon", "aquaculture:gar", "aquaculture:boulti", "aquaculture:tuna", "unusualfishmod:raw_triple_twirl_pleco", "aquaculture:capitaine", "aquaculture:pacific_halibut"],
  winemaker: ["brewery:whiskey_smokey_reverie", "brewery:whiskey_highland_hearth", "nethervinery:ghastly_grenache", "vinery:bolvar_wine", "society:starcardi", "vinery:chenet_wine", "vinery:noir_wine", "vinery:lilitu_wine"],
  cook: ["bakery:strawberry_cupcake", "crabbersdelight:coral_crunch", "minecraft:cooked_rabbit", "veggiesdelight:broccoli_salad", "bakery:grilled_bacon_sandwich", "candlelight:roastbeef_with_glazed_carrots", "farmersdelight:vegetable_soup", "vintagedelight:stuffed_burrito"],
  blacksmith: ["minecraft:copper_block", "minecraft:iron_block", "create:zinc_block", "create:brass_block", "minecraft:gold_block", "mapperbase:steel_block", "etcetera:bismuth_block", "oreganized:electrum_block"],
  scavenger: ["betterarcheology:artifact_shards", "minecraft:nautilus_shell", "minecraft:skull_pottery_sherd", "betterarcheology:vase", "minecraft:plenty_pottery_sherd", "minecraft:totem_of_undying", "minecraft:goat_horn", "betterarcheology:unidentified_artifact"],
};
// END GENERATED WEEKLY_DEMAND

// Demand of the week: stateless, one product per trade and in-game week. The
// step of 3 over 8 products visits all of them and never repeats back to back.
// weeklyDemand(level, id, offset): item id of the trade, offset in weeks.
// weeklyDemandDecree(level, id): id of the Bountiful decree of that product.
// weeklyDemandMultiplier(itemId, stages, level): sale factor, 1 out of demand.
global.DEMAND_BONUS = 1.15;
global.DEMAND_BONUS_PROFESSION = 1.25;

const demandWeek = (level) => Math.floor(Number(global.getDay(level)) / 7);

const demandIndex = (level, id, offset) => {
  let size = global.WEEKLY_DEMAND[id].length;
  return ((demandWeek(level) + (offset || 0)) * 3 + global.professionIds.indexOf(id)) % size;
};

global.weeklyDemand = (level, id, offset) => String(global.WEEKLY_DEMAND[id][demandIndex(level, id, offset)]);

global.weeklyDemandDecree = (level, id) => `demand_${id}_${demandIndex(level, id, 0) + 1}`;

// Trade whose contract a player without a profession sees this week.
global.weeklyDemandOpenTrade = (level) => global.professionIds[demandWeek(level) % global.professionIds.length];

global.weeklyDemandMultiplier = (itemId, stages, level) => {
  let trade;
  if (!level) return 1;
  trade = global.professionIds.find((id) => global.weeklyDemand(level, id, 0) === String(itemId));
  if (!trade) return 1;
  return String(stages).includes(global.professionStage(trade)) ? global.DEMAND_BONUS_PROFESSION : global.DEMAND_BONUS;
};
