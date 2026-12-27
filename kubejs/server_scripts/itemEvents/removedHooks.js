console.info("[SOCIETY] removedHooks.js loaded");

// ReHooked has the only grappling hooks of the pack. ParCool's is off in config/parcool-server.toml
// (action.parcool.grapple); Critters and Companions has no such option, so a hook that was already
// in a chest does nothing here.
ItemEvents.rightClicked("crittersandcompanions:grappling_hook", (e) => {
  e.cancel();
});
