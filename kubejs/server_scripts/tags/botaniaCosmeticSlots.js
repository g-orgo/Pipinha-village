// Botania puts its cosmetic accessories in curios:curio, the generic tag that fits every Curios slot
// (hook, card, calendar...). Each one now goes only in the slot of the body part where Botania draws it
// (CosmeticBaubleItem$Renderer). New cosmetics in a Botania update must be added here.
const PIPINHA_BOTANIA_COSMETIC_SLOTS = {
  "curios:head": [
    "red_glasses", "engineer_goggles", "eyepatch", "wicked_eyepatch", "red_ribbons", "pink_flower_bud",
    "polka_dotted_bows", "blue_butterfly", "cat_ears", "googly_eyes", "clock_eye", "unicorn_horn",
    "devil_horns", "hyper_plus", "ancient_mask", "eerie_mask", "alien_antenna", "anaglyph_glasses",
    "orange_shades", "groucho_glasses", "thick_eyebrows", "tiny_potato_mask", "questgiver_mark", "thinking_hand",
  ],
  "curios:necklace": ["black_bowtie", "black_tie", "puffy_scarf", "witch_pin", "four_leaf_clover", "botanist_emblem"],
  "curios:body": ["kamui_eye"],
  "curios:back": ["lusitanic_shield"],
  "curios:belt": ["devil_tail"],
};

ServerEvents.tags("item", (e) => {
  Object.keys(PIPINHA_BOTANIA_COSMETIC_SLOTS).forEach((slot) => {
    PIPINHA_BOTANIA_COSMETIC_SLOTS[slot].forEach((name) => {
      e.remove("curios:curio", `botania:cosmetic_${name}`);
      e.add(slot, `botania:cosmetic_${name}`);
    });
  });
});
