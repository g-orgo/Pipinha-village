console.info("[SOCIETY] petModeWheel.js loaded");

// Tamed pet behaviour mode on the mouse wheel. Scrolling while the crosshair is on an owned
// pet within 4 blocks (no screen open) cycles its mode and cancels the hotbar scroll.
// Scroll up goes forward (wander, sit, follow), scroll down goes back. The server side
// (server_scripts/entities/petModeWheel.js) checks ownership and distance again and applies it.
const PET_MODE_CHANNEL = "society.pet_mode_wheel";
const PET_MODE_RANGE = 4;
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
  NativeEvents.onEvent("net.neoforged.neoforge.client.event.InputEvent$MouseScrollingEvent", (e) => {
    try {
      let dy = Number(e.getScrollDeltaY());
      if (dy === 0) return;
      let mc = Java.loadClass("net.minecraft.client.Minecraft").getInstance();
      if (mc.screen !== null || !mc.player) return;
      let hit = mc.hitResult;
      if (!hit || String(hit.getType()) !== "ENTITY") return;
      let pet = hit.getEntity();
      if (!pet || mc.player.distanceTo(pet) > PET_MODE_RANGE) return;
      if (!global.isModePetOf(mc.player, pet)) return;
      e.setCanceled(true);
      mc.player.sendData(PET_MODE_CHANNEL, { uuid: String(pet.uuid), dir: dy > 0 ? "up" : "down" });
    } catch (err) {
      console.error(`[SOCIETY] petModeWheel scroll failed: ${err}`);
    }
  });
}
