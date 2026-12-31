console.info("[SOCIETY] removedHooks.js loaded");

// The pack's hooks are ReHooked's (pull) and ParCool's pendulum hook (swing). Critters and Companions has
// no option to turn its own off, so a hook that was already in a chest does nothing here.
ItemEvents.rightClicked("crittersandcompanions:grappling_hook", (e) => {
  e.cancel();
});
