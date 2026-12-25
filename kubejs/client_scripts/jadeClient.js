const $Block = Java.loadClass("net.minecraft.world.level.block.Block");
const $IntegerProperty = Java.loadClass(
  "net.minecraft.world.level.block.state.properties.IntegerProperty"
);
const $BooleanProperty = Java.loadClass(
  "net.minecraft.world.level.block.state.properties.BooleanProperty"
);
const $CropBlock = Java.loadClass(
  "net.minecraft.world.level.block.CropBlock"
);
const $SereneFertility = Java.loadClass("sereneseasons.init.ModFertility");
const $JadeCropInfo = Java.loadClass("snownee.jade.addon.vanilla.CropProgressProvider");
// Dewdrop Farmland is not installed in this modpack: the guard keeps the
// strict greenhouse check off instead of failing at script load.
let $DewdropConfig = null;
try {
  $DewdropConfig = Java.loadClass("cool.bot.dewdropfarmland.Config");
} catch (err) {
  $DewdropConfig = null;
}
const Vec2 = Java.loadClass("net.minecraft.world.phys.Vec2");
const $JadeMob = Java.loadClass("net.minecraft.world.entity.Mob");

global.runtime["JadePlushieClientCallback"] = (tooltip, accessor, pluginConfig) => {
  if (!global.plushies.includes(accessor.getBlock().id)) return;
  const nbt = accessor.getServerData();

  const type = global.nbtStr(nbt.type);
  if (type === "") return;
  let typeData = global.plushieTraits[type];
  const affection = global.nbtNum(nbt.affection);
  const quality = global.nbtNum(nbt.quality);
  let blockName = accessor.getBlock().getDescriptionId();
  tooltip.clear();
  tooltip.add(Component.translatable(blockName));
  tooltip.add(`§6${"★".repeat(quality + 1)}§8${"☆".repeat(3 - quality)}`);
  tooltip.add(
    global.getTranslatedTextWithColorCode(
      typeData.color,
      `society.item.plushie.${typeData.trait}`
    ));
  const animal = global.nbtStr(nbt.animal);
  if (animal) {
    tooltip.add(global.getTranslatedEntityName(animal));
  } else {
    tooltip.add(
      `§c${affection > 0 ? `❤`.repeat(affection) : ""}§8${
        affection < 4 ? `❤`.repeat(4 - affection) : ""
      }`
    );
  }
};

global.runtime["JadeShippingBinClientCallback"] = (tooltip, accessor, pluginConfig) => {
  const blockId = accessor.getBlock().id;
  if (blockId !== "shippingbin:basic_shipping_bin" && blockId !== "shippingbin:smart_shipping_bin") return;

  const nbt = accessor.getServerData();

  let customName = global.getShippingBinName(nbt, false);
  if (customName) tooltip.add(customName);
};

global.runtime["JadeFishPondClientCallback"] = (tooltip, accessor, pluginConfig) => {
  if (accessor.getBlock().id !== "society:fish_pond") return;
  const properties = accessor.getBlockState();
  const nbt = accessor.getServerData();

  const fish = global.nbtStr(nbt.type);
  if (fish === "") return;
  const upgraded = properties.getValue(properties.getBlock().getStateDefinition().getProperty("upgraded"));
  let fishIcons = "";

  const maxPopulation = global.nbtNum(nbt.max_population);
  const population = global.nbtNum(nbt.population);
  for (let index = 0; index < maxPopulation; index++) {
    if (index < population) fishIcons += "§3⏳§r";
    else fishIcons += "§7⏳§r";
  }
  let blockName = accessor.getBlock().getDescriptionId();
  tooltip.clear();
  const helper = tooltip.getElementHelper();
  const fishIcon = helper
    .item(Item.of(fish), 0.5)
    .message(null)
    .translate(Vec2(-2, -1));
  tooltip.add(Component.translatable(blockName));
  tooltip["add(snownee.jade.api.ui.IElement)"](fishIcon);
  tooltip.append(Component.translatable(Item.of(fish).getDescriptionId()));
  if (upgraded) {
    tooltip["add(snownee.jade.api.ui.IElement)"](
      helper
        .item(Item.of("society:sea_biscut"), 0.5)
        .message(null)
        .translate(Vec2(-2, -1))
    );
    tooltip.append(fishIcons);
  } else {
    tooltip.add(fishIcons);
  }
};

