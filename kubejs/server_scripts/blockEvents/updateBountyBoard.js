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

const bountyDecreesFor = (player, level) => {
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

// Bounties generated before the native decrees were excluded (kill zombies, mine ores) stay on a
// board until they expire. Every paper whose objectives come from no pool of the pack's decrees is
// marked as expired here, so Bountiful removes it on its next upkeep (every second) and the free
// slot is refilled from the current decrees.
const $BoardItemStack = Java.loadClass("net.minecraft.world.item.ItemStack");
const $BoardBountyInfo = Java.loadClass("io.ejekta.bountiful.components.BountyInfo");
const $BoardContent = Java.loadClass("io.ejekta.bountiful.content.BountifulContent").INSTANCE;
let boardAllowedObjectives = null;

const boardAllowedObjectiveSet = () => {
  if (boardAllowedObjectives) return boardAllowedObjectives;
  boardAllowedObjectives = {};
  $BoardContent.getDecrees().forEach((decree) => {
    decree.getAllObjectiveEntries().forEach((entry) => {
      boardAllowedObjectives[String(entry.getContent())] = true;
    });
  });
  return boardAllowedObjectives;
};

// Returns how many foreign papers were expired; edits the bounty_inv item tags in place.
const expireForeignBounties = (level, items) => {
  let allowed = boardAllowedObjectiveSet();
  let provider = level.registryAccess();
  let expired = 0;
  let index, tag, stack, objs, info, foreign, saved;
  for (index = 0; index < items.length; index++) {
    tag = items[index];
    stack = $BoardItemStack.parseOptional(provider, tag);
    if (stack.isEmpty() || String(stack.id) !== "bountiful:bounty") continue;
    objs = stack.get($BoardContent.getBOUNTY_OBJS());
    info = stack.get($BoardContent.getBOUNTY_INFO());
    if (!objs || !info) continue;
    foreign = false;
    objs.forEach((entry) => {
      if (!allowed[String(entry.getContent())]) foreign = true;
    });
    if (!foreign) continue;
    stack.set($BoardContent.getBOUNTY_INFO(), new $BoardBountyInfo(info.rarity(), 0, 0, info.timePickedUp(), null, null, info.targetRatio()));
    saved = stack.save(provider);
    tag.put("components", saved.get("components"));
    expired++;
  }
  return expired;
};

BlockEvents.rightClicked("bountiful:bountyboard", (e) => {
  let level = e.level;
  let block = e.block;
  let player = e.player;
  let blockNbt, inv, decrees, ids, index, stack, components, stored, fresh;
  let hasChanged = false;
  let expiredCount = 0;
  if (!player) return;
  blockNbt = block.getEntityData();
  inv = blockNbt ? blockNbt.decree_inv : null;
  if (!inv || !inv.Items) return;
  decrees = inv.Items;
  ids = bountyDecreesFor(player, level);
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
  if (blockNbt.bounty_inv && blockNbt.bounty_inv.Items) {
    try {
      expiredCount = expireForeignBounties(level, blockNbt.bounty_inv.Items);
    } catch (err) {
      console.error(`[bountyboard] foreign bounty cleanup failed: ${err}`);
    }
    if (expiredCount > 0) {
      console.info(`[bountyboard] expired ${expiredCount} foreign bounties at ${block.x},${block.y},${block.z}`);
      hasChanged = true;
    }
  }
  if (hasChanged) {
    global.setBlockEntityData(block, blockNbt);
  }
});
