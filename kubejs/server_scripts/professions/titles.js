console.info("[SOCIETY] titles.js (server) loaded");

// Titles of a profession (apprentice, professional, master = talent tier 1 to
// 3). The first time each one is reached, the player gets its hat
// (startup_scripts/professions/titles.js) and sees the title on screen. The
// highest tier already rewarded is kept per profession, so a Specialty that is
// refunded and learned again pays nothing. Several tiers reached at once (old
// saves at login) give every hat and only the best title.
const PROF_TITLE_TICKS = 100;
const profTitleKey = (id) => `sunlit_prof_cosmetic_tier_${id}`;

const profShowTitle = (player, id, titleKey) => {
  let name = player.username;
  let server = player.server;
  server.runCommandSilent(`title ${name} times 10 60 20`);
  server.runCommandSilent(`title ${name} subtitle {"translate":"society.profession.${id}","color":"yellow"}`);
  server.runCommandSilent(`title ${name} title {"translate":"${titleKey}","color":"gold"}`);
  server.runCommandSilent(`playsound minecraft:entity.player.levelup player ${name} ${player.x} ${player.y} ${player.z}`);
  console.info(`[professions] title shown to ${name}: ${id} ${titleKey}`);
};

const profGiveHat = (player, id, tier) => {
  let hat = global.professionCosmetic(id, tier);
  if (!hat) return;
  player.give(Item.of(hat));
  player.tell(Text.translatable("society.profession.cosmetic.chat", Item.of(hat).getHoverName()).green());
};

const profSyncTitles = (player) => {
  let data = player.persistentData;
  let best = null;
  let bestTier = 0;
  global.professionIds.forEach((id) => {
    let tier = global.talentTier(player, id);
    let rewarded = data.getInt(profTitleKey(id));
    let step;
    if (tier <= rewarded) return;
    data.putInt(profTitleKey(id), tier);
    for (step = rewarded + 1; step <= tier; step++) profGiveHat(player, id, step);
    if (tier > bestTier) {
      best = id;
      bestTier = tier;
    }
  });
  if (best) profShowTitle(player, best, global.professionTitleKey(player, best));
};

PlayerEvents.tick((e) => {
  let player = e.player;
  if (!player || player.isFake() || global.playerTicks(player) % PROF_TITLE_TICKS != 0) return;
  try {
    profSyncTitles(player);
  } catch (err) {
    console.error(`[professions] titles failed: ${err}`);
  }
});