global.runtime["JadeArtisanMachineClientCallback"] = (
  tooltip,
  accessor,
  pluginConfig
) => {
  if (!global.artisanMachineIds.includes(accessor.getBlock().id)) return;
  const properties = accessor.getBlockState();
  const nbt = accessor.getServerData();
  if (!nbt) return;
  const machine = global.artisanMachineDefinitions.filter((obj) => {
    return obj.id === accessor.getBlock().id;
  })[0];
  if (!machine) return;
  const isChargingRod = accessor.getBlock().id === "society:charging_rod";
  const working = properties.getValue(properties.getBlock().getStateDefinition().getProperty("working"));
  // 1.21.1: NBT fields are Tag objects; read them through global.nbtStr/nbtNum.
  if (!working || (global.nbtStr(nbt.recipe) === "" && !isChargingRod)) return;

  const recipe = isChargingRod
    ? {
        output: ["society:battery"],
      }
    : machine.recipes.get(global.nbtStr(nbt.recipe));
  if (!recipe) return;
  const stage = global.nbtNum(nbt.stage);
  const upgraded = properties.getValue(properties.getBlock().getStateDefinition().getProperty("upgraded"));
  let duration = recipe.time || machine.stageCount;
  if (accessor.getBlock().id == "society:aging_cask" && upgraded) {
    duration = Math.round(duration / 2);
  }
  let progressIcons = "";
  for (let index = 0; index < duration; index++) {
    if (index < stage) progressIcons += "⬛";
    else progressIcons += "⬜";
  }
  const progress = Text.translatable(
    "jade.society.working_block_entity.progress",
    `${Number(stage)}`,
    `${duration}`
  );
  let blockName = accessor.getBlock().getDescriptionId();
  tooltip.clear();
  const helper = tooltip.getElementHelper();
  const recipeIcon = helper
    .item(Item.of(recipe.output[0]), 0.5)
    .message(null)
    .translate(Vec2(-2, -1));
  tooltip.add(Component.translatable(blockName));
  tooltip["add(snownee.jade.api.ui.IElement)"](recipeIcon);
  tooltip.append(
    Component.translatable(Item.of(recipe.output[0]).getDescriptionId())
  );

  if (upgraded) {
    tooltip["add(snownee.jade.api.ui.IElement)"](
      helper
        .item(Item.of(machine.upgrade), 0.5)
        .message(null)
        .translate(Vec2(-2, -1))
    );
    tooltip.append(progress);
  } else {
    tooltip.add(progress);
  }
  tooltip["append(snownee.jade.api.ui.IElement)"](
    helper
      .item(Item.of("minecraft:clock"), 0.5)
      .message(null)
      .translate(Vec2(-2, -1))
  );
  // Winemaker talent: the mark comes from the server data (talentsWinemaker.js).
  if (global.winemakerIsMarked(accessor.getBlock(), nbt)) {
    tooltip.add(Component.translatable("society.profession.jade.vintner"));
  }
};

