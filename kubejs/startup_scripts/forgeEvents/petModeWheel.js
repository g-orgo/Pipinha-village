console.info("[SOCIETY] petModeWheel.js loaded");

// Tamed pet behaviour mode on the mouse wheel. In the world (no screen open) the wheel never
// changes the hotbar slot; with the crosshair on an owned pet within 5 blocks it cycles its mode.
// Scroll up goes forward (wander, sit, follow), scroll down goes back. The server side
// (server_scripts/entities/petModeWheel.js) checks ownership and distance again and applies it.
const PET_MODE_CHANNEL = "society.pet_mode_wheel";
const PET_MODE_RANGE = 5;
const PET_MODE_PRIORITY = Java.loadClass("net.neoforged.bus.api.EventPriority");
const PET_MODE_TAMABLE = Java.loadClass("net.minecraft.world.entity.TamableAnimal");
const PET_MODE_HORSE = Java.loadClass("net.minecraft.world.entity.animal.horse.AbstractHorse");
const PET_MODE_TAMEABLE_UTILS = Java.loadClass("com.evandev.redomesticate.util.TameableUtils");
const PET_MODE_WHITELIST = "redomesticate:command_whitelist";

// A pet whose mode the owner can change: a Redomesticate command pet or any other TamableAnimal.
// Horses and their kin are excluded, since riding them must keep working.
global.isModePet = (pet) => {
  if (!pet || pet instanceof PET_MODE_HORSE) return false;
  // Mounts and musicians (pet guide "command_exclude") keep their empty-hand click.
  if (global.checkEntityTag(pet, "society:pet_mode_exclude")) return false;
  if (!(pet instanceof PET_MODE_TAMABLE) && !global.checkEntityTag(pet, PET_MODE_WHITELIST)) return false;
  return !!PET_MODE_TAMEABLE_UTILS.isTamed(pet);
};

global.isModePetOf = (player, pet) => {
  if (!global.isModePet(pet) || pet.isPassenger() || pet.isVehicle()) return false;
  return String(PET_MODE_TAMEABLE_UTILS.getOwnerUUIDOf(pet)) === String(player.uuid);
};

if (Platform.isClientEnvironment()) {
  // Owned mode pet under the crosshair within PET_MODE_RANGE of the eyes, or null. The vanilla
  // crosshair only picks entities within 3 blocks, so this casts its own ray, stopped by blocks.
  global.petModeTarget = (mc) => {
    let player = mc.player;
    let eye = player.getEyePosition(1.0);
    let reach = PET_MODE_RANGE;
    let blockHit = player.pick(PET_MODE_RANGE, 1.0, false);
    if (blockHit && String(blockHit.getType()) !== "MISS") reach = eye.distanceTo(blockHit.getLocation());
    let end = eye.add(player.getViewVector(1.0).scale(reach));
    let best = null;
    let bestDist = reach;
    mc.level.getEntitiesWithin(player.getBoundingBox().inflate(PET_MODE_RANGE + 1)).forEach((ent) => {
      let box = null;
      let clip = null;
      let dist = 0;
      if (ent === player || !ent.isPickable()) return;
      box = ent.getBoundingBox().inflate(ent.getPickRadius());
      if (!box.contains(eye)) {
        clip = box.clip(eye, end);
        if (!clip.isPresent()) return;
        dist = eye.distanceTo(clip.get());
      }
      if (dist <= bestDist) {
        best = ent;
        bestDist = dist;
      }
    });
    return best && global.isModePetOf(player, best) ? best : null;
  };

  // LOWEST priority: mods that use the wheel themselves (Create value boxes, backpacks) cancel it
  // first and this handler is skipped. Otherwise the wheel never changes the hotbar slot in the world.
  NativeEvents.onEvent(PET_MODE_PRIORITY.LOWEST, "net.neoforged.neoforge.client.event.InputEvent$MouseScrollingEvent", (e) => {
    let dy = 0;
    let mc = null;
    let pet = null;
    try {
      dy = Number(e.getScrollDeltaY());
      if (dy === 0) return;
      mc = Java.loadClass("net.minecraft.client.Minecraft").getInstance();
      if (mc.screen !== null || !mc.player || mc.player.isSpectator()) return;
      e.setCanceled(true);
      pet = global.petModeTarget(mc);
      if (!pet) return;
      mc.player.sendData(PET_MODE_CHANNEL, { uuid: String(pet.uuid), dir: dy > 0 ? "up" : "down" });
    } catch (err) {
      console.error(`[SOCIETY] petModeWheel scroll failed: ${err}`);
    }
  });
}
