// Same steps and rounding as processShippingBinInventory, so the item shows what the bin pays.
// Without `skills` it is the plain price: no sell attributes and no stage bonuses.
const getSaleValue = (item, base, options) => {
  const { quality, doubled, seasonal, skills, count, attributeMult } = options;
  const stages = Client.player ? Client.player.stages : null;
  const hasStage = (stage) => !!skills && !!stages && stages.has(stage);
  const withQuality = (number) =>
    quality ? Math.round(number * global.getQualityMultiplier(quality, doubled, item.id)) : number;
  let value = withQuality(base);
  value = Math.round(value * global.getVariationMultiplier(item.customData, item));
  value = Math.round(value * seasonal);
  value = Math.round(value * global.signatureMultiplier(item));
  value = Math.round(value * getDemandMultiplier(item));
  if (hasStage("bluegill_meridian") && item.id == "aquaculture:bluegill") value = withQuality(666);
  if (
    hasStage("phenomenology_of_treasure") &&
    (item.hasTag("society:artifacts") || item.hasTag("society:relics"))
  ) {
    value *= 3;
  }
  if (hasStage("brine_and_punishment") && item.hasTag("society:brine_and_punishment")) value *= 2;
  if (hasStage("industrial_miner")) {
    value = global.createMetalStageValue(value, item.id, "industrial_miner");
  }
  if (isLongwing(item)) {
    value += getLongwingSizeValue(item) * (hasStage("the_metamorphosize") ? 3 : 1);
  }
  return global.createStackSaleValue(value, count || 1, attributeMult || 1, item.customData);
};

const isLongwing = (item) => ["longwings:moth", "longwings:butterfly"].includes(String(item.id));

const getLongwingSizeValue = (item) => Math.round((global.getLongwingData(item).size / 0.01) * 4);

// Demand of the week, with the larger bonus when the player follows that profession
const getDemandMultiplier = (item) => {
  const player = Client.player;
  if (!player || !player.level) return 1;
  const stages = global.professionIds
    .map((id) => global.professionStage(id))
    .filter((stage) => player.stages.has(stage));
  return Number(global.weeklyDemandMultiplier(String(item.id), stages.join(","), player.level));
};

const getDemandBonusText = (multiplier) =>
  Text.translatable("item.society.demand_bonus", String(Math.round((multiplier - 1) * 100))).aqua();

// Season of the player's current level, used for the seasonal crop bonus
// getSeasonFromLevel returns "spring" | "summer" | "autumn" | "winter" (seasonsSupportStartup.js L5-16)
const getTooltipSeason = () => {
  const level = Client.player && Client.player.level;
  return level ? global.getSeasonFromLevel(level) : undefined;
};

const insertPriceLines = (e, index, lines) => {
  lines.forEach((line, offset) => {
    e.lines.add(index + offset, Text.of(line));
  });
};

