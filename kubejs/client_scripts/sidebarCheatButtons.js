// FTB Library sidebar (inventory, top left): the gamemode, day, night and rain buttons only exist in creative.
// The mod shows them to every operator, so they were easy to hit by accident in survival.
// The condition is read each time a screen builds the sidebar; the mod closes the gap left by an empty row.
const $CheatSidebarEvent = Java.loadClass("dev.ftb.mods.ftblibrary.api.sidebar.SidebarButtonCreatedEvent");
const $CheatSidebarConsumer = Java.loadClass("java.util.function.Consumer");
const $CheatSidebarCondition = Java.loadClass("java.util.function.BooleanSupplier");
const $CheatSidebarMinecraft = Java.loadClass("net.minecraft.client.Minecraft");

const CHEAT_SIDEBAR_PREFIX = "ftblibrary:toggle/";

const cheatSidebarHook = () => {
  const inCreative = new $CheatSidebarCondition({
    getAsBoolean: () => {
      let player = $CheatSidebarMinecraft.getInstance().player;
      return player ? player.isCreative() : false;
    },
  });
  const listener = new $CheatSidebarConsumer({
    accept: (event) => {
      let button = event.getButton();
      let id = String(button.getId());
      if (id.indexOf(CHEAT_SIDEBAR_PREFIX) !== 0) return;
      button.addVisibilityCondition(inCreative);
      console.info("[sidebarCheatButtons] creative only: " + id);
    },
  });
  $CheatSidebarEvent.EVENT.register(listener);
};

// Listeners outlive a script reload, so register only once per session.
if (!global.runtime.cheatSidebarHooked) {
  global.runtime.cheatSidebarHooked = true;
  cheatSidebarHook();
}
