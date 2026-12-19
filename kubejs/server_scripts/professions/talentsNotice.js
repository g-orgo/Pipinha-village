console.info("[SOCIETY] talentsNotice.js loaded");

// Tells the player once when a profession talent grows (contract, Specialty I,
// Specialty II) and when a pair of professions unlocks its combo. The highest
// tier already announced is kept in persistentData, so losing and regaining a
// tier is silent. A jump of several tiers sends only the current one.
const TALENT_NOTICE_TICKS = 100;
const talentNoticeKey = (id) => `pipinhaTalentTold_${id}`;
const comboNoticeKey = (a, b) => `pipinhaComboTold_${a}_${b}`;

const tellNewTalents = (player) => {
  let data = player.persistentData;
  global.professionIds.forEach((id) => {
    let tier = global.talentTier(player, id);
    if (tier <= data.getInt(talentNoticeKey(id))) return;
    data.putInt(talentNoticeKey(id), tier);
    player.tell(Text.translatable(`society.profession.talent.${id}.${tier}`).gold());
    console.info(`[professions] talent notice: ${player.username} ${id} tier ${tier}`);
  });
  global.PROFESSION_COMBOS.forEach((pair) => {
    let a = String(pair[0]);
    let b = String(pair[1]);
    if (data.getBoolean(comboNoticeKey(a, b)) || !global.hasProfessionCombo(player, a, b)) return;
    data.putBoolean(comboNoticeKey(a, b), true);
    player.tell(Text.translatable(`society.profession.combo.${a}_${b}`).aqua());
    console.info(`[professions] combo notice: ${player.username} ${a}+${b}`);
  });
};

PlayerEvents.tick((e) => {
  let player = e.player;
  if (!player || player.isFake() || global.playerTicks(player) % TALENT_NOTICE_TICKS != 0) return;
  try {
    tellNewTalents(player);
  } catch (err) {
    console.error(`[professions] talent notice failed: ${err}`);
  }
});