const getStackBonusValueTooltips = (e, number, item, attribute, quality) => {
  let clientStages = Client.player.stages;
  let bonusTooltips = [];
  let qualityDoubled = false;
  let attributeMult = global.getAttributeMultiplier(
    Client.player,
    `shippingbin:${attribute}_sell_multiplier`
  );
  let hasMultipliers = attributeMult > 1;
  if (
    clientStages.has("bluegill_meridian") &&
    item.id == "aquaculture:bluegill"
  ) {
    hasMultipliers = true;
    bonusTooltips.push(
      Text.translatable("item.society.bluegill_meridian.price_modifier").aqua()
    );
  }
  if (
    clientStages.has("phenomenology_of_treasure") &&
    (item.hasTag("society:artifacts") || item.hasTag("society:relics"))
  ) {
    hasMultipliers = true;
    bonusTooltips.push(
      Text.translatable(
        "item.society.phenomenology_of_treasure.price_modifier"
      ).aqua()
    );
  }
  if (
    clientStages.has("brine_and_punishment") &&
    item.hasTag("society:brine_and_punishment")
  ) {
    hasMultipliers = true;
    bonusTooltips.push(
      Text.translatable(
        "item.society.brine_and_punishment.price_modifier"
      ).aqua()
    );
  }

  if (
    clientStages.has("the_metamorphosize") &&
    isLongwing(item)
  ) {
    hasMultipliers = true;
    let increase = getLongwingSizeValue(item) * 2;
    bonusTooltips.push(
      Text.translatable(
        "item.society.the_metamorphosize.price_modifier", String(increase)
      ).aqua()
    );
  }
  if (
    quality > 0 &&
    clientStages.has("the_quality_of_the_earth") &&
    attribute == "crop" &&
    !item.hasTag("minecraft:fishes")
  ) {
    hasMultipliers = true;
    qualityDoubled = true
    bonusTooltips.push(
      Text.translatable(
        "item.society.the_quality_of_the_earth.price_modifier"
      ).aqua()
    );
  }
  if (clientStages.has("industrial_miner") && (global.createMetalItems || []).includes(String(item.id))) {
    hasMultipliers = true;
  }
  const seasonalMult = global.getSeasonalMultiplier(item, getTooltipSeason());
  const totalWith = (seasonal) =>
    getSaleValue(item, number, {
      quality: quality,
      doubled: qualityDoubled,
      seasonal: seasonal,
      skills: true,
      count: item.count,
      attributeMult: attributeMult,
    });
  const total = totalWith(seasonalMult);
  if (seasonalMult > 1) {
    bonusTooltips.push(getSeasonalBonusText(seasonalMult, total - totalWith(1)));
  }
  const demandMult = getDemandMultiplier(item);
  if (demandMult > 1) bonusTooltips.push(getDemandBonusText(demandMult));
  insertPriceLines(e, 1, [
    Text.translatable(
      "tooltip.society.coins",
      `${global.formatPrice(total)}`
    ).white(),
    Text.of(" "),
    Text.translatable("tooltip.society.stack_value")
      .gray()
      .append(
        hasMultipliers
          ? Text.translatable("tooltip.society.multipliers")
          : Text.empty()
      ),
  ]);
  bonusTooltips.forEach((bonus, index) => {
    insertPriceLines(e, 2 + index, [bonus]);
  });
  if (attributeMult > 1) {
    insertPriceLines(e, bonusTooltips.length + 2, [
      getAttributeText(attribute),
      Text.green(` +${Math.round((attributeMult - 1) * 100)}%`),
    ]);
  } else {
    insertPriceLines(e, bonusTooltips.length + 2, [getAttributeText(attribute)]);
  }
};

// Bônus sazonal: "3 moedas (+8%)". As moedas são o que o bônus adiciona no valor
// final (já com a qualidade aplicada); a porcentagem fica entre parênteses.
const getSeasonalBonusText = (multiplier, coins) => {
  const pct = Math.round((multiplier - 1) * 100);
  if (!(coins > 0)) {
    return Text.translatable("item.society.seasonal_bonus_only", String(pct)).aqua();
  }
  return Text.translatable(
    "item.society.seasonal_bonus",
    global.formatPrice(coins),
    String(pct)
  ).aqua();
};

// Bônus de subprocesso: "316 moedas (+1580%)".
// Fonte: global.processValue (kubejs/startup_scripts/globalProcessValue.js),
// no formato "moedas|porcentagem" em texto.
const getSubprocessBonusText = (itemId) => {
  const table = global.processValue;
  if (!table) return null;
  const raw = table[itemId];
  if (!raw) return null;
  const parts = String(raw).split("|");
  const coins = Number(parts[0]);
  const pct = Number(parts[1]);
  if (!(coins > 0) || !(pct > 0)) return null;
  return Text.translatable(
    "item.society.subprocess_bonus",
    global.formatPrice(coins),
    String(pct)
  ).aqua();
};

const getAttributeText = (attribute) => {
  switch (attribute) {
    case "crop":
      return Text.translatable("tooltip.society.farmer_product").gold();
    case "wood":
      return Text.translatable("tooltip.society.artisan_product").gold();
    case "gem":
      return Text.translatable("tooltip.society.geologist_product").gold();
    case "meat":
      return Text.translatable("tooltip.society.adventurer_product").gold();
    default:
      console.log(`Invalid attribute`);
  }
};
const priceSources = {};

const renderPriceTooltip = (e, value, attribute) => {
  const item = e.item;
  const quality = global.getQualityLevel(item) || undefined;
  if (e.shift) {
    getStackBonusValueTooltips(e, value, item, attribute, quality);
  } else {
    let seasonal = global.getSeasonalMultiplier(item, getTooltipSeason());
    let priceWith = (mult) => getSaleValue(item, value, { quality: quality, seasonal: mult });
    let price = priceWith(seasonal);
    insertPriceLines(e, 1, [
      Text.translatable(
        "tooltip.society.coins",
        `${global.formatPrice(price)}`
      ).white(),
      Text.of(" "),
      Text.translatable(
        "tooltip.society.hold_key",
        Text.translatable("key.keyboard.shift").gray()
      ).darkGray(),
    ]);
    let nextLine = 2;
    if (seasonal > 1) {
      insertPriceLines(e, nextLine, [
        getSeasonalBonusText(seasonal, price - priceWith(1)),
      ]);
      nextLine++;
    }
    let demandMult = getDemandMultiplier(item);
    if (demandMult > 1) {
      insertPriceLines(e, nextLine, [getDemandBonusText(demandMult)]);
      nextLine++;
    }
    // Gravel nuggets and their crafted metal carry SunlitArtificial: sell value is cut by 30%
    if (item.customData && item.customData.getByte("SunlitArtificial") === 1) {
      insertPriceLines(e, nextLine, [
        Text.translatable("item.society.artificial_penalty").red(),
      ]);
      nextLine++;
    }
    let subprocess = getSubprocessBonusText(item.id);
    if (subprocess) insertPriceLines(e, nextLine, [subprocess]);
  }
};

