// What each piece of work clothes does (startup_scripts/professions/workClothes.js).
ItemEvents.modifyTooltips((event) => {
  const tooltip = global.guardItemEvent(event);
  const percent = (chance) => String(Math.round(chance * 100));
  Object.keys(global.WORK_CLOTHES_TRADES).forEach((trade) => {
    global.WORK_CLOTHES_TRADES[trade].items.forEach((id) => {
      if (!Item.exists(id)) return;
      tooltip.add(id, [
        Text.translatable("society.work_clothes.title", Text.translatable(`society.profession.${trade}`)).gold(),
        Text.translatable(`society.work_clothes.${trade}`, percent(global.WORK_CLOTHES.perPiece), percent(global.WORK_CLOTHES.perPieceOwn)).gray(),
      ]);
    });
  });
});
