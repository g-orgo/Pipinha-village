// priority: -20
console.info("[SOCIETY] talentsBlacksmith.js (server) loaded");

// Blacksmith on ores: the Mining Specialty (every profession), the talent and the pairs. The numbers are in
// startup_scripts/professions/talentsBlacksmith.js. Runs after miningLoot.js. An ore taken whole (silk
// touch) gives nothing, or it could be placed and mined again forever.
const $SmithLootParams = Java.loadClass("net.minecraft.world.level.storage.loot.parameters.LootContextParams");
const SMITH_SIGN_TICKS = 20;
const SMITH_ORES = [
  "meadow:alpine_diamond_ore",
  "meadow:alpine_salt_ore",
  "meadow:alpine_redstone_ore",
  "meadow:alpine_coal_ore",
  "meadow:alpine_lapis_ore",
  "meadow:alpine_gold_ore",
  "meadow:alpine_iron_ore",
  "meadow:alpine_copper_ore",
  "minecraft:deepslate_gold_ore",
  "minecraft:gold_ore",
  "minecraft:deepslate_copper_ore",
  "minecraft:copper_ore",
  "minecraft:deepslate_iron_ore",
  "minecraft:iron_ore",
  "minecraft:deepslate_coal_ore",
  "minecraft:coal_ore",
  "minecraft:redstone_ore",
  "minecraft:deepslate_diamond_ore",
  "minecraft:diamond_ore",
  "minecraft:deepslate_lapis_ore",
  "minecraft:lapis_ore",
  "create:deepslate_zinc_ore",
  "create:zinc_ore",
  "minecraft:deepslate_redstone_ore",
  "minecraft:deepslate_emerald_ore",
  "minecraft:emerald_ore",
  "minecraft:nether_gold_ore",
  "minecraft:nether_quartz_ore",
  "etcetera:nether_bismuth_ore",
  "oreganized:lead_ore",
  "oreganized:deepslate_lead_ore",
  "oreganized:silver_ore",
  "oreganized:deepslate_silver_ore",
  "society:iridium_ore",
  "society:deepslate_iridium_ore",
  "society:sparkstone_ore",
  "society:deepslate_sparkstone_ore",
];

const smithOreExtra = (player, loot) => {
  let first = true;
  if (!global.rollSpecialty(player, "mining", "ore_extra")) return;
  loot.modifyItems((item) => {
    if (first) item.setCount(item.getCount() + 1);
    first = false;
    return item;
  });
};

const smithIngots = (player, loot) => {
  let tier = global.talentTier(player, "blacksmith");
  if (tier === 0 || !player.isCrouching()) return;
  loot.modifyItems((item) => {
    let ingot = global.BLACKSMITH_INGOTS[String(item.id)];
    let extra;
    if (!ingot) return item;
    extra = Math.random() < global.BLACKSMITH_TALENT.ingotExtra[tier - 1] ? 1 : 0;
    return Item.of(ingot, item.getCount() + extra);
  });
};

const smithPairs = (player, loot) => {
  Object.keys(global.BLACKSMITH_PAIRS).forEach((id) => {
    let gift = global.BLACKSMITH_PAIRS[id];
    if (!global.hasProfessionCombo(player, "blacksmith", id) || Math.random() >= gift[2]) return;
    loot.addItem(Item.of(gift[0], gift[1]));
  });
};

LootJS.modifiers((e) => {
  e.addBlockModifier(SMITH_ORES).customAction((context, loot) => {
    let player, state, ore;
    let whole = false;
    try {
      player = context.getParamOrNull($SmithLootParams.THIS_ENTITY);
      if (!player || !player.isPlayer() || player.isFake() || global.getProfessions(player).length === 0) return;
      state = context.getParamOrNull($SmithLootParams.BLOCK_STATE);
      if (!state) return;
      ore = String(Item.of(state.block.asItem()).id);
      loot.modifyItems((item) => {
        if (String(item.id) === ore) whole = true;
        return item;
      });
      if (whole) return;
      smithOreExtra(player, loot);
      smithIngots(player, loot);
      smithPairs(player, loot);
    } catch (err) {
      console.error(`[professions] blacksmith ore failed: ${err}`);
    }
  });
});

// Signature: the metal blocks in WEEKLY_DEMAND, which no shop sells or takes as payment. Same way as the
// dishes of the cook (cookFirstDish.js): what the crafting stat grew since the last check.
const smithCrafted = {}; // player name -> { item id: times crafted }

PlayerEvents.tick((e) => {
  let player = e.player;
  let name, last, now;
  if (!player || player.isFake() || global.playerTicks(player) % SMITH_SIGN_TICKS != 0) return;
  name = String(player.username);
  if (global.talentTier(player, "blacksmith") === 0) {
    delete smithCrafted[name];
    return;
  }
  try {
    last = smithCrafted[name];
    now = {};
    global.WEEKLY_DEMAND.blacksmith.forEach((id) => {
      now[id] = Number(player.stats.getItemsCrafted(Item.of(id).getItem()));
      if (last && now[id] > last[id]) global.signTaken(player, "blacksmith", String(id), now[id] - last[id]);
    });
    smithCrafted[name] = now;
  } catch (err) {
    console.error(`[professions] blacksmith signature failed: ${err}`);
  }
});

PlayerEvents.loggedOut((e) => {
  delete smithCrafted[String(e.player.username)];
});
