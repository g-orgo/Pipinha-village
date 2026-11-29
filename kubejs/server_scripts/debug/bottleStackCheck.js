console.info("[SOCIETY] bottleStackCheck.js loaded");

// Diagnostic for the empty glass bottle stack size (owner saw it stop at 16, 2026-11-29).
// On login, logs "[bottlestack]" lines in logs/latest.log: the default max stack of a new glass bottle
// and, for each glass bottle stack in the player's inventory, its count, max stack and components.
// Observes only. Turn off once the owner confirms in game.
const BOTTLE_STACK_DEBUG = true;

PlayerEvents.loggedIn((e) => {
  if (!BOTTLE_STACK_DEBUG) return;
  let player = e.player;
  let inv;
  let stack;
  let i = 0;
  try {
    console.info(`[bottlestack] new minecraft:glass_bottle max=${Item.of("minecraft:glass_bottle").getMaxStackSize()}`);
    inv = player.getInventory();
    for (i = 0; i < inv.getContainerSize(); i++) {
      stack = inv.getItem(i);
      if (stack.isEmpty() || String(stack.id) != "minecraft:glass_bottle") continue;
      console.info(
        `[bottlestack] slot=${i} count=${stack.getCount()} max=${stack.getMaxStackSize()} components=${stack.getComponentsPatch()}`
      );
    }
  } catch (err) {
    console.error(`[bottlestack] check failed: ${err}`);
  }
});
