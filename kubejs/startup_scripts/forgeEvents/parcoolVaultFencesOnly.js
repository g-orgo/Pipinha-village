console.info("[SOCIETY] parcoolVaultFencesOnly.js loaded");

// ParCool 4.x vault has no key: it starts by itself whenever the player runs into any
// obstacle between step height and 1.5 blocks, so running at a block, a chest or a crop
// box made the player hop over it. In the pack the vault is kept only for fence-like
// obstacles (block tag #society:parkour_vaultable: fences, fence gates, walls).
//
// ParCool posts ParCoolActionEvent$TryToStart every tick before Vault.canStart(), on both
// sides (client for the local player, server for the rest), so the obstacle is not known
// yet. This listener probes the blocks ahead along the horizontal movement, takes the
// nearest one that rises above step height and cancels the vault unless it is in the tag.
// The airborne rule (vault only on the ground) stays in parcoolBreakfallGuard.js.
//
// Rhino 2101: no const/let inside nested blocks; everything is declared at the top.
const PCV_VAULT_ACTION = Java.loadClass("com.alrex.parcool.common.action.impl.Vault");
const PCV_BLOCK_POS = Java.loadClass("net.minecraft.core.BlockPos");
const PCV_TAG_KEY = Java.loadClass("net.minecraft.tags.TagKey");
const PCV_REGISTRIES = Java.loadClass("net.minecraft.core.registries.Registries");
const PCV_BUILT_IN = Java.loadClass("net.minecraft.core.registries.BuiltInRegistries");
const PCV_RESOURCE_LOCATION = Java.loadClass("net.minecraft.resources.ResourceLocation");
const PCV_AXIS_Y = Java.loadClass("net.minecraft.core.Direction$Axis").Y;
const PCV_VAULTABLE = PCV_TAG_KEY.create(
  PCV_REGISTRIES.BLOCK,
  PCV_RESOURCE_LOCATION.parse("society:parkour_vaultable")
);
// Vault.canStart() looks up to about 2 blocks ahead of a sprinting player.
const PCV_PROBE_STEP = 0.2;
const PCV_PROBE_REACH = 2.4;
// Heights above the feet where a vaultable obstacle can be (vault clears up to 1.5).
const PCV_PROBE_HEIGHTS = [0.7, 1.2];
// Diagnostic log of each decision (at most one per second per side). Turn off only after
// the owner confirms in game.
const PCV_DEBUG = true;

global.parcoolVaultErrorLogged = false;
global.parcoolVaultLastLog = { client: 0, server: 0 };

const pcvError = (where, err) => {
  if (global.parcoolVaultErrorLogged) return;
  global.parcoolVaultErrorLogged = true;
  console.error(`[SOCIETY] parcool vault: ${where} failed (logged once): ${err}`);
};

const pcvDebug = (level, message) => {
  let side = "server";
  let now = 0;
  if (!PCV_DEBUG) return;
  try {
    side = level.isClientSide() ? "client" : "server";
    now = Date.now();
    if (now - global.parcoolVaultLastLog[side] < 1000) return;
    global.parcoolVaultLastLog[side] = now;
    console.info(`[SOCIETY] [parcoolvault] ${side}: ${message}`);
  } catch (err) {
    pcvError("debug log", err);
  }
};

// Nearest block ahead that rises above step height, or null when the path is clear.
const pcvFindObstacle = (player, level, dirX, dirZ) => {
  let feetY = player.getY();
  let stepTop = feetY + 0.6;
  let d = PCV_PROBE_STEP;
  let i = 0;
  let pos = null;
  let state = null;
  let shape = null;
  let seen = {};
  let key = "";
  try {
    stepTop = feetY + Number(player.maxUpStep());
  } catch (err) {
    stepTop = feetY + 0.6;
  }
  for (d = PCV_PROBE_STEP; d <= PCV_PROBE_REACH; d += PCV_PROBE_STEP) {
    for (i = 0; i < PCV_PROBE_HEIGHTS.length; i++) {
      pos = PCV_BLOCK_POS.containing(
        player.getX() + dirX * d,
        feetY + PCV_PROBE_HEIGHTS[i],
        player.getZ() + dirZ * d
      );
      key = `${pos.getX()},${pos.getY()},${pos.getZ()}`;
      if (seen[key]) continue;
      seen[key] = true;
      state = level.getBlockState(pos);
      if (state.isAir()) continue;
      shape = state.getCollisionShape(level, pos);
      if (shape.isEmpty()) continue;
      if (pos.getY() + shape.max(PCV_AXIS_Y) <= stepTop + 0.01) continue;
      return state;
    }
  }
  return null;
};

NativeEvents.onEvent(
  Java.loadClass("com.alrex.parcool.api.action.ParCoolActionEvent$TryToStart"),
  (e) => {
    let action = null;
    let player = null;
    let level = null;
    let dx = 0;
    let dz = 0;
    let len = 0;
    let obstacle = null;
    let blockId = "";
    try {
      action = e.getAction();
      if (!(action instanceof PCV_VAULT_ACTION)) return;
      player = e.getPlayer();
      level = player.level;
      dx = player.getX() - player.xo;
      dz = player.getZ() - player.zo;
      len = Math.sqrt(dx * dx + dz * dz);
      // Standing or walking slowly: Vault.canStart() fails on its own.
      if (len < 0.05) return;
      obstacle = pcvFindObstacle(player, level, dx / len, dz / len);
      if (obstacle === null) {
        // No block ahead (entity or nothing): no fence, so no vault.
        e.setCanceled(true);
        return;
      }
      blockId = String(PCV_BUILT_IN.BLOCK.getKey(obstacle.getBlock()));
      if (obstacle["is(net.minecraft.tags.TagKey)"](PCV_VAULTABLE)) {
        pcvDebug(level, `${blockId} ahead -> vault allowed`);
        return;
      }
      e.setCanceled(true);
      pcvDebug(level, `${blockId} ahead -> vault blocked`);
    } catch (err) {
      pcvError("TryToStart", err);
    }
  }
);
