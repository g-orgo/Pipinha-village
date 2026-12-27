console.info("[SOCIETY] petFirstInteraction.js loaded");

const PET_FIRST_PRIORITY = Java.loadClass("net.neoforged.bus.api.EventPriority");
const ENTITY_INTERACT_EVENT = Java.loadClass("net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$EntityInteract");
const PET_FIRST_RESULT = Java.loadClass("net.minecraft.world.InteractionResult");
const PET_FIRST_DEBUG = true;
global.runtime.petFirstInteractionTicks = {};
let petFirstInteractionErrorLogged = false;
let carryOnPickupErrorLogged = false;

// Carry On listens to this same event at HIGH and gives up on a cancelled click, and this script
// cancels the owner's empty-hand clicks (pets, and any animal due its daily petting) at HIGHEST.
// So the click is offered to Carry On first. It checks everything by itself: carry key held
// (Shift), both hands empty, distance, size, owner and blacklist. False leaves the click as it was.
global.carryOnPickup = (player, target) => {
  if (!Platform.isLoaded("carryon")) return false;
  try {
    return !!Java.loadClass("tschipp.carryon.common.carry.PickupHandler").tryPickupEntity(player, target, null);
  } catch (err) {
    if (!carryOnPickupErrorLogged) {
      carryOnPickupErrorLogged = true;
      console.error(`[SOCIETY] carryOnPickup failed: ${err}`);
    }
    return false;
  }
};

// Redomesticate may cancel tameable-animal clicks before ItemEvents sees them.
// Intercept an unpetted pet first, then let the normal animal handler apply affection.
// Taming by petting (petTaming.js) runs before it, so one click on a wild animal of
// #society:tame_by_petting tames it and, when it is due, also pets it.
NativeEvents.onEvent(PET_FIRST_PRIORITY.HIGHEST, ENTITY_INTERACT_EVENT, (e) => {
  let player = null;
  let target = null;
  let eventHand = null;
  let hand = "";
  let item = null;
  let level = null;
  let server = null;
  let uuid = "";
  let now = NaN;
  let ticks = null;
  let shouldPetFirst = false;
  let pettable = false;
  let showHearts = false;
  let taming = "none";
  try {
    player = e.getEntity();
    if (!player || player.isFake()) return;
    target = e.getTarget();
    eventHand = e.getHand();
    hand = String(eventHand);
    level = player.level;
    if (level.isClientSide()) return;
    server = player.server;
    uuid = String(target.uuid);
    now = Number(level.getLevelData().getGameTime());
    ticks = global.runtime.petFirstInteractionTicks;
    if (hand === "OFF_HAND" && ticks[uuid] === now) {
      e.setCanceled(true);
      return;
    }
    item = player.getItemInHand(eventHand);
    if (hand === "MAIN_HAND" && item.isEmpty() && global.carryOnPickup(player, target)) {
      e.setCanceled(true);
      e.setCancellationResult(PET_FIRST_RESULT.SUCCESS);
      if (PET_FIRST_DEBUG) console.info(`[SOCIETY] carry-on pickup: player=${player.username} target=${target.type}`);
      return;
    }
    // Before the owner checks below, so this same click already counts as the owner's.
    if (global.petTaming) global.petTaming.adoptOwnerless(player, target);
    // A right click never changes the owned pet's mode; the pet wheel does (hold Shift + right click, client_scripts/petWheel.js).
    // Empty hand: cancelled, so Redomesticate's own cycle (Mob.interact) never runs. The off hand counts
    // too: an item the animal does not take in the main hand is followed by a click of the empty off hand.
    if (item.isEmpty() && !global.keepsOwnClick(target) && global.isModePetOf(player, target)) {
      e.setCanceled(true);
      e.setCancellationResult(PET_FIRST_RESULT.PASS);
    }
    // With an item the click must still reach the animal (food, golden treats, dyes...), but an
    // unused item makes vanilla toggle sit (any TamableAnimal) and Redomesticate cycle the wolf's
    // command. The mode is saved here and put back one tick later.
    if (!item.isEmpty() && global.isModePetOf(player, target)) global.petModeKeepAfterClick(player, target);
    taming = global.petTaming ? global.petTaming.onClick(player, target, hand, item, level) : "none";
    if (taming === "refused") {
      e.setCanceled(true);
      return;
    }
    if (taming === "tamed") {
      e.setCanceled(true);
      e.setCancellationResult(PET_FIRST_RESULT.SUCCESS);
    }
    // Petting a wild big animal gives hearts but does not tame it: say which item does.
    if (taming === "none" && global.petTaming && hand === "MAIN_HAND" && item.isEmpty()) global.petTaming.hintItem(player, target);
    shouldPetFirst = global.sunlitShouldPetFirst(hand, player, item, target, level);
    // Every animal of the pack: husbandry animals, pets and any other animal (petTaming.js).
    pettable = global.isPettableAnimal(target);
    if (pettable) {
      console.info(`[SOCIETY] pet-first check: target=${target.type} hand=${hand} day=${global.getDay(level)} last=${target.persistentData.getInt("ageLastPet")} item=${item.id} should=${shouldPetFirst}`);
    }
    // Any other click of the owner still counts as company (server_scripts/entities/petBond.js).
    if (!shouldPetFirst && taming === "none" && hand === "MAIN_HAND" && global.runtime.petBond) {
      global.runtime.petBond.act(player, target, "click");
    }
    // An empty-hand click after today's petting only shows the hearts HUD. Redomesticate and
    // vanilla consume the owner's click on a tamed animal (sit, follow) before animalBase.js
    // sees it, so the HUD is sent from here and the click is not cancelled.
    showHearts = !shouldPetFirst && taming !== "tamed" && pettable && hand === "MAIN_HAND" && item.isEmpty();
    if (!shouldPetFirst && taming !== "tamed" && !showHearts) return;

    Object.keys(ticks).forEach((key) => {
      if (ticks[key] !== now) delete ticks[key];
    });
    ticks[uuid] = now;
    if (showHearts) {
      global.handleHusbandryBase(hand, player, item, target, level, server);
      return;
    }
    if (!shouldPetFirst) return;
    // Redomesticate may consume an unpetted pet click before KubeJS ItemEvents runs.
    e.setCanceled(true);
    if (PET_FIRST_DEBUG) console.info(`[SOCIETY] pet-first: player=${player.username} target=${target.type} hand=${hand} day=${global.getDay(level)} item=${item.id}`);
    global.handleHusbandryBase(hand, player, item, target, level, server);
    server.scheduleInTicks(1, () => {
      let vehicle = player.getVehicle();
      if (vehicle && String(vehicle.uuid) === uuid) player.stopRiding();
    });
  } catch (err) {
    if (!petFirstInteractionErrorLogged) {
      petFirstInteractionErrorLogged = true;
      console.error(`[SOCIETY] petFirstInteraction failed: ${err}`);
    }
  }
});
