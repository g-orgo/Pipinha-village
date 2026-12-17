console.info("[SOCIETY] islandStartKit.js loaded");

// Ilhas Flutuantes start kit (2026-12-16, owner request): in a world created with
// the pipinha:ilhas_flutuantes world type, every player gets 3 levitite and 1
// gyroscopic propeller bearing (keeps the airship level) on the first login.
// Once per player (stage). The world type is read from the overworld generator
// settings, so normal worlds never get the kit. Log tag: [islandkit].
const ISLAND_SETTINGS = "pipinha:ilhas_flutuantes";
const ISLAND_KIT_STAGE = "pipinha_ilhas_kit";

const islandKitWorldIsIslands = (server) => {
  let generator = null;
  let key = null;
  generator = server.overworld().getChunkSource().getGenerator();
  if (!generator.generatorSettings) return false;
  key = generator.generatorSettings().unwrapKey();
  return key.isPresent() && String(key.get().location()) === ISLAND_SETTINGS;
};

// The spawn should be on an island; logs where the player stands and whether
// there is ground below, so a void spawn shows up in latest.log.
const islandKitLogGround = (player) => {
  let level = player.level;
  let pos = player.blockPosition();
  let ground = -1;
  let y = 0;
  for (y = pos.getY(); y >= level.getMinBuildHeight(); y--) {
    if (!level.getBlockState(pos.atY(y)).isAir()) {
      ground = y;
      break;
    }
  }
  console.info(`[islandkit] ${player.username} at ${pos.getX()} ${pos.getY()} ${pos.getZ()}, ground ${ground < 0 ? "NONE (void)" : "y " + ground}`);
};

PlayerEvents.loggedIn((e) => {
  const { player, server } = e;
  try {
    if (player.stages.has(ISLAND_KIT_STAGE) || !islandKitWorldIsIslands(server)) return;
    player.give(Item.of("aeronautics:levitite", 3));
    player.give("aeronautics:gyroscopic_propeller_bearing");
    player.stages.add(ISLAND_KIT_STAGE);
    console.info(`[islandkit] ${player.username}: start kit given (3 levitite, 1 gyroscopic propeller bearing)`);
    islandKitLogGround(player);
  } catch (err) {
    console.error(`[islandkit] start kit failed: ${err}`);
  }
});