global.runtime["JadeSocietyCropClientCallback"] = (
  tooltip,
  accessor,
  pluginConfig
) => {
  const block = accessor.getBlock();
  const position = accessor.getPosition();
  const level = accessor.getLevel();
  const blockContainer = level.getBlock(position);
  const state = accessor.getBlockState();
  const name = block.getIdLocation().toString();
  const strictGreenhouse = $DewdropConfig ? $DewdropConfig.strictGreenhouses : false;
  const soil = (() => {
    let scannedBlock;
    for (let i = -2; i < 0 ; i++) {
      scannedBlock = level.getBlock(position.above(i));
      if (scannedBlock.getId().includes("farmland") || scannedBlock.getId().includes("tilled_") || scannedBlock.getId().includes("garden_pot")) {
        return scannedBlock;
      }
    }
    return null;
  })();
  const needsFarmland = ([
    "minecraft:sweet_berry_bush",
    "windswept:wild_berry_bush",
    "vintagedelight:gearo_berry_bush",
    "farmersdelight:rice",
    "farmersdelight:rice_panicles"
  ].includes(name));
  const fertilizerNotApplies = [
    "farmersdelight:rice_panicles",
    "minecraft:sweet_berry_bush",
    "windswept:wild_berry_bush",
    "vintagedelight:gearo_berry_bush"
  ];
  const grapeMap = {
    red: "vinery:red_grape_seeds",
    white: "vinery:white_grape_seeds",
    savanna_red: "vinery:savanna_grape_seeds_red",
    savanna_white: "vinery:savanna_grape_seeds_white",
    taiga_red: "vinery:taiga_grape_seeds_red",
    taiga_white: "vinery:taiga_grape_seeds_white",
    jungle_red: "vinery:jungle_grape_seeds_red",
    jungle_white: "vinery:jungle_grape_seeds_white",
    crimson: "nethervinery:crimson_grape_seeds",
    warped: "nethervinery:warped_grape_seeds"
  };

  const hasGreenhouseGlass = () => {
    let scannedBlock;
    for (let i = 0; i < 16; i++) {
      scannedBlock = level.getBlock(position.above(i + 1));
      if (strictGreenhouse && scannedBlock.hasTag("dewdrop:waterable")) return false;
      if (scannedBlock.hasTag("sereneseasons:greenhouse_glass")) {
        return true;
      }
    }
    return false;
  };
  const hasAvailableGardenPot = () => {
    const pot = soil;
    if (!pot || !pot.getId().includes("sunrisegardening:garden_pot")) return false;
    if (!level.canSeeSky(position.above())) return true;
    return false;
  };
  const getGrowthDay = (age, maxAge) => {
    const farmland = soil;
    if (!farmland || fertilizerNotApplies.includes(name)) return {age: age, maxAge: maxAge, boosted: false};
    let delta = 0;
    if (farmland.hasTag("sunrisegardening:weak_fertilized_farmland")) {
      delta = 1;
    }
    if (farmland.hasTag("sunrisegardening:strong_fertilized_farmland")) {
      delta = 2;
    }
    if (farmland.hasTag("sunrisegardening:hyper_fertilized_farmland")) {
      delta = 3;
    }
    if (delta == 0) return {age: age, maxAge: maxAge, boosted: false};
    return {age: age == 0 ? 0 : age - delta, maxAge: Math.max(1, maxAge - delta), boosted: true};
  };
  const isCropFertile = (cropId) => {
    if (needsFarmland && !soil) return false;
    return $SereneFertility.isCropFertile(cropId, level, position)
    || hasGreenhouseGlass()
    || hasAvailableGardenPot();
  };
  const addGrowthLevelTooltip = (current, max, isFertile) => {
    const { age, maxAge, boosted } = getGrowthDay(current, max);
    let ageText = Component.of(Number(age).toFixed());
    let maxAgeText = Component.of(Number(maxAge).toFixed());
    if(boosted) {ageText = ageText.darkGreen(); maxAgeText = maxAgeText.darkGreen()}
    if (current >= max) {
      tooltip.add(Component.translatable("jade.society.crop_growth.mature").darkGreen());
    } else {
      tooltip.add(Component.translatable("jade.society.crop_growth", ageText, maxAgeText));
    }
    if (!isFertile) {
      tooltip.add(Component.translatable("jade.society.crop_growth.stop").red());
    }
  };

  if (name.includes("grapevine_stem") || name.match(/vinery:.+_lattice/i)) {
    var grape_age = state.getValue(BlockProperties.AGE_4);  
    if (grape_age == 0) return;
    addGrowthLevelTooltip(
      grape_age,
      4,
      isCropFertile(grapeMap[state.getValue(block.getStateDefinition().getProperty("grape")).getSerializedName()])
    );
  } else if (name.includes("grape_bush")) {
    var bush_age = state.getValue(BlockProperties.AGE_3);
    addGrowthLevelTooltip(bush_age, 3, isCropFertile(grapeMap[name.replace("_grape_bush", "")]));
    tooltip.add(Component.translatable("jade.society.crop_growth.stop").red());
    if (name.includes("jungle")) tooltip.add(Component.translatable("jade.society.crop_growth.need_lattice").red());
    else tooltip.add(Component.translatable("jade.society.crop_growth.need_stem").red());
  } else if ($SereneFertility.isCrop(state) && blockContainer.hasTag("sunrisegardening:cancel_random_tick")) {
    try {
      if (block instanceof $CropBlock) {
        addGrowthLevelTooltip(block.getAge(state), block.getMaxAge(), isCropFertile(name));
      } else if (state.hasProperty(BlockProperties.AGE_7)) {
        addGrowthLevelTooltip(state.getValue(BlockProperties.AGE_7), 7, isCropFertile(name));
      } else if (state.hasProperty(BlockProperties.AGE_5)) {
        addGrowthLevelTooltip(state.getValue(BlockProperties.AGE_5), 5, isCropFertile(name));
      } else if (state.hasProperty(BlockProperties.AGE_4)) {
        addGrowthLevelTooltip(state.getValue(BlockProperties.AGE_4), 4, isCropFertile(name));
      } else if (state.hasProperty(BlockProperties.AGE_3)) {
        addGrowthLevelTooltip(state.getValue(BlockProperties.AGE_3), 3, isCropFertile(name));
      } 
    } catch (e) {}
  } else if("minecraft:torchflower".equals(name)) {
    tooltip.add(Component.translatable("jade.society.crop_growth.mature").darkGreen());
  } else {
    // The KubeJS-Jade wrapper (ITooltipWrapper record) holds the real Jade ITooltip.
    $JadeCropInfo.INSTANCE.appendTooltip(tooltip.tooltip(), accessor, pluginConfig);
    if (!blockContainer.hasTag("sunrisegardening:cancel_random_tick") && $SereneFertility.isCrop(state) && !isCropFertile(name)) {
      tooltip.add(Component.translatable("jade.society.crop_growth.stop").red());
    }
  }
  if (needsFarmland && !soil) {
      if (name.includes("rice")) tooltip.add(Component.translatable("jade.society.crop_growth.need_watered_farmland").red());
      else tooltip.add(Component.translatable("jade.society.crop_growth.need_farmland").red());
  } 
};

