// Eggs come only from tamed birds: daily petting, Magic Shears, or a small daily chance.
// No bird lays on its own: the egg timer (EggLayTime, used by vanilla, Untitled Duck Mod and Autumnity) is pinned.
const EGG_DEBUG = true;

const handleBirdEggs = (entity) => {
  let nbt;
  let day;
  let type;
  let affection;
  let hearts;
  let hungry;
  let stack;
  let mood;
  let drop;
  // tickCount is 1 on the first tick after load, so the timer is pinned right away and then every 1000 ticks.
  if (Number(entity.tickCount) % 1000 !== 1) return;
  try {
    nbt = entity.getNbt();
    nbt.putInt("EggLayTime", 24000);
    entity.setNbt(nbt);
    day = global.getDay(entity.level);
    type = String(entity.type);
    affection = entity.persistentData.getInt("affection");
    hearts = Math.floor(Math.min(affection, 1000) / 100);
    hungry = day - entity.persistentData.getInt("ageLastFed") > 1;
    if (
      global.birdEggs[type] &&
      !entity.isBaby() &&
      global.isTamedAnimal(entity) &&
      hearts >= 5 &&
      !hungry &&
      global.compareDay(day, entity.persistentData.getInt("ageLastNaturalEgg"), 1) &&
      Math.random() < 0.01
    ) {
      stack = Item.of(global.birdEggs[type]);
      mood = global.getOrFetchMood(entity.level, entity, day, undefined, false, true);
      if (mood >= 160) global.setQualityLevel(stack, global.getHusbandryQuality(hearts, mood));
      drop = entity.level.createEntity("minecraft:item");
      drop.x = entity.x;
      drop.y = entity.y;
      drop.z = entity.z;
      drop.item = stack;
      drop.spawn();
      entity.level.server.runCommandSilent(
        "playsound minecraft:entity.chicken.egg neutral @a " + entity.x + " " + entity.y + " " + entity.z
      );
      entity.persistentData.putInt("ageLastNaturalEgg", day);
      if (EGG_DEBUG) {
        try {
          console.info("[eggs] natural type=" + type + " day=" + day);
        } catch (err) {
          console.error("[eggs] natural debug log failed: " + err);
        }
      }
    }
  } catch (err) {
    console.error("[eggs] bird egg handler failed: " + err);
  }
};

const handleChappleEggs = (entity) => {
  let nbt;
  let day;
  if (Number(entity.tickCount) % 1000 !== 0) return;
  try {
    nbt = entity.getNbt();
    day = global.getDay(entity.level);
    if (day - entity.persistentData.getInt("ageLastFed") > 1) {
      nbt.putInt("AppleLayTime", 20400);
    } else if (nbt.getInt("AppleLayTime") > 12000) {
      nbt.putInt("AppleLayTime", 10240);
    }
    entity.setNbt(nbt);
  } catch (err) {
    console.error("[eggs] chapple egg handler failed: " + err);
  }
};

EntityJSEvents.modifyEntity((event) => {
  event.modify("minecraft:chicken", (modifyBuilder) => {
    modifyBuilder.tick((entity) => handleBirdEggs(entity));
  });
  event.modify("untitledduckmod:duck", (modifyBuilder) => {
    modifyBuilder.tick((entity) => handleBirdEggs(entity));
  });
  event.modify("untitledduckmod:goose", (modifyBuilder) => {
    modifyBuilder.tick((entity) => handleBirdEggs(entity));
  });
  event.modify("autumnity:turkey", (modifyBuilder) => {
    modifyBuilder.tick((entity) => handleBirdEggs(entity));
  });
  event.modify("etcetera:chapple", (modifyBuilder) => {
    modifyBuilder.tick((entity) => handleChappleEggs(entity));
  });
});
