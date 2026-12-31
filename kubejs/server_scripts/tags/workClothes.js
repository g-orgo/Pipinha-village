// The farmer outfit of Kaleidoscope Cookery gave Dolphin's Grace in the water, which has nothing to do with
// farming. The mod only reads this tag for that; the outfit now helps the harvest
// (startup_scripts/professions/workClothes.js).
ServerEvents.tags("item", (e) => {
  ["farmer_chest_plate", "farmer_leggings", "farmer_boots"].forEach((name) => {
    e.remove("kaleidoscope_cookery:farmer_armor", `kaleidoscope_cookery:${name}`);
  });
});