ItemEvents.dynamicTooltips("pipinha:price", (e) => {
  const source = priceSources[String(e.item.id)];
  if (source) renderPriceTooltip(e, source.value, source.attribute);
});

// Value and attribute come from global.trades, the table the shipping bin pays from. The lists only say which
// items get a line, and their own value is ignored: it can be older than the final price.
const addPriceTooltip = (tooltip, sellable) => {
  const id = String(sellable.item);
  // One tooltip per item id
  if (priceSources[id] || !global.trades.has(id)) return;
  const trade = global.trades.get(id);
  priceSources[id] = {
    value: Number(trade.value),
    attribute: String(trade.multiplier).replace("shippingbin:", "").replace("_sell_multiplier", ""),
  };
  tooltip.modify(sellable.item, (text) => text.dynamic("pipinha:price"));
};

const calculateCost = (coin, count, stackSize) => {
  let value = 0;
  switch (coin) {
    case "spur":
      value = 1;
      break;
    case "bevel":
      value = 8;
      break;
    case "sprocket":
      value = 16;
      break;
    case "cog":
      value = 64;
      break;
    case "crown":
      value = 512;
      break;
    case "sun":
      value = 4096;
      break;
    case "neptunium_coin":
      value = 32768;
      break;
    case "ancient_coin":
      value = 262144;
      break;
    case "prismatic_coin":
      value = 16777216;
      break;
    default:
      console.log(`Invalid coin`);
  }
  return global.formatPrice(value * count * (stackSize || 1));
};

ItemEvents.dynamicTooltips("pipinha:coin", (e) => {
  const id = String(e.item.id);
  const coin = id.split(":")[1];
  if (!id.includes("_coin")) {
    e.lines.remove(1);
  }
  if (e.shift) {
    insertPriceLines(e, 1, [
      Text.translatable(
        "tooltip.society.coins",
        `${calculateCost(coin, 1, e.item.count)}`
      ).white(),
      Text.of(" "),
      Text.translatable("tooltip.society.stack_value").gray(),
    ]);
  } else {
    insertPriceLines(e, 1, [
      Text.translatable(
        "tooltip.society.coins",
        `${calculateCost(coin, 1, 1)}`
      ).white(),
      Text.of(" "),
      Text.translatable(
        "tooltip.society.hold_key",
        Text.translatable("key.keyboard.shift").gray()
      ).darkGray(),
    ]);
  }
});

const getLongwingTooltips = (e) => {
  const item = e.item;
  const trade = global.trades.get(`longwings:variant/${global.getLongwingData(item).variant}`);
  // Species the bin does not buy
  if (!trade) return;
  const price = Number(trade.value);
  if (e.shift) {
    getStackBonusValueTooltips(e, price, item, "meat", 0);
  } else {
    insertPriceLines(e, 1, [
      Text.translatable(
        "tooltip.society.coins",
        `${global.formatPrice(getSaleValue(item, price, { seasonal: 1 }))}`
      ).white(),
      Text.of(" "),
      Text.translatable(
        "tooltip.society.hold_key",
        Text.translatable("key.keyboard.shift").gray()
      ).darkGray(),
    ]);
  }
};
// Item.of('longwings:moth', '{size:1.0f,variant:"small_emerald"}')
ItemEvents.dynamicTooltips("pipinha:longwing", (e) => getLongwingTooltips(e));

