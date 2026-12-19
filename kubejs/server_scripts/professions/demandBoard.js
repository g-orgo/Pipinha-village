console.info("[SOCIETY] demandBoard.js loaded");

// Opening a bounty board tells, once per in-game day, the products in demand
// this week and, to a professional, next week's product of the own trade.
const DEMAND_TOLD_KEY = "pipinhaDemandToldDay";
const demandItemName = (itemId) => Item.of(itemId).getHoverName();

BlockEvents.rightClicked("bountiful:bountyboard", (e) => {
  let { player, level, hand } = e;
  if (hand != "MAIN_HAND" || !player || player.isFake()) return;
  let day;
  try {
    day = Number(global.getDay(level));
    if (player.persistentData.getInt(DEMAND_TOLD_KEY) === day) return;
    player.persistentData.putInt(DEMAND_TOLD_KEY, day);
    player.tell(Text.translatable("society.profession.demand.title").gold());
    global.professionIds.forEach((id) => {
      player.tell(Text.translatable("society.profession.demand.line",
        Text.translatable(`society.profession.${id}`), demandItemName(global.weeklyDemand(level, id, 0))).yellow());
    });
    global.getProfessions(player).forEach((id) => {
      player.tell(Text.translatable("society.profession.demand.next",
        Text.translatable(`society.profession.${id}`), demandItemName(global.weeklyDemand(level, id, 1))).green());
    });
    console.info(`[professions] demand told to ${player.username}, day ${day}`);
  } catch (err) {
    console.error(`[professions] demand message failed: ${err}`);
  }
});
