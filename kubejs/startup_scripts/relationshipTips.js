console.info("[SOCIETY] relationshipTips.js loaded");
// Every tip about villagers and friendship, in one list. They only appear in the morning popup (morningReport.js):
// the Tips mod (loading and pause screens) is for tips about the pack, so they get no file in kubejs/assets/*/tips/.
// npc: villager the tip is about (no npc = general friendship tip).
// gifts: what the tip promises, by reaction. It must match villagerSpecificGifts in globalNPCHandlers.js.
// Text: society_tips.tip.<id>, in kubejs/assets/society_tips/lang/. "key" replaces that default.
// After a change run  node tools/pack_tools/check_relationship_tips.js
global.relationshipTips = [
  { id: "villager_friendship_one" },
  { id: "villager_friendship_two" },
  { id: "villager_friendship_cooldown" },
  { id: "villager_friendship_hearts" },
  { id: "villager_friendship_profession" },
  { id: "villager_partner" },
  { id: "villager_space" },
  { id: "villager_doorway" },
  { id: "villager_chat" },
  { id: "villager_return" },
  { id: "sneak_gifts", key: "sunlit.tip.sneak_gifts" },

  { id: "villager_ace", npc: "carpenter", gifts: { loved: ["vintagedelight:deluxe_granola_bar"], liked: ["vintagedelight:chocolate_nut_granola_bar", "vintagedelight:fruity_granola_bar"] } },
  { id: "villager_ace_discs", npc: "carpenter", gifts: { loved: ["#gamediscs:game_discs"] } },
  { id: "villager_ace_mossberry", npc: "carpenter", gifts: { loved: ["society:mossberry_stew"], liked: ["society:mossberry"] } },
  { id: "villager_ace_logs", npc: "carpenter", gifts: { neutral: ["#society:raw_logs"] } },
  { id: "villager_ace_trees", npc: "carpenter" },

  { id: "villager_aiden", npc: "blacksmith", gifts: { liked: ["#minecraft:flowers"] } },
  { id: "villager_aiden_lavender", npc: "blacksmith", gifts: { loved: ["windswept:lavender"] } },
  { id: "villager_aiden_hazelnut", npc: "blacksmith", gifts: { loved: ["herbalbrews:hazelnut_coffee", "bakery:hazelnut_ella"], liked: ["pamhc2trees:hazelnutitem"] } },
  { id: "villager_aiden_ores", npc: "blacksmith", gifts: { liked: ["#c:raw_materials"] } },
  { id: "villager_aiden_anvil", npc: "blacksmith" },

  { id: "villager_leon", npc: "market", gifts: { loved: ["#vinery:red_wine"] } },
  { id: "villager_leon_fish", npc: "market", gifts: { hated: ["#minecraft:fishes"] } },
  { id: "villager_leon_coffee", npc: "market", gifts: { loved: ["society:latte"], hated: ["herbalbrews:milk_coffee"] } },
  { id: "villager_leon_energy", npc: "market", gifts: { liked: ["society:energy_drink"] } },
  { id: "villager_leon_counter", npc: "market" },
  { id: "villager_leon_grumpy", npc: "market" },

  { id: "villager_haruna", npc: "fisher", gifts: { loved: ["society:aquamagical_dust"] } },
  { id: "villager_haruna_fish", npc: "fisher", gifts: { liked: ["#minecraft:fishes"] } },
  { id: "villager_haruna_hearts", npc: "fisher", gifts: { loved: ["minecraft:heart_of_the_sea", "society:heart_of_neptunium"] } },
  { id: "villager_haruna_pearl", npc: "fisher", gifts: { disliked: ["crabbersdelight:pearl_block"] } },
  { id: "villager_haruna_helm", npc: "fisher" },

  { id: "villager_maria", npc: "shepherd", gifts: { hated: ["#minecraft:flowers"] } },
  { id: "villager_maria_berries", npc: "shepherd", gifts: { loved: ["society:mossberry"], liked: ["society:cranberry", "society:boysenberry", "society:crystalberry", "society:salmonberry"] } },
  { id: "villager_maria_meat", npc: "shepherd", gifts: { hated: ["#c:raw_meat"] } },
  { id: "villager_maria_rabbit_foot", npc: "shepherd", gifts: { hated: ["minecraft:rabbit_foot"] } },
  { id: "villager_maria_animals", npc: "shepherd" },
  { id: "villager_maria_horse", npc: "shepherd" },

  { id: "villager_caroline", npc: "banker", gifts: { loved: ["meadow:goat_cheese_wheel", "society:aged_goat_cheese_block"], liked: ["#society:goat_products"] } },
  { id: "villager_caroline_taste", npc: "banker", gifts: { loved: ["candlelight:beef_wellington"], liked: ["society:truffle_oil"] } },
  { id: "villager_caroline_crops", npc: "banker", gifts: { disliked: ["minecraft:carrot", "minecraft:potato", "minecraft:beetroot"] } },
  { id: "villager_caroline_candy", npc: "banker", gifts: { hated: ["society:energy_drink", "supplementaries:candy"] } },
  { id: "villager_caroline_terminal", npc: "banker" },

  { id: "villager_evelyne", npc: "witch", gifts: { hated: ["herbalbrews:witch_hat"] } },
  { id: "villager_evelyne_energy", npc: "witch", gifts: { loved: ["society:energy_drink", "society:pink_energy_drink", "society:white_energy_drink", "society:mana_energy_drink"] } },
  { id: "villager_evelyne_fish", npc: "witch", gifts: { hated: ["#minecraft:fishes"] } },
  { id: "villager_evelyne_truffle_tea", npc: "witch", gifts: { disliked: ["society:truffle_tea"] } },
  { id: "villager_evelyne_brewing", npc: "witch" },

  { id: "villager_veronica", npc: "librarian", gifts: { loved: ["#society:clothing"] } },
  { id: "villager_veronica_sheep", npc: "librarian", gifts: { loved: ["society:fine_wool", "society:merino_wool"], liked: ["#society:sheep_products"] } },
  { id: "villager_veronica_wine", npc: "librarian", gifts: { disliked: ["#vinery:red_wine", "#vinery:white_wine"] } },
  { id: "villager_veronica_smoke", npc: "librarian", gifts: { hated: ["society:tubasmoke_stick", "society:tubasmoke_carton"] } },
  { id: "villager_veronica_machines", npc: "librarian" },

  { id: "villager_carlos", npc: "trader", gifts: { liked: ["#society:dish"] } },
  { id: "villager_carlos_truffle_tea", npc: "trader", gifts: { loved: ["society:truffle_tea"] } },
  { id: "villager_carlos_clothes", npc: "trader", gifts: { disliked: ["#society:clothing"] } },
  { id: "villager_carlos_gnome", npc: "trader", gifts: { hated: ["society:gnome"] } },
  { id: "villager_carlos_chests", npc: "trader" },
];

// Glyphs of kubejs/assets/society/font/npc_faces.json.
global.relationshipFaces = {
  carpenter: "\ue000",
  blacksmith: "\ue001",
  market: "\ue002",
  fisher: "\ue003",
  shepherd: "\ue004",
  banker: "\ue005",
  witch: "\ue006",
  librarian: "\ue007",
  trader: "\ue008",
};

// Text component of a tip as plain JSON: the villager's face, when there is one, and the translated line.
global.relationshipTipText = (tip) => {
  const line = { translate: tip.key || `society_tips.tip.${tip.id}` };
  if (!tip.npc) return line;
  return { text: "", extra: [{ text: global.relationshipFaces[tip.npc], font: "society:npc_faces" }, { text: " " }, line] };
};
