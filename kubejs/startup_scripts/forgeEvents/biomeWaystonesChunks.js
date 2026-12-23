console.info("[SOCIETY] biomeWaystonesChunks.js loaded");

// Queue of loaded chunks for the biome waystones. Every chunk that loads in the
// three vanilla dimensions is added once as "dim|cx|cz". The server script
// (server_scripts/biomeWaystones.js) polls it under a per-tick time budget.
// Only this startup script creates global.biomeWaystoneQueue.
const $BwsConcurrentQueue = Java.loadClass("java.util.concurrent.ConcurrentLinkedQueue");
const BWS_QUEUE_MAX = 50000;
const BWS_DIMENSIONS = ["minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"];

if (!global.biomeWaystoneQueue) {
  global.biomeWaystoneQueue = new $BwsConcurrentQueue();
}

let bwsChunkWarned = {};
let bwsQueueFullWarned = false;

const bwsWarnOnce = (key, message) => {
  if (bwsChunkWarned[key]) return;
  bwsChunkWarned[key] = true;
  console.warn("[biomeWaystones] " + message);
};

NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.event.level.ChunkEvent$Load"), (e) => {
  try {
    let level = e.level;
    let chunk = e.chunk;
    if (!level || level.isClientSide()) return;
    let dim = String(level.dimension);
    if (BWS_DIMENSIONS.indexOf(dim) < 0) return;
    if (global.biomeWaystoneQueue.size() > BWS_QUEUE_MAX) {
      if (!bwsQueueFullWarned) {
        bwsQueueFullWarned = true;
        console.warn("[biomeWaystones] queue full, new chunks are skipped");
      }
      return;
    }
    global.biomeWaystoneQueue.add(dim + "|" + chunk.pos.x + "|" + chunk.pos.z);
  } catch (err) {
    bwsWarnOnce("chunkListener", "chunk listener failed: " + err);
  }
});
