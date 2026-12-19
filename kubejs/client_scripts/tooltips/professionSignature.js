// Signature line of a product made by a professional (startup_scripts/professions/signature.js).
ItemEvents.modifyTooltips((event) => {
  event.modify("*", (text) => text.dynamic("pipinha:signature"));
});

ItemEvents.dynamicTooltips("pipinha:signature", (e) => {
  let info = global.signatureInfo(e.item);
  if (!info || info.tier < 1 || info.tier > 3) return;
  e.lines.add(Text.translatable(
    "society.profession.signature",
    String(info.name),
    Text.translatable(`society.profession.${info.id}`),
    Text.translatable(`society.profession.title.${global.PROFESSION_TITLES[info.tier - 1]}`),
    String(Math.round((global.SIGNATURE_TIER_MULTIPLIER[info.tier] - 1) * 100))
  ).gold());
});
