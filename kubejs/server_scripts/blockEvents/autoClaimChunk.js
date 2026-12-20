console.info("[SOCIETY] autoClaimChunk.js loaded");

// Auto-claims (FTB Chunks) the chunk where a player deliberately places something that needs a
// loaded chunk or is worth protecting: every block with a block entity (chests, barrels, furnaces,
// crab traps, Society machines, Create parts...) and every bed. Only placement claims: opening a
// chest, breaking or walking around never does. Claimed chunks are the ones the regen script keeps
// (sunlit_tools/regen_chunks.py --so-claims). Signs and banners are trail markers and sleeping bags
// are camping gear, so they do not claim. 2026-11-11, owner request; sleeping bags 2026-12-16.
// Nothing is claimed while the player is aboard a Sable contraption (boat, airship), nor for a block
// placed on one: its blocks live in a far away plot, and the land below only passes by. 2026-12-19.

const autoClaimAboard = (player, block) => {
  let sable = Java.loadClass("dev.ryanhcode.sable.Sable").HELPER;
  if (sable.getTrackingOrVehicleSubLevel(player)) return true;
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
