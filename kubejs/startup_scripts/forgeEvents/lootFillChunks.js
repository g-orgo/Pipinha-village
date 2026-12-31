console.info("[SOCIETY] lootFillChunks.js loaded");

// Queue of loaded chunks for the empty container check. Every chunk that loads in the three vanilla
// dimensions is added as "dim|cx|cz"; server_scripts/loot/emptyContainerLoot.js drains it under a small
// per-tick time budget. Repeats are harmless: each container carries its own "already checked" flag.
// Chunks without any block entity, which are most of them, stay out of the queue.
// Only this startup script creates global.pipinhaLootFillQueue.
const $LootFillQueue = Java.loadClass("java.util.concurrent.ConcurrentLinkedQueue");
const LOOT_FILL_DIMENSIONS = ["minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"];

global.pipinhaLootFillQueue = new $LootFillQueue();

let lootFillChunkWarned = false;

NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.event.level.ChunkEvent$Load"), global.timed("lootFillChunks", (e) => {
  // declared outside the try: Rhino fails with "redeclaration of var" on a const destructured inside it
  let level = null, pos = null, dim = "";
  try {
    level = e.level;
    if (!level || level.isClientSide()) return;
    dim = String(level.dimension);
    if (LOOT_FILL_DIMENSIONS.indexOf(dim) < 0) return;
    if (e.chunk.getBlockEntitiesPos().isEmpty()) return;
    pos = e.chunk.pos;
    global.pipinhaLootFillQueue.add(`${dim}|${pos.x}|${pos.z}`);
  } catch (err) {
    if (!lootFillChunkWarned) console.warn(`[lootFill] chunk listener failed: ${err}`);
    lootFillChunkWarned = true;
  }
}));
