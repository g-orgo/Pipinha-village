console.info("[SOCIETY] voidFall.js loaded");

// Falling into the void never hurts a player (2026-12-19, owner request; same behaviour as
// the FTB Skies 2 Aero pack): below the world the player goes back to the top of the same
// column and falls again, without damage on landing.
// This file moves the player. The damage side (void damage and the fall after the teleport)
// is in startup_scripts/forgeEvents/voidFallGuard.js, which reads VOID_FALL_TAG.
//
// - The vanilla void hurts below min_y - 64. The teleport comes VOID_FALL_DEPTH blocks under
//   min_y, before that: y -120 in the overworld, y -56 in the End and in the Lost City.
// - Standing or sitting on a Sable contraption that is not sinking: the player stays there,
//   whatever the height (the End holds ships around y -41). The guard blocks the damage.
// - On a contraption that keeps sinking for VOID_FALL_SINK_TICKS: the player is taken out.
//   Only the player goes up, the contraption and other vehicles stay.
// - Flying players (creative, spectator) are left alone.
// - Dimensions with a roof (Nether, Skull Cavern): the highest safe floor under the roof.
//
// It runs in the server tick, not in the player tick: after the player tick the connection
// puts the player back at the position of the start of the tick, undoing the teleport.
// Log tag: [voidfall].
const VOID_FALL_TAG = "pipinhaVoidFall";
const VOID_FALL_DEPTH = 56;
// Blocks per second, downwards, from which a contraption counts as sinking.
const VOID_FALL_SINK_SPEED = 2;
const VOID_FALL_SINK_TICKS = 40;
// A jump on the deck leaves the ground for about 12 ticks.
const VOID_FALL_ABOARD_TICKS = 20;
// Landing and damage happen together; the protection ends some ticks later.
const VOID_FALL_LANDED_TICKS = 5;
const VOID_FALL_SLOW_TICKS = 60;
const VOID_FALL_ROOFED = ["society:skull_cavern"];
const VOID_FALL_SEARCH_RADIUS = 32;

// Player UUID -> { lastAboard, sinking, landed, failed }
const voidFallStates = {};

const voidFallSubLevel = (player) =>
  Java.loadClass("dev.ryanhcode.sable.Sable").HELPER.getTrackingOrVehicleSubLevel(player);

// "no" (falling), "held" (contraption that holds its height) or "sinking".
const voidFallAboard = (player, state, now) => {
  let ship = voidFallSubLevel(player);
  if (!ship) {
    state.sinking = 0;
    return "no";
  }
  if (player.onGround() || player.isPassenger() || player.onClimbable()) state.lastAboard = now;
  if (now - state.lastAboard > VOID_FALL_ABOARD_TICKS) {
    state.sinking = 0;
    return "no";
  }
  state.sinking = Number(ship.latestLinearVelocity.y()) < -VOID_FALL_SINK_SPEED ? state.sinking + 1 : 0;
  return state.sinking >= VOID_FALL_SINK_TICKS ? "sinking" : "held";
};

const voidFallBlockPos = (x, y, z) => {
  let BlockPos = Java.loadClass("net.minecraft.core.BlockPos");
  return new BlockPos(x, y, z);
};

// Height of the highest safe floor under the roof of this column, or null.
const voidFallFloor = (level, x, z) => {
  let Direction = Java.loadClass("net.minecraft.core.Direction");
  let Blocks = Java.loadClass("net.minecraft.world.level.block.Blocks");
  let y = level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 1;
  let underRoof = false;
  let air = 0;
  let pos = null;
  let block = null;
  for (; y >= level.getMinBuildHeight(); y--) {
    pos = voidFallBlockPos(x, y, z);
    block = level.getBlockState(pos);
    if (block.isAir()) {
      if (underRoof) air++;
      continue;
    }
    if (air >= 2 && block.getFluidState().isEmpty() && block.isFaceSturdy(level, pos, Direction.UP)
      && !block["is(net.minecraft.world.level.block.Block)"](Blocks.MAGMA_BLOCK)) return y + 1;
    underRoof = true;
    air = 0;
  }
  return null;
};

const voidFallTarget = (player, level) => {
  let dimension = String(level.dimension);
  let x = Math.floor(player.x);
  let z = Math.floor(player.z);
  let ring = 0;
  let i = 0;
  let j = 0;
  let floor = null;
  if (level.dimensionType().hasCeiling() || VOID_FALL_ROOFED.indexOf(dimension) >= 0) {
    for (ring = 0; ring <= VOID_FALL_SEARCH_RADIUS; ring += 4) {
      for (i = -ring; i <= ring; i += 4) {
        for (j = -ring; j <= ring; j += 4) {
          if (Math.max(Math.abs(i), Math.abs(j)) !== ring) continue;
          floor = voidFallFloor(level, x + i, z + j);
          if (floor !== null) return [x + i + 0.5, floor, z + j + 0.5];
        }
      }
    }
  }
  return [player.x, level.getMaxBuildHeight(), player.z];
};

const voidFallSendUp = (player, state, why) => {
  let level = player.level;
  let target = voidFallTarget(player, level);
  let from = [player.x, player.y, player.z].map((v) => Math.round(v)).join(" ");
  player.persistentData.putBoolean(VOID_FALL_TAG, true);
  player["teleportTo(net.minecraft.server.level.ServerLevel,double,double,double,float,float)"](
    level, target[0], target[1], target[2], player.getYRot(), player.getXRot()
  );
  player.setOnGround(false);
  player.resetFallDistance();
  player.potionEffects.add("minecraft:slow_falling", VOID_FALL_SLOW_TICKS, 3, false, false);
  state.lastAboard = -1000;
  state.sinking = 0;
  state.landed = 0;
  console.info(`[voidfall] ${player.username} ${String(level.dimension)} ${from} -> y ${Math.round(target[1])} (${why})`);
};

// The protection of the fall ends when the player lands or flies by their own means.
const voidFallCheckLanding = (player, state) => {
  let landed = player.onGround() || player.isInWater() || player.isInLava() || player.isPassenger()
    || player.onClimbable() || player.getAbilities().flying;
  state.landed = landed ? state.landed + 1 : 0;
  if (state.landed < VOID_FALL_LANDED_TICKS) return;
  state.landed = 0;
  player.persistentData.remove(VOID_FALL_TAG);
};

const voidFallTick = (player, state, now) => {
  let aboard = "no";
  if (!player.isAlive()) return;
  if (player.persistentData.getBoolean(VOID_FALL_TAG)) voidFallCheckLanding(player, state);
  if (player.y >= player.level.getMinBuildHeight() - VOID_FALL_DEPTH) {
    state.sinking = 0;
    return;
  }
  if (player.isSpectator() || player.getAbilities().flying) return;
  aboard = voidFallAboard(player, state, now);
  if (aboard === "held") return;
  voidFallSendUp(player, state, aboard === "sinking" ? "sinking contraption" : "fell");
};

ServerEvents.tick((e) => {
  const { server } = e;
  let now = server.getTickCount();
  server.players.forEach((player) => {
    let id = String(player.uuid);
    let state = voidFallStates[id] || (voidFallStates[id] = { lastAboard: -1000, sinking: 0, landed: 0, failed: false });
    try {
      voidFallTick(player, state, now);
    } catch (err) {
      if (!state.failed) console.error(`[voidfall] tick failed (logged once per player): ${err}`);
      state.failed = true;
    }
  });
});

PlayerEvents.loggedOut((e) => {
  delete voidFallStates[String(e.player.uuid)];
});
