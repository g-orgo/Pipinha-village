console.info("[SOCIETY] autoPetter.js loaded");

const autoPetterTickRate = 20;
const autoPetterProgTime = 1000;

global.runAutoPetter = (entity) => {
  const { block, level } = entity;
  let radius = 2;

  let dayTime = level.dayTime();
  let morningModulo = dayTime % 24000;
  if (morningModulo >= autoPetterProgTime && morningModulo < autoPetterProgTime + autoPetterTickRate) {
    let day = global.getDay(level);

    let nearbyFarmAnimals = level
      .getEntitiesWithin(AABB.ofBlock(block).inflate(radius))
      .filter((entity) =>
        global.checkEntityTag(entity, "society:husbandry_animal")
      );
    nearbyFarmAnimals.forEach((animal) => {
      let data = animal.persistentData;
      let ageLastPet = data.getInt("ageLastPet");
      let ageLastFed = data.getInt("ageLastFed");
      if (day > ageLastPet) {
        let hungry = global.compareDay(day, ageLastFed, 1)
        let affection = data.getInt("affection");
        let affectionIncreaseMult = global.nbtBool(data.bribed) ? 2 : 1;
        // Half of PETTING_AFFECTION (zz_port_globals_misc.js).
        let affectionIncrease = 15 * affectionIncreaseMult;

        if (animal.isBaby()) {
          affectionIncrease = affectionIncrease * 2;
        }

        let livableArea = global.getAnimalIsNotCramped(animal, 1.1);
        data.affection = affection + affectionIncrease;
        if (hungry || !livableArea) {
          data.affection = affection - (hungry ? 15 : 25);
        }
        data.ageLastPet = day;
        level.spawnParticles(
          "minecraft:heart",
          true,
          animal.x,
          animal.y + 1.5,
          animal.z,
          0,
          0.1,
          0,
          1,
          0.01
        );
      }
    });
  }
};

StartupEvents.registry("block", (e) => {
  e.create("society:auto_petter", "cardinal")
    .displayName("Auto-Petter")
    .tagBlock("minecraft:mineable/pickaxe")
    .tagBlock("minecraft:needs_stone_tool")
    .box(0, 0, 0, 16, 8, 16)
    .defaultCutout()
    .item((item) => {
      item.tooltip(
        Text.translatable("block.society.auto_petter.description").gray()
      );
      item.tooltip(
        Text.translatable("tooltip.society.area", `5x5x5`).green()
      );
      item.modelGenerator((m) => m.parent("society:block/kubejs/auto_petter"));
    })
    .parentModel(global.cardinalParent("society:auto_petter", "society:block/kubejs/auto_petter"))
    .blockEntity((blockInfo) => {
      blockInfo.serverTicking();
      blockInfo.tickFrequency(autoPetterTickRate);
      blockInfo.tickOffset(0);
      global.portBeTicks["society:auto_petter"] = (entity) => {
        global.runAutoPetter(entity)
      };
    });
});
