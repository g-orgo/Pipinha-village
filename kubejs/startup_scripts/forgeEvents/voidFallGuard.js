console.info("[SOCIETY] voidFallGuard.js loaded");

// Damage side of server_scripts/playerEvents/voidFall.js (which teleports the player):
// - void damage (minecraft:out_of_world) never reaches a player below the world, in any
//   game mode, on a contraption or not. Above the bottom of the world the same damage type
//   is kept, since mods use it for other things. /kill uses generic_kill and still works.
// - after the teleport (VOID_FALL_GUARD_TAG on the player) the landing does no damage.
//
// Startup scripts share one scope: names carry the VOID_FALL_GUARD / voidFallGuard prefix
// and functions only use var (Rhino 2101). The tag is the same VOID_FALL_TAG of voidFall.js.
var VOID_FALL_GUARD_TAG = "pipinhaVoidFall";
var VOID_FALL_GUARD_PRIORITY = Java.loadClass("net.neoforged.bus.api.EventPriority");
var VOID_FALL_GUARD_VOID = Java.loadClass("net.minecraft.world.damagesource.DamageTypes").FELL_OUT_OF_WORLD;
var VOID_FALL_GUARD_FALL = Java.loadClass("net.minecraft.tags.DamageTypeTags").IS_FALL;
var voidFallGuardFailed = false;

function voidFallGuardError(where, err) {
  if (voidFallGuardFailed) return;
  voidFallGuardFailed = true;
  console.error("[voidfall] " + where + " failed (logged once): " + err);
}

function voidFallGuardIsServerPlayer(entity) {
  return entity != null && entity.isPlayer() && !entity.level.isClientSide();
}

NativeEvents.onEvent(
  VOID_FALL_GUARD_PRIORITY.HIGHEST,
  Java.loadClass("net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent"),
  (e) => {
    var entity = null;
    var source = null;
    try {
      entity = e.getEntity();
      if (!voidFallGuardIsServerPlayer(entity)) return;
      source = e.getSource();
      if (source["is(net.minecraft.resources.ResourceKey)"](VOID_FALL_GUARD_VOID)) {
        if (entity.y < entity.level.getMinBuildHeight()) e.setCanceled(true);
        return;
      }
      if (!entity.persistentData.getBoolean(VOID_FALL_GUARD_TAG)) return;
      if (source["is(net.minecraft.tags.TagKey)"](VOID_FALL_GUARD_FALL)) e.setCanceled(true);
    } catch (err) {
      voidFallGuardError("damage guard", err);
    }
  }
);

// No damage sound either, and the event is not cancelled: ParCool and the breakfall guard
// read this same landing.
NativeEvents.onEvent(
  VOID_FALL_GUARD_PRIORITY.HIGHEST,
  Java.loadClass("net.neoforged.neoforge.event.entity.living.LivingFallEvent"),
  (e) => {
    var entity = null;
    try {
      entity = e.getEntity();
      if (!voidFallGuardIsServerPlayer(entity)) return;
      if (entity.persistentData.getBoolean(VOID_FALL_GUARD_TAG)) e.setDamageMultiplier(0);
    } catch (err) {
      voidFallGuardError("landing guard", err);
    }
  }
);