ItemEvents.modifyTooltips((event) => {
  const tooltip = global.guardItemEvent(event);
  const coinTooltips = [
    "numismatics:spur",
    "numismatics:bevel",
    "numismatics:sprocket",
    "numismatics:cog",
    "numismatics:crown",
    "numismatics:sun",
    "numismatics:neptunium_coin",
    "numismatics:ancient_coin",
    "numismatics:prismatic_coin",
  ];
  coinTooltips.forEach((coin) => {
    tooltip.modify(coin, (text) => text.dynamic("pipinha:coin"));
  });

  tooltip.modify("longwings:butterfly", (text) => text.dynamic("pipinha:longwing"));
  tooltip.modify("longwings:moth", (text) => text.dynamic("pipinha:longwing"));
  // Ore
  global.ore.forEach((item) => {
    addPriceTooltip(tooltip, item);
  });
  // Pristine
  global.pristine.forEach((item) => {
    addPriceTooltip(tooltip, item);
  });
  // Geodes
  global.geodeList.forEach((geodeItem) => {
    addPriceTooltip(tooltip, geodeItem);
    tooltip.add(
      geodeItem.item,
      Text.translatable("tooltip.society.item_type.mineral").gray()
    );
  });
  global.frozenGeodeList.forEach((geodeItem) => {
    addPriceTooltip(tooltip, geodeItem);
    tooltip.add(
      geodeItem.item,
      Text.translatable("tooltip.society.item_type.mineral").gray()
    );
  });
  global.magmaGeodeList.forEach((geodeItem) => {
    addPriceTooltip(tooltip, geodeItem);
    tooltip.add(
      geodeItem.item,
      Text.translatable("tooltip.society.item_type.mineral").gray()
    );
  });
  // Gem
  global.gems.forEach((gem) => {
    addPriceTooltip(tooltip, gem);
    tooltip.add(
      gem.item,
      Text.translatable("tooltip.society.item_type.gem").gray()
    );
  });
  [
    "society:sparkstone",
    "minecraft:emerald",
    "minecraft:diamond",
    "minecraft:amethyst_shard",
    "minecraft:quartz",
    "society:prismatic_shard",
    "minecraft:prismarine_crystals",
  ].forEach((gem) => {
    tooltip.add(gem, Text.translatable("tooltip.society.item_type.gem").gray());
  });
  global.miscGeologist.forEach((gem) => {
    addPriceTooltip(tooltip, gem);
  });
  // Artifact
  global.artifacts.forEach((artifact) => {
    addPriceTooltip(tooltip, artifact);
  });
  global.relics.forEach((artifact) => {
    addPriceTooltip(tooltip, artifact);
  });
  // Crops
  // A crop listed twice (a duplicate and its canonical item share an entry) gets one price line
  const pricedCropIds = {};
  global.crops.forEach((crop) => {
    if (pricedCropIds[String(crop.item)]) return;
    pricedCropIds[String(crop.item)] = true;
    addPriceTooltip(tooltip, crop);
  });
  // Fruits (skip the ones already priced through global.crops so the line is not duplicated)
  global.fruits.forEach((fruit) => {
    if (pricedCropIds[String(fruit.item)]) return;
    addPriceTooltip(tooltip, fruit);
  });
  // Meat
  global.animalProducts.forEach((meat) => {
    addPriceTooltip(tooltip, meat);
  });
  // Wines
  global.wines.forEach((wine) => {
    addPriceTooltip(tooltip, wine);
  });
  // Brews
  global.brews.forEach((brew) => {
    addPriceTooltip(tooltip, brew);
  });
  // Preserves
  global.preserves.forEach((jar) => {
    addPriceTooltip(tooltip, jar);
  });
  // Dehydrated
  global.dehydrated.forEach((jar) => {
    addPriceTooltip(tooltip, jar);
  });
  // Artisan goods
  global.artisanGoods.forEach((good) => {
    addPriceTooltip(tooltip, good);
  });
  // Fish
  global.fish.forEach((fish) => {
    addPriceTooltip(tooltip, fish);
  });
  global.smokedFish.forEach((fish) => {
    addPriceTooltip(tooltip, fish);
  });
  global.agedRoe.forEach((fish) => {
    addPriceTooltip(tooltip, fish);
  });
  // Cocktails
  global.cocktails.forEach((cocktail) => {
    addPriceTooltip(tooltip, cocktail);
  });
  // herbalbrews
  global.herbalBrews.forEach((brew) => {
    addPriceTooltip(tooltip, brew);
  });
  // Logs
  global.logs.forEach((log) => {
    addPriceTooltip(tooltip, log);
  });
  // Cooking
  global.cooking.forEach((dish) => {
    addPriceTooltip(tooltip, dish);
  });
  // Misc
  global.miscAdventurer.forEach((miscItem) => {
    addPriceTooltip(tooltip, miscItem);
  });
  // Sold items that are in none of the lists above (canonical items, prices set straight on global.trades)
  Array.from(global.trades.keys()).forEach((id) => {
    if (!String(id).startsWith("longwings:variant/")) addPriceTooltip(tooltip, { item: String(id) });
  });
});
