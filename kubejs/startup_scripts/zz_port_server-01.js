// 1.21.1 port: helpers used by server scripts of the blockEvents batch.
// Item NBT is now data components: the plushie data goes to minecraft:custom_data
// and the quality goes to quality_food:quality through the 000_port_quality.js helpers.

// Plushie block entity fields as plain values: raw NBT tags fail <, + and templates in Rhino 2101.
// `type` stays "" for a plushie placed without data, and an old trait name becomes its index.
// `animal` is the live compound, or null.
global.readPlushie = (data) => {
  const type = global.nbtStr(data.type);
  const traitIndex = global.plushieTraits.findIndex((trait) => trait.trait === type);
  const animal = data.animal;
  return {
    type: type === "" ? "" : traitIndex >= 0 ? traitIndex : global.nbtNum(data.type),
    quest_id: global.nbtNum(data.quest_id),
    affection: global.nbtNum(data.affection),
    quality: global.nbtNum(data.quality),
    animal: animal && !animal.isEmpty() ? animal : null,
  };
};

// Item of a placed plushie, with everything plushieMechanics.js restores on placing.
global.plushieItemFromBlock = (id, data, keepAnimal) => {
  const { type, quest_id, affection, quality, animal } = global.readPlushie(data);
  if (type === "") return Item.of(id);
  const baseItem = global.makePlushieItem(
    id,
    quality,
    `{type:${type},quest_id:${quest_id},affection:${affection}}`
  );
  return keepAnimal && animal ? global.withPlushieAnimal(id, baseItem, animal, animal.name) : baseItem;
};

// Creates a plushie stack. `snbt` is the SNBT compound stored in minecraft:custom_data.
global.makePlushieItem = (id, quality, snbt) => {
  const stack = Item.of(`${id}[minecraft:custom_data=${snbt}]`);
  global.setQualityLevel(stack, global.nbtNum(quality));
  return stack;
};

// Creates the plushie stack that carries an animal, keeping the base quality.
global.withPlushieAnimal = (id, baseItem, animal, name) => {
  const stack = Item.of(id);
  stack.setCustomData(
    global.getPlushieItemNbt(baseItem.customData, animal.type, name, animal, animal)
  );
  global.setQualityLevel(stack, global.getQualityLevel(baseItem));
  return stack;
};
