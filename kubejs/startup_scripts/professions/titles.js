// Profession cosmetics: one hat per tier (Apprentice, Professional, Master).
// Index in each list is tier - 1. Hats come from the Simple Hats mod.
global.PROFESSION_COSMETICS = {
  farmer: ["simplehats:farmerbrim", "simplehats:floweronhead", "simplehats:flowercrown"],
  rancher: ["simplehats:chickenonhead", "simplehats:sheep", "simplehats:cowboy"],
  fisher: ["simplehats:fishonhead", "simplehats:fishing_hat", "simplehats:crabonhead"],
  winemaker: ["simplehats:beret_ribbon", "simplehats:tophat", "simplehats:toptophathat"],
  cook: ["simplehats:eggonhead", "simplehats:burgerhat", "simplehats:chefshat"],
  blacksmith: ["simplehats:goggles", "simplehats:dwarfminerbeard", "simplehats:fullironhelm"],
  scavenger: ["simplehats:bandana", "simplehats:finnhood", "simplehats:explorerhat"],
};

// Returns the cosmetic item id for a profession tier (1..3), or null.
global.professionCosmetic = (id, tier) => {
  let list = global.PROFESSION_COSMETICS[id];
  if (!list || tier < 1 || tier > 3) return null;
  return list[tier - 1];
};

console.info("[SOCIETY] profession titles and cosmetics loaded");
