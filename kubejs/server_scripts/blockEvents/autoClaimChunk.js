console.info("[SOCIETY] autoClaimChunk.js loaded");

// Auto-claims (FTB Chunks) the chunk where a player places something worth protecting: beds, Create
// machines, chests and other inventories, Society machines, storage networks, waystones. The list
// is global.autoClaimReason (startup_scripts/zz_port_globals_misc.js); furniture and decoration
// never claim. Only placement claims: opening a chest, breaking or walking around never does.
// Claimed chunks are the ones the regen script keeps (sunlit_tools/regen_chunks.py --so-claims).
// Signs and banners are trail markers and sleeping bags are camping gear, so they do not claim.
// Nothing is claimed while the player is aboard a contraption, of Sable (boat, airship) or of Create (train, elevator), nor for a block
// placed on a Sable one: its blocks live in a far away plot, and the land below only passes by. 2026-12-19.

const autoClaimAboard = (player, block) => {
  let sable = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER;
  if (sable.getTrackingOrVehicleSubLevel(player)) return true;
  if (Java.loadClass("com.pipinha.skybound.hull.CreateDecks").aboard(player)) return true;
  return !!sable["getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)"](block.level, block.pos);
};

BlockEvents.placed((e) => {
  try {
    if (!e.player || autoClaimAboard(e.player, e.block)) return;
    global.autoClaimChunk(e.player, e.block);
  } catch (err) {
    console.error(`[SOCIETY] autoClaimChunk failed: ${err}`);
  }
});
