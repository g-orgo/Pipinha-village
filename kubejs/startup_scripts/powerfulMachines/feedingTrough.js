console.info("[SOCIETY] feedingTrough.js loaded");
const FEEDING_TROUGH_DEBUG = true;

const feedFunction = (
  level,
  animal,
  day,
  inventory,
  hasAnimalFeed,
  hasCandiedFeed,
  hasManaFeed
) => {
  let data = animal.persistentData;
  let ageLastFed = data.getInt("ageLastFed");
  let fed = false;
  let didFeed = false;
  let boost = 0;
  // An animal with no record yet has not eaten today. Same base day as initializeFarmAnimal: marking it as
  // fed here, even with an empty trough, made the feed in the player's hand do nothing for the whole day.
  if (!ageLastFed || day < ageLastFed) {
    data.ageLastFed = day - 1;
    ageLastFed = day - 1;
  }
  if (day > ageLastFed) {
    didFeed = false;
    boost = 0;
    // prefer candied > mana > normal
    if (
      hasCandiedFeed &&
      global.useInventoryItems(inventory, "society:candied_animal_feed", 1) == 1
    ) {
      didFeed = true;
      boost = 100;
    } else if (hasManaFeed && global.useInventoryItems(inventory, "society:mana_feed", 1) == 1) {
      didFeed = true;
      boost = 50;
    } else if (
      hasAnimalFeed &&
      global.useInventoryItems(inventory, "society:animal_feed", 1) == 1
    ) {
      didFeed = true;
    }

    if (didFeed) {
      animal.heal(4);
      data.ageLastFed = day;
      if (boost > 0) data.affection = data.getInt("affection") + boost;
      fed = true;
      level.spawnParticles(
        "minecraft:heart",
        true,
        animal.x,
        animal.y + 1.5,
        animal.z,
        0.1 * rnd(1, 4),
        0.1 * rnd(1, 4),
        0.1 * rnd(1, 4),
        5,
        0.01
      );
    }
  }
  return fed;
};
global.runFeedingTrough = global.timed("feedingTrough", (be, inventory, block, level) => {
  let radius = 6;
  let hasAnimalFeed = global.inventoryHasItems(inventory, "society:animal_feed", 1) == 1;
  let hasCandiedFeed = global.inventoryHasItems(inventory, "society:candied_animal_feed", 1) == 1;
  let hasManaFeed = global.inventoryHasItems(inventory, "society:mana_feed", 1) == 1;
  let slots = inventory.getSlots();
  let feedCount = 0;

  let nearbyFarmAnimals;
  let day = global.getDay(level);
  let fedCount = 0;
  let dueCount = 0;
  let initializedCount = 0;
  nearbyFarmAnimals = level
    .getEntitiesWithin(AABB.ofBlock(block).inflate(radius))
    .filter((entity) => global.isPettableAnimal(entity));

  nearbyFarmAnimals.forEach((animal) => {
    let lastFed = animal.persistentData.getInt("ageLastFed");
    if (!lastFed || day < lastFed) initializedCount++;
    else if (day > lastFed) dueCount++;
    if (feedFunction(level, animal, day, inventory, hasAnimalFeed, hasCandiedFeed, hasManaFeed)) fedCount++;
  });
  if (FEEDING_TROUGH_DEBUG) console.info(`[feedingTrough] pos=${block.x},${block.y},${block.z} day=${day} slots=${inventory.getSlots()} feed=${hasAnimalFeed} candied=${hasCandiedFeed} mana=${hasManaFeed} nearby=${nearbyFarmAnimals.length} due=${dueCount} initialized=${initializedCount} fed=${fedCount}`);
  // Handle visual
  for (let i = 0; i < slots; i++) {
    if (inventory.getStackInSlot(i).hasTag("society:animal_feed"))
      feedCount += inventory.getStackInSlot(i).count;
  }
  let fill = 0;
  if (feedCount >= 512) fill = 4;
  else if (feedCount >= 256) fill = 3;
  else if (feedCount >= 128) fill = 2;
  else if (feedCount >= 8) fill = 1;
  be.block.set(be.block.id, {
    facing: be.block.properties.facing,
    fill: String(fill),
  });
});
StartupEvents.registry("block", (event) => {
  event
    .create("society:feeding_trough", "cardinal")
    .property(integerProperty.create("fill", 0, 4))
    .tagBlock("minecraft:mineable/axe")
    .tagBlock("minecraft:needs_stone_tool")
    .box(0, 0, 2, 16, 12, 14)
    .defaultCutout()
    .item((item) => {
      item.tooltip(Text.translatable("block.society.feeding_trough.description").gray());
      item.tooltip(Text.translatable("tooltip.society.area", `13x13x13`).green());
      item.modelGenerator((m) => m.parent("farm_and_charm:block/feeding_trough_size_0"));
    })
    .defaultState((state) => {
      state.set(integerProperty.create("fill", 0, 4), 0);
    })
    .placementState((state) => {
      state.set(integerProperty.create("fill", 0, 4), 0);
    })
    .blockEntity((blockInfo) => {
      blockInfo.inventory("inventory", Direction.ALL_SET, 9, 1);
      blockInfo.initialData({ fill: "0" });
      blockInfo.serverTicking();
      blockInfo.tickFrequency(300);
      blockInfo.tickOffset(0);
      global.portBeTicks["society:feeding_trough"] = (entity) => {
        const { inventory, block, level } = entity;
        global.runFeedingTrough(entity, inventory, block, level);
      };
        blockInfo.rightClickOpensInventory("inventory");
    });
});
