console.info("[SOCIETY] startingKit.js loaded");

// Starting kit and city note (2026-12-19, owner request). addQuestbook.js marks a new player with
// the pending stage; the items are given once, when the player is already at the final start
// position: Lost Cities may move the spawn on the first login and islandStartBoat.js boards the
// player 20 ticks later and checks again at 40. Leaving before that keeps the stage for the next login.
// The kit stays in the bonus chest when there is one next to the player (same items, see
// kubejs/data/minecraft/loot_table/chests/spawn_bonus_chest.json). The note goes to everyone.
// The city comes from pipinha_cityspacing (CityLocator.java): no chunk is loaded or generated.
// Log tags: [startkit], and [CityLocator] in latest.log.
const START_KIT_PENDING_STAGE = "pipinha_start_kit_pending";
const START_KIT_DELAY = 60;
const START_KIT_ITEMS = [
  "minecraft:stone_pickaxe",
  "minecraft:stone_axe",
  "sophisticatedbackpacks:copper_backpack",
  "3x minecraft:bread",
  "legendarysurvivaloverhaul:canteen",
];
const START_KIT_BONUS_TABLE = "spawn_bonus_chest";

// Looks for an unopened bonus chest in the chunks around the player (Lootr keeps the table name too).
// On the start boat the chest of the island is out of reach, so it does not count.
const startKitHasBonusChest = (player, server) => {
  let level = player.level;
  let cx = Math.floor(player.x) >> 4;
  let cz = Math.floor(player.z) >> 4;
  let found = false;
  let chunk = null;
  let i = 0;
  let j = 0;
  if (server.persistentData.contains("pipinhaStartBoatX")) return false;
  for (i = -2; i <= 2; i++) {
    for (j = -2; j <= 2; j++) {
      chunk = level.getChunkSource().getChunkNow(cx + i, cz + j);
      if (!chunk) continue;
      chunk.getBlockEntities().values().forEach((entity) => {
        if (!found && String(entity.saveWithoutMetadata(level.registryAccess())).includes(START_KIT_BONUS_TABLE)) found = true;
      });
    }
  }
  return found;
};

// [x, y, z] of a street of the nearest city, or null.
const startKitFindCity = (player, server) => {
  let overworld = server.overworld();
  let inOverworld = String(player.level.dimension) === "minecraft:overworld";
  let spawn = overworld.getSharedSpawnPos();
  let x = inOverworld ? Math.floor(player.x) : spawn.getX();
  let z = inOverworld ? Math.floor(player.z) : spawn.getZ();
  let CityLocator = Java.loadClass("com.pipinha.cityspacing.CityLocator");
  let found = CityLocator.findNearest(overworld, x, z);
  return found ? [Number(found[0]), Number(found[1]), Number(found[2])] : null;
};

// Written note paper of Candlelight: its screen reads the text component from custom_data.text,
// so each player sees the note in their own language.
const startKitNote = (city) => {
  let text = city
    ? `{"translate":"pipinha.city_note.text","with":["${city[0]}","${city[1]}","${city[2]}"]}`
    : `{"translate":"pipinha.city_note.no_city"}`;
  return Item.of(
    `candlelight:note_paper_written[minecraft:custom_name='{"translate":"pipinha.city_note.title","italic":false}',minecraft:custom_data={text:['${text}']}]`
  );
};

const startKitGive = (player, server) => {
  let city = null;
  let chest = false;
  if (!player.stages.has(START_KIT_PENDING_STAGE)) return;
  try {
    city = startKitFindCity(player, server);
  } catch (err) {
    console.error(`[startkit] city search failed, note without coordinates: ${err}`);
  }
  try {
    chest = startKitHasBonusChest(player, server);
  } catch (err) {
    console.error(`[startkit] bonus chest check failed, kit given: ${err}`);
  }
  player.stages.remove(START_KIT_PENDING_STAGE);
  if (!chest) {
    START_KIT_ITEMS.forEach((id) => {
      try {
        player.give(Item.of(id));
      } catch (err) {
        console.error(`[startkit] ${id} failed: ${err}`);
      }
    });
  }
  player.give(startKitNote(city));
  console.info(
    `[startkit] ${player.username} at ${Math.floor(player.x)} ${Math.floor(player.y)} ${Math.floor(player.z)}: ` +
      `kit ${chest ? "left in the bonus chest" : "given"}, city note ${city ? city.join(" ") : "without coordinates"}`
  );
};

PlayerEvents.loggedIn((e) => {
  const { player, server } = e;
  const name = String(player.username);
  server.scheduleInTicks(START_KIT_DELAY, () => {
    let current = null;
    try {
      // The player may have left, died or changed dimension meanwhile.
      current = server.getPlayerList().getPlayerByName(name);
      if (current) startKitGive(current, server);
    } catch (err) {
      console.error(`[startkit] ${name} failed: ${err}`);
    }
  });
});
