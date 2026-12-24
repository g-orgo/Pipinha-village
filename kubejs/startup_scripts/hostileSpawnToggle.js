// Hostile mob spawn toggle, next to the difficulty button.
//
// The difficulty is always HARD and can't be changed (worldCreationLock.js), so
// the only choice left to the player is whether hostile mobs spawn. A 20x20
// toggle sits right of the difficulty button in two places:
// - Options screen inside a singleplayer world: flips the world setting now.
// - Create world screen (Game tab): picked before the world exists, written to
//   the new world on its first load (server_scripts/hostileSpawnToggle.js).
//
// The setting lives in server.persistentData (HOSTILE_TOGGLE_KEY, missing =
// mobs spawn). This file owns the buttons and the setting. The blocking is done by our own
// mod (custom-mods/pipinha_society, HostileSpawnGuard), which reads the same key: every
// hostile mob is blocked except the short list in HostileRule (bosses, raids, spawn eggs,
// commands, named, leashed, owned). Turning it on also clears the ones already loaded,
// structure mobs included; the ones in unloaded chunks go away when those chunks load.
//
// The button texture follows the active resource packs: with Excalibur selected
// it uses hostile_spawns_excalibur.png, otherwise the vanilla styled
// hostile_spawns.png (both from sunlit_tools/gen_hostile_toggle_icons.py).
//
// Inside functions only `var` (Rhino "redeclaration of var" bug, see
// replayViewerButton.js). Top level names carry the HOSTILE_TOGGLE / hostileToggle
// prefix because startup scripts share one scope.

var HOSTILE_TOGGLE_KEY = "sunlitHostileSpawnsOff";
var HOSTILE_TOGGLE_OPTIONS_SCREEN = "net.minecraft.client.gui.screens.options.OptionsScreen";
var HOSTILE_TOGGLE_CREATE_SCREEN = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen";
var HOSTILE_TOGGLE_LOCK_BUTTON = "net.minecraft.client.gui.components.LockIconButton";
var HOSTILE_TOGGLE_CYCLE_BUTTON = "net.minecraft.client.gui.components.CycleButton";
var HOSTILE_TOGGLE_DIFFICULTY = "net.minecraft.world.Difficulty";
var HOSTILE_TOGGLE_SIZE = 20;
var hostileToggleUiFailed = false;
var hostileToggleCreate = null;

global.isHostileSpawnsOff = function (server) {
  return server != null && server.persistentData.getBoolean(HOSTILE_TOGGLE_KEY);
};

global.setHostileSpawnsOff = function (server, off) {
  server.persistentData.putBoolean(HOSTILE_TOGGLE_KEY, off);
  console.info("[hostileSpawnToggle] hostile spawns " + (off ? "OFF" : "ON"));
  if (!off) return;
  try {
    var removed = Java.loadClass("com.pipinha.society.HostileSpawnGuard").clear(server);
    console.info("[hostileSpawnToggle] removed " + removed + " hostile mobs");
  } catch (err) {
    console.error("[hostileSpawnToggle] removing hostile mobs failed: " + err);
  }
};

// Choice made on the create world screen, applied by the server script on the
// new world's first load. "none" = nothing pending. Never store null: global is a Java map and
// reading a key whose value is null throws in KubeJS's Rhino (NativeJavaMap.get).
global.runtime.pendingHostileSpawnsOff = "none";

function hostileToggleClient() {
  return Java.loadClass("net.minecraft.client.Minecraft").getInstance();
}

// 1.21 buttons draw GUI atlas sprites (textures/gui/sprites/<folder>/<state>[_highlighted].png),
// cut from the old 64x64 sheets; returns the sprite folder for the active style.
function hostileToggleTexture() {
  var excalibur = false;
  hostileToggleClient().getResourcePackRepository().getSelectedIds().forEach((id) => {
    if (String(id).toLowerCase().indexOf("excalibur_v1") >= 0) excalibur = true;
  });
  return excalibur ? "hostile_spawns_excalibur" : "hostile_spawns";
}

function hostileToggleButton(texture, state, key, onPress) {
  var Tooltip = Java.loadClass("net.minecraft.client.gui.components.Tooltip");
  var ImageButton = Java.loadClass("net.minecraft.client.gui.components.ImageButton");
  var WidgetSprites = Java.loadClass("net.minecraft.client.gui.components.WidgetSprites");
  var ResourceLocation = Java.loadClass("net.minecraft.resources.ResourceLocation");
  var sprites = new WidgetSprites(
    ResourceLocation.fromNamespaceAndPath("kubejs", texture + "/" + state),
    ResourceLocation.fromNamespaceAndPath("kubejs", texture + "/" + state + "_highlighted")
  );
  var label = Component.translatable(key);
  var button = new ImageButton(0, 0, HOSTILE_TOGGLE_SIZE, HOSTILE_TOGGLE_SIZE, sprites, onPress, label);
  button.setTooltip(Tooltip.create(label));
  return button;
}

