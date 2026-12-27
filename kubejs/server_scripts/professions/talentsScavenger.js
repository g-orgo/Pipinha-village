console.info("[SOCIETY] talentsScavenger.js (server) loaded");

// Scavenger talent: while the scavenger crouches, the action bar tells how far and which way the nearest
// loot container not opened yet is. Containers are asked one by one from the nearest, because Lootr reads
// who opened each one from its saved data.
const $ScavengerLootr = Java.loadClass("noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity");
const SCAVENGER_HINT_TICKS = 20;
const SCAVENGER_MAX_ASKED = 12;
// Eight ways, clockwise from the south (atan2 of -x, z).
const SCAVENGER_WAYS = ["south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"];

const scavengerNear = (player, radius) => {
  let level = player.level;
  let pos = player.blockPosition();
  let found = [];
  let cx, cz, chunk;
  for (cx = (pos.x - radius) >> 4; cx <= (pos.x + radius) >> 4; cx++) {
    for (cz = (pos.z - radius) >> 4; cz <= (pos.z + radius) >> 4; cz++) {
      chunk = level.getChunkSource().getChunkNow(cx, cz);
      if (!chunk) continue;
      chunk.getBlockEntities().values().forEach((entity) => {
        let at, dx, dy, dz, distance;
        if (!(entity instanceof $ScavengerLootr)) return;
        at = entity.getBlockPos();
        dx = at.x - pos.x;
        dy = at.y - pos.y;
        dz = at.z - pos.z;
        distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance <= radius) found.push({ entity: entity, dx: dx, dy: dy, dz: dz, distance: distance });
      });
    }
  }
  return found.sort((a, b) => a.distance - b.distance).slice(0, SCAVENGER_MAX_ASKED);
};

const scavengerHint = (spot) => {
  let blocks = `${Math.max(1, Math.round(spot.distance))}`;
  let way;
  if (Math.abs(spot.dx) < 3 && Math.abs(spot.dz) < 3 && Math.abs(spot.dy) >= 3) {
    return Text.translatable(`society.profession.scavenger_hint.${spot.dy > 0 ? "above" : "below"}`, blocks);
  }
  way = SCAVENGER_WAYS[(Math.round(Math.atan2(-spot.dx, spot.dz) / (Math.PI / 4)) + 8) % 8];
  return Text.translatable("society.profession.scavenger_hint", blocks, Text.translatable(`society.profession.direction.${way}`));
};

PlayerEvents.tick((e) => {
  let player = e.player;
  let tier, spot;
  if (!player || player.isFake() || !player.isCrouching() || global.playerTicks(player) % SCAVENGER_HINT_TICKS != 0) return;
  tier = global.talentTier(player, "scavenger");
  if (tier === 0) return;
  try {
    spot = scavengerNear(player, global.SCAVENGER_TALENT.hintRadius[tier - 1]).find((near) => !near.entity.hasServerOpened(player));
    if (spot) player.setStatusMessage(scavengerHint(spot).gold());
  } catch (err) {
    console.error(`[professions] scavenger hint failed: ${err}`);
  }
});
