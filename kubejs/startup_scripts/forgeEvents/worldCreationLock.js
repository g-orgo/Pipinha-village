console.info("[SOCIETY] worldCreationLock.js loaded");

// New worlds are always HARD and always Ilhas Flutuantes (pipinha:ilhas_flutuantes,
// datapack moonlight-global-datapacks/pipinha_ilhas) with the Lost Cities profile
// pipinha_ilhas. No other world type can be created (owner request, 2026-12-24):
// that includes creative and "Re-Create" of a world of another type. The create
// world screen is enforced every frame:
// - difficulty snaps back to HARD and the world type to the islands;
// - "World Type" and "Customize" are hidden, there is nothing left to choose;
// - the Lost Cities "Cities" profile button is disabled (a profile picked there
//   would override the islands one).
// Worlds that already exist are not touched, whatever their type.
// The difficulty lock itself is applied server side (worldCreationLock.js).
const CREATE_WORLD_SCREEN = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen";
const LOST_CITIES_BUTTON = "Cities";
const ISLANDS_PRESET = "pipinha:ilhas_flutuantes";
const ISLANDS_LC_PROFILE = "pipinha_ilhas";
let worldCreationLockFailed = false;
let worldCreationLastScreen = null;

const worldCreationPresetId = (entry) => {
  let holder = entry ? entry.preset() : null;
  let key = null;
  if (!holder) return "";
  key = holder.unwrapKey();
  return key.isPresent() ? String(key.get().location()) : "";
};

const worldCreationIsTypeButton = (widget, CycleButton, WorldTypeEntry) =>
  widget instanceof CycleButton && widget.getValue() instanceof WorldTypeEntry;

const worldCreationIsCustomizeButton = (widget) => {
  let contents = null;
  if (!widget.getMessage) return false;
  contents = widget.getMessage().getContents();
  return !!(contents && contents.getKey && String(contents.getKey()) === "selectWorld.customizeType");
};

const worldCreationFindPreset = (ui, id) => {
  let found = ui.getNormalPresetList().stream().filter((entry) => worldCreationPresetId(entry) === id).findFirst();
  return found.isPresent() ? found.get() : null;
};

// Config.reset clears the profile stored for the new world before the islands one is picked.
const worldCreationSelectIslandsProfile = () => {
  try {
    Java.loadClass("mcjty.lostcities.setup.Config").reset();
    Java.loadClass("mcjty.lostcities.gui.GuiLCConfig").selectProfile(ISLANDS_LC_PROFILE, null);
    Java.loadClass("mcjty.lostcities.gui.LostCitySetup").CLIENT_SETUP.setProfile(ISLANDS_LC_PROFILE);
    console.info(`[worldCreationLock] ${ISLANDS_PRESET} selected: Lost Cities profile ${ISLANDS_LC_PROFILE}`);
  } catch (err) {
    console.error(`[worldCreationLock] islands Lost Cities profile failed: ${err}`);
  }
};

global.enforceWorldCreationDefaults = (screen) => {
  let Difficulty = null;
  let CycleButton = null;
  let WorldTypeEntry = null;
  let ui = null;
  let opened = false;
  let target = null;
  if (worldCreationLockFailed) return;
  try {
    if (!(screen instanceof Java.loadClass(CREATE_WORLD_SCREEN))) return;
    Difficulty = Java.loadClass("net.minecraft.world.Difficulty");
    CycleButton = Java.loadClass("net.minecraft.client.gui.components.CycleButton");
    WorldTypeEntry = Java.loadClass("net.minecraft.client.gui.screens.worldselection.WorldCreationUiState$WorldTypeEntry");
    ui = screen.getUiState();
    if (String(ui.getDifficulty()) !== "HARD") ui.setDifficulty(Difficulty.HARD);

    opened = screen !== worldCreationLastScreen;
    worldCreationLastScreen = screen;
    if (worldCreationPresetId(ui.getWorldType()) !== ISLANDS_PRESET) {
      target = worldCreationFindPreset(ui, ISLANDS_PRESET);
      if (target) ui.setWorldType(target);
      else if (opened) console.error(`[worldCreationLock] world type ${ISLANDS_PRESET} not found`);
    }
    if (opened) console.info(`[worldCreationLock] world type on open: ${worldCreationPresetId(ui.getWorldType())}`);
    if (opened || target) worldCreationSelectIslandsProfile();

    screen.children().forEach((widget) => {
      if (worldCreationIsTypeButton(widget, CycleButton, WorldTypeEntry) || worldCreationIsCustomizeButton(widget)) {
        widget.visible = false;
      } else if (widget.getMessage && String(widget.getMessage().getString()) === LOST_CITIES_BUTTON) {
        widget.active = false;
      }
    });
  } catch (err) {
    worldCreationLockFailed = true;
    console.error(`[worldCreationLock] create world screen enforcement failed: ${err}`);
  }
};

if (Platform.isClientEnvironment()) {
  NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.client.event.ScreenEvent$Render$Pre"), (e) => {
    try {
      global.enforceWorldCreationDefaults(e.getScreen());
    } catch (err) {
      console.error(`[worldCreationLock] render hook failed: ${err}`);
    }
  });
}
