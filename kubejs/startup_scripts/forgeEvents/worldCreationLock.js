console.info("[SOCIETY] worldCreationLock.js loaded");

// New worlds are always HARD. Outside creative they are also locked to two
// world types: the normal one with the Lost Cities profile from
// defaultconfigs (sunlit_cozy) and Ilhas Flutuantes, the default (pipinha:ilhas_flutuantes,
// datapack moonlight-global-datapacks/pipinha_ilhas) with the profile
// pipinha_ilhas. The create world screen is enforced every frame:
// - difficulty snaps back to HARD (every game mode);
// - outside creative, the "World Type" button only toggles between those two
//   types, "Customize" is hidden and the Lost Cities "Cities" profile button
//   is disabled (a profile there would override the type's profile);
// - Ilhas Flutuantes is the type a new world starts with (owner request,
//   2026-12-19); "Re-Create" keeps the type of the copied world;
// - choosing Ilhas Flutuantes selects the pipinha_ilhas profile (every game
//   mode); leaving it resets the Lost Cities choice;
// - in creative (and the debug world type, only reachable from creative) all
//   world generation options are shown as in vanilla.
// Leaving creative also resets the Lost Cities profile picked on the screen,
// the same reset Lost Cities runs when the screen opens.
// The difficulty lock itself is applied server side (worldCreationLock.js).
const CREATE_WORLD_SCREEN = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen";
const LOST_CITIES_BUTTON = "Cities";
const UNLOCKED_GAME_MODES = ["CREATIVE", "DEBUG"];
const NORMAL_PRESET = "minecraft:normal";
const ISLANDS_PRESET = "pipinha:ilhas_flutuantes";
const ISLANDS_LC_PROFILE = "pipinha_ilhas";
let worldCreationLockFailed = false;
let worldCreationLastScreen = null;
let worldCreationLastUnlocked = null;
let worldCreationLastPreset = null;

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

// Type the screen opens with: a fresh screen comes as minecraft:normal and starts on
// the islands; a re-created world comes without a preset and keeps its own generator.
const worldCreationInitialPreset = (ui) => {
  let preset = worldCreationPresetId(ui.getWorldType());
  let generator = null;
  let key = null;
  let settings = "";
  if (preset !== "") return preset === NORMAL_PRESET ? ISLANDS_PRESET : preset;
  generator = ui.getSettings().selectedDimensions().overworld();
  if (!generator.generatorSettings) return "";
  key = generator.generatorSettings().unwrapKey();
  settings = key.isPresent() ? String(key.get().location()) : "";
  if (settings === ISLANDS_PRESET) return ISLANDS_PRESET;
  return settings === "minecraft:overworld" ? NORMAL_PRESET : "";
};

// Config.reset also clears the profile the Cities screen (or the islands type)
// stored for the new world; resetting only the screen state kept it.
const worldCreationResetLostCities = (why) => {
  try {
    Java.loadClass("mcjty.lostcities.gui.LostCitySetup").CLIENT_SETUP.reset();
    Java.loadClass("mcjty.lostcities.setup.Config").reset();
    console.info(`[worldCreationLock] ${why}: Lost Cities profile reset`);
  } catch (err) {
    console.error(`[worldCreationLock] Lost Cities profile reset failed: ${err}`);
  }
};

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
  let unlocked = false;
  let preset = "";
  let target = null;
  if (worldCreationLockFailed) return;
  try {
    if (!(screen instanceof Java.loadClass(CREATE_WORLD_SCREEN))) return;
    Difficulty = Java.loadClass("net.minecraft.world.Difficulty");
    CycleButton = Java.loadClass("net.minecraft.client.gui.components.CycleButton");
    WorldTypeEntry = Java.loadClass("net.minecraft.client.gui.screens.worldselection.WorldCreationUiState$WorldTypeEntry");
    ui = screen.getUiState();
    if (String(ui.getDifficulty()) !== "HARD") ui.setDifficulty(Difficulty.HARD);

    unlocked = UNLOCKED_GAME_MODES.indexOf(String(ui.getGameMode())) >= 0;
    if (screen !== worldCreationLastScreen) {
      worldCreationLastScreen = screen;
      worldCreationLastUnlocked = unlocked;
      worldCreationLastPreset = null;
      target = worldCreationFindPreset(ui, worldCreationInitialPreset(ui));
      if (target) ui.setWorldType(target);
      console.info(`[worldCreationLock] world type on open: ${worldCreationPresetId(ui.getWorldType())}`);
    } else if (worldCreationLastUnlocked !== unlocked) {
      console.info(`[worldCreationLock] game mode ${ui.getGameMode()}: world generation options ${unlocked ? "unlocked" : "locked"}`);
      if (!unlocked) worldCreationResetLostCities("left creative");
      worldCreationLastUnlocked = unlocked;
      worldCreationLastPreset = null;
    }

    // Outside creative the type button toggles normal <-> islands: any other
    // type the cycle lands on is skipped to the one after the last allowed type.
    // Leaving creative with another type goes back to the default (islands).
    preset = worldCreationPresetId(ui.getWorldType());
    if (!unlocked && preset !== NORMAL_PRESET && preset !== ISLANDS_PRESET) {
      target = worldCreationFindPreset(ui, worldCreationLastPreset === ISLANDS_PRESET ? NORMAL_PRESET : ISLANDS_PRESET);
      if (!target) target = worldCreationFindPreset(ui, NORMAL_PRESET);
      if (target) ui.setWorldType(target);
      preset = worldCreationPresetId(ui.getWorldType());
    }
    if (preset !== worldCreationLastPreset) {
      if (preset === ISLANDS_PRESET) worldCreationSelectIslandsProfile();
      else if (worldCreationLastPreset === ISLANDS_PRESET) worldCreationResetLostCities(`left ${ISLANDS_PRESET}`);
      worldCreationLastPreset = preset;
    }

    screen.children().forEach((widget) => {
      if (worldCreationIsTypeButton(widget, CycleButton, WorldTypeEntry)) {
        widget.visible = true;
      } else if (worldCreationIsCustomizeButton(widget)) {
        widget.visible = unlocked;
      } else if (widget.getMessage && String(widget.getMessage().getString()) === LOST_CITIES_BUTTON) {
        widget.active = unlocked;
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
