// Hunger uses the drumstick and thirst uses the drop of the Overgrown Flowery Hotbar pack.
// Files come from tools/pack_tools/gen_hud_bars.py. kubejs/assets loads below the resource packs,
// so the textures the pack also ships are republished in the "last" stage, which loads above them all.
// The thirst sheet (legendarysurvivaloverhaul) has no other owner and does not need this.
ClientEvents.generateAssets("last", (event) => {
  [
    "minecraft:gui/sprites/hud/food_full",
    "minecraft:gui/sprites/hud/food_half",
    "minecraft:gui/sprites/hud/food_empty",
    "minecraft:gui/sprites/hud/food_full_hunger",
    "minecraft:gui/sprites/hud/food_half_hunger",
    "minecraft:gui/sprites/hud/food_empty_hunger",
    "appleskin:icons",
    "farmersdelight:gui/fd_icons",
  ].forEach((id) => event.texture(id, event.loadTexture(id)));
});
