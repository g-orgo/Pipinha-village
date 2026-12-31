// priority: -30
console.info("[SOCIETY] workClothes.js loaded");

// Work clothes: each piece made for a trade raises the chances of what that trade does (the perks of
// global.SPECIALTY_PERKS). It works for everybody and is worth more to whoever follows the profession.
// Counts the armor slots and the Curios slots; Cosmetic Armor is only looks. Equal pieces count once.
// New clothes of a trade go in the list below; the tooltip and the tests of the outfit follow it.
// Loads after professionGlobals.js, which defines global.specialtyChance.
global.WORK_CLOTHES = { perPiece: 0.03, perPieceOwn: 0.06, maxPieces: 4 };
global.WORK_CLOTHES_TRADES = {
  farmer: {
    tree: "farming",
    perks: ["crop_extra", "crop_seed"],
    items: [
      "kaleidoscope_cookery:straw_hat", "kaleidoscope_cookery:straw_hat_flower", "kaleidoscope_cookery:farmer_chest_plate",
      "kaleidoscope_cookery:farmer_leggings", "kaleidoscope_cookery:farmer_boots", "farm_and_charm:dungarees",
      "hearthandharvest:farmers_hat", "youkaishomecoming:straw_hat", "simplehats:farmerbrim",
    ],
  },
  rancher: {
    tree: "husbandry",
    perks: ["product_extra", "twins"],
    items: [
      "meadow:fur_helmet", "meadow:fur_chestplate", "meadow:fur_leggings", "meadow:fur_boots", "wildernature:fur_cloak",
      "sewingkit:wool_hat", "sewingkit:wool_shirt", "sewingkit:wool_pants", "sewingkit:wool_shoes",
      "simplehats:cowboy", "simplehats:cowboyrgb", "simplehats:sheep",
    ],
  },
  fisher: {
    tree: "fishing",
    perks: ["fish_extra"],
    items: [
      "simplehats:fishing_hat", "simplehats:fishonhead", "crabbersdelight:coconut_helmet", "beachparty:beach_hat",
      "beachparty:bikini", "beachparty:trunks", "beachparty:crocs",
    ],
  },
  winemaker: {
    tree: "vinicultura",
    perks: ["wine_extra", "wine_quality"],
    items: [
      "vinery:straw_hat", "vinery:winemaker_apron", "vinery:winemaker_leggings", "vinery:winemaker_boots",
      "brewery:brewfest_hat", "brewery:brewfest_hat_red", "brewery:brewfest_regalia", "brewery:brewfest_blouse",
      "brewery:brewfest_trousers", "brewery:brewfest_dress", "brewery:brewfest_boots", "brewery:brewfest_shoes",
    ],
  },
  cook: {
    tree: "culinaria",
    perks: ["dish_extra"],
    items: [
      "candlelight:cooking_hat", "candlelight:chefs_jacket", "candlelight:chefs_pants", "candlelight:chefs_boots",
      "simplehats:chefshat",
    ],
  },
  blacksmith: {
    tree: "mining",
    perks: ["ore_extra"],
    items: ["create:goggles", "simplehats:goggles", "simplehats:dwarfminerbeard"],
  },
  scavenger: {
    tree: "catador",
    perks: ["find_extra"],
    items: [
      "etcetera:trader_hood", "etcetera:trader_robe", "etcetera:adventurers_boots", "parcool:traceur_gloves",
      "parcool:traceur_boots", "windswept:feather_cloak", "quark:forgotten_hat", "simplehats:explorerhat",
    ],
  },
};

const $WorkCurios = Java.loadClass("top.theillusivec4.curios.api.CuriosApi");
const $WorkSlot = Java.loadClass("net.minecraft.world.entity.EquipmentSlot");
const WORK_ARMOR_SLOTS = [$WorkSlot.HEAD, $WorkSlot.CHEST, $WorkSlot.LEGS, $WorkSlot.FEET];
let workClothesWarned = false;

// How many different pieces of the trade the player is wearing, up to maxPieces.
global.workClothesPieces = (player, trade) => {
  let items = global.WORK_CLOTHES_TRADES[trade].items;
  let worn = {};
  let note = (stack) => {
    let id = String(stack.id);
    if (items.indexOf(id) >= 0) worn[id] = true;
  };
  let inv;
  try {
    WORK_ARMOR_SLOTS.forEach((slot) => note(player.getItemBySlot(slot)));
    inv = $WorkCurios.getCuriosInventory(player);
    if (inv.isPresent()) {
      inv.get().getCurios().values().forEach((handler) => {
        let stacks = handler.getStacks();
        let i;
        for (i = 0; i < stacks.getSlots(); i++) note(stacks.getStackInSlot(i));
      });
    }
  } catch (err) {
    if (!workClothesWarned) console.error(`[workClothes] worn scan failed: ${err}`);
    workClothesWarned = true;
  }
  return Math.min(global.WORK_CLOTHES.maxPieces, Object.keys(worn).length);
};

// Chance added by the clothes to one perk of a tree.
global.workClothesChance = (player, tree, perk) => {
  let trade = global.professionForTree(tree);
  let outfit = trade ? global.WORK_CLOTHES_TRADES[trade] : null;
  let each;
  if (!outfit || outfit.perks.indexOf(String(perk)) < 0) return 0;
  if (!player || !player.stages || player.isFake()) return 0;
  each = global.hasProfession(player, trade) ? global.WORK_CLOTHES.perPieceOwn : global.WORK_CLOTHES.perPiece;
  return each * global.workClothesPieces(player, trade);
};

const workPreviousChance = global.specialtyChance;
global.specialtyChance = (player, tree, perk) =>
  workPreviousChance(player, tree, perk) + global.workClothesChance(player, tree, perk);