global.runtime["JadePetOwnerClientCallback"] = (tooltip, accessor, pluginConfig) => {
  const owner = global.nbtStr(accessor.getServerData().get("petOwner"));
  if (owner === "") return;
  tooltip.add(Component.translatable("jade.owner", owner));
};

global.runtime["JadeVillagerHomeClientCallback"] = (tooltip, accessor, pluginConfig) => {
  if (accessor.getBlock().id !== "society:villager_home") return;
  const type = global.nbtStr(accessor.getServerData().get("type"));
  if (type === "") return;
  tooltip.add(
    Component.translatable(
      "jade.society.villager_home",
      Component.translatable(`dialog.npc.${type}.name`).gold()
    )
  );
};

JadeEvents.onClientRegistration((e) => {
  e.entity("society:pet_owner_jade", $JadeMob).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadePetOwnerClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
  e.block("society:villager_home_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadeVillagerHomeClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
  e.block("society:plushie_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadePlushieClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
  e.block("society:fish_pond_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadeFishPondClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
  e.block("society:artisan_machine_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadeArtisanMachineClientCallback"](
        tooltip,
        accessor,
        pluginConfig
      );
    }
  );
  e.block("society:crop_growth_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadeSocietyCropClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
  e.block("kubejs:shipping_bin_jade", $Block).tooltip(
    (tooltip, accessor, pluginConfig) => {
      global.runtime["JadeShippingBinClientCallback"](tooltip, accessor, pluginConfig);
    }
  );
});
