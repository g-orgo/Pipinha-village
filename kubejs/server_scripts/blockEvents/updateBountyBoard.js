console.info("[SOCIETY] updateBountyBoard.js loaded");

// The decrees of a bounty board follow the player who opens it: one decree per
// profession the player follows (professionGlobals.js), or the current season's
// decree when the player has no profession. Every decree stack on the board is
// rewritten, including blank ones, so Bountiful never reveals its own decrees
// (mob and village objectives) from nearby villagers.
// 1.21.1: item stacks inside block entity NBT keep their data under "components"
// (not "tag"), and Bountiful 8 stores the decree ids in the
// "bountiful:decree_data" component ({ids: [...]}).
const DECREE_DATA_KEY = "bountiful:decree_data";
const PROFESSION_DECREES = {
  farmer: "farming",
  rancher: "husbandry",
  fisher: "fishing",
  winemaker: "vinicultura",
  cook: "cooking",
};

global.bountyDecreesFor = (player, level) => {
  let ids = [];
  global.getProfessions(player).forEach((id) => {
    if (PROFESSION_DECREES[id] && ids.indexOf(PROFESSION_DECREES[id]) < 0) {
      ids.push(PROFESSION_DECREES[id]);
    }
  });
  if (ids.length === 0) ids.push(global.getSeasonFromLevel(level));
  return ids;
};

// True when the stored component already lists exactly these ids.
const decreeIdsMatch = (stored, ids) => {
  let text = String(stored);
  return (
    text.split('"').length - 1 === ids.length * 2 &&
    ids.every((id) => text.indexOf(`"${id}"`) >= 0)
  );
};

BlockEvents.rightClicked("bountiful:bountyboard", (e) => {
  let level = e.level;
  let block = e.block;
  let player = e.player;
  let blockNbt, inv, decrees, ids, index, stack, components, stored, fresh;
  let hasChanged = false;
  if (!player) return;
  blockNbt = block.getEntityData();
  inv = blockNbt ? blockNbt.decree_inv : null;
  if (!inv || !inv.Items) return;
  decrees = inv.Items;
  ids = global.bountyDecreesFor(player, level);
  for (index = 0; index < decrees.length; index++) {
    stack = decrees[index];
    if (String(stack.id) !== "bountiful:decree") continue;
    components = stack.components;
    if (!components) {
      // Blank decree (crafted or from a quest): give it the component.
      fresh = {};
      fresh[DECREE_DATA_KEY] = { ids: ids };
      stack.components = fresh;
      hasChanged = true;
      continue;
    }
    stored = components[DECREE_DATA_KEY];
    if (stored !== undefined && stored !== null && decreeIdsMatch(stored, ids)) continue;
    // Keep the decree's other fields (rank) when the compound can be edited in place.
    if (stored !== undefined && stored !== null && typeof stored === "object") {
      stored.ids = ids;
    }
    if (!decreeIdsMatch(components[DECREE_DATA_KEY], ids)) {
      components[DECREE_DATA_KEY] = { ids: ids };
    }
    hasChanged = true;
  }
  if (hasChanged) {
    global.setBlockEntityData(block, blockNbt);
  }
});