// Two image buttons on the same spot, only the one matching the state is visible.
function hostileTogglePair(event, isOff, onChange) {
  var texture = hostileToggleTexture();
  var pair = { on: null, off: null };
  pair.show = (off) => {
    pair.on.visible = !off;
    pair.off.visible = off;
  };
  pair.place = (x, y) => {
    pair.on.setPosition(x, y);
    pair.off.setPosition(x, y);
  };
  pair.on = hostileToggleButton(texture, "on", "sunlit.hostile_spawns.on", () => {
    pair.show(true);
    onChange(true);
  });
  pair.off = hostileToggleButton(texture, "off", "sunlit.hostile_spawns.off", () => {
    pair.show(false);
    onChange(false);
  });
  event.addListener(pair.on);
  event.addListener(pair.off);
  pair.show(isOff);
  return pair;
}

function hostileToggleIsDifficulty(widget) {
  try {
    if (!(widget instanceof Java.loadClass(HOSTILE_TOGGLE_CYCLE_BUTTON))) return false;
    var value = widget.getValue();
    return value != null && value instanceof Java.loadClass(HOSTILE_TOGGLE_DIFFICULTY);
  } catch (err) {
    return false;
  }
}

function hostileToggleOptionsInit(event, screen) {
  var client = hostileToggleClient();
  var server = client.getSingleplayerServer();
  if (server == null || client.level == null) return;
  var difficulty = null;
  var lock = null;
  screen.children().forEach((widget) => {
    if (hostileToggleIsDifficulty(widget)) difficulty = widget;
    else if (widget instanceof Java.loadClass(HOSTILE_TOGGLE_LOCK_BUTTON)) lock = widget;
  });
  if (difficulty == null) return;

  // Difficulty is fixed: the button and the lock stay greyed out, the lock shown closed.
  difficulty.active = false;
  difficulty.setWidth(difficulty.getWidth() - HOSTILE_TOGGLE_SIZE);
  var x = difficulty.getX() + difficulty.getWidth();
  if (lock != null) {
    lock.setLocked(true);
    lock.active = false;
    lock.setX(x);
    x += lock.getWidth();
  }
  var pair = hostileTogglePair(event, global.isHostileSpawnsOff(server), (off) => {
    server.execute(() => global.setHostileSpawnsOff(server, off));
  });
  pair.place(x, difficulty.getY());
}

function hostileToggleCreateInit(event, screen) {
  if (hostileToggleCreate == null || hostileToggleCreate.screen !== screen) {
    global.runtime.pendingHostileSpawnsOff = false;
  }
  var pair = hostileTogglePair(event, global.runtime.pendingHostileSpawnsOff === true, (off) => {
    global.runtime.pendingHostileSpawnsOff = off;
  });
  pair.on.visible = false;
  pair.off.visible = false;
  hostileToggleCreate = { screen: screen, pair: pair };
}

// Create world tabs add and remove their widgets, so the toggle follows the
// difficulty button every frame: shown and placed only while the Game tab is open.
function hostileToggleCreateRender(screen) {
  if (hostileToggleCreate == null || hostileToggleCreate.screen !== screen) return;
  var difficulty = null;
  var reference = null;
  screen.children().forEach((widget) => {
    if (hostileToggleIsDifficulty(widget)) difficulty = widget;
    else if (widget instanceof Java.loadClass(HOSTILE_TOGGLE_CYCLE_BUTTON) && reference == null) reference = widget;
  });
  var pair = hostileToggleCreate.pair;
  if (difficulty == null || reference == null) {
    pair.on.visible = false;
    pair.off.visible = false;
    return;
  }
  difficulty.active = false;
  var width = reference.getWidth() - HOSTILE_TOGGLE_SIZE;
  if (difficulty.getWidth() !== width) difficulty.setWidth(width);
  if (difficulty.getX() !== reference.getX()) difficulty.setX(reference.getX());
  pair.place(reference.getX() + width, difficulty.getY());
  pair.show(global.runtime.pendingHostileSpawnsOff === true);
}

if (Platform.isClientEnvironment()) {
  NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.client.event.ScreenEvent$Init$Post"), (e) => {
    if (hostileToggleUiFailed) return;
    try {
      var screen = e.getScreen();
      if (screen instanceof Java.loadClass(HOSTILE_TOGGLE_OPTIONS_SCREEN)) hostileToggleOptionsInit(e, screen);
      else if (screen instanceof Java.loadClass(HOSTILE_TOGGLE_CREATE_SCREEN)) hostileToggleCreateInit(e, screen);
    } catch (err) {
      hostileToggleUiFailed = true;
      console.error("[hostileSpawnToggle] screen init failed: " + err);
    }
  });
  NativeEvents.onEvent(Java.loadClass("net.neoforged.neoforge.client.event.ScreenEvent$Render$Pre"), (e) => {
    if (hostileToggleUiFailed) return;
    try {
      hostileToggleCreateRender(e.getScreen());
    } catch (err) {
      hostileToggleUiFailed = true;
      console.error("[hostileSpawnToggle] create world screen update failed: " + err);
    }
  });
}
