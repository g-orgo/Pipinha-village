console.info("[SOCIETY] bountyObjectives.js loaded");

// What a bounty board may ask of the player who opens it: only what the player already lives.
// bountyObjectives(player, level, decreeIds): ids of the Bountiful pool entries allowed for the
//   player. updateBountyBoard.js writes them on the board and BountyCreatorMixin (pipinha_society)
//   draws the papers from them.
// bountyGiftOpen(player, npcId, day): true when the player knows the NPC and may gift it today.
// bountyMade(player, itemId), bountyLivedItems(player, poolId): the same rule for the personal orders
//   of the villagers (townOrders.js).
// advanceGiftBounties(player, npcId): called by npcInteraction.js when an NPC accepts a gift.
//
// An item counts once the player crafted it or picked it up from the world (vanilla stats): crops,
// milk, eggs, fish and machine goods all drop as items, while things bought or looted do not count.
// The scavenger's goods come out of loot containers: talentsScavenger.js notes them (BOUNTY_FINDS_KEY).
const BOUNTY_GIFT_POOL = "npc_gift_objs";
const BOUNTY_GIFT_CONTENT = "society:gift/";
const BOUNTY_NPCS = ["banker", "blacksmith", "carpenter", "fisher", "librarian", "market", "shepherd", "trader", "witch"];
// Below this many trade goods, the board also asks for other things the player makes.
const BOUNTY_OWN_GOODS = 12;
// Below this many goods in all (new player), it also asks for the crops of the season.
const BOUNTY_MIN_GOODS = 4;
const BOUNTY_OTHER_POOLS = ["farming_objs_shipping", "husbandry_objs", "fishing_objs", "cooking_objs",
  "vinicultura_objs", "artisan_objs", "geologist_objs"];
// Criteria objectives that need a block or tool the player may not have yet.
const BOUNTY_CRITERIA_TOOL = { "farmersdelight:use_cutting_board": "farmersdelight:cutting_board" };
// Dishes the cook already made (cookFirstDish.js): cooking pots do not always count in the stats.
const BOUNTY_DISHES_KEY = "sunlitCookFirstDishes";
const BOUNTY_FINDS_KEY = "pipinhaScavengerFinds";

let bountyAliases = null;
// Canonical id -> duplicates that become it (canonicalItemSwap.js): the stats keep the original id.
const bountyAliasesOf = (id) => {
  if (!bountyAliases) {
    bountyAliases = {};
    Object.keys(global.canonicalItems).forEach((duplicate) => {
      let canonical = String(global.canonicalItems[duplicate]);
      if (!bountyAliases[canonical]) bountyAliases[canonical] = [];
      bountyAliases[canonical].push(duplicate);
    });
  }
  return [id].concat(bountyAliases[id] || []);
};

const bountyMade = (player, itemId) =>
  player.persistentData.getCompound(BOUNTY_DISHES_KEY).contains(itemId) ||
  player.persistentData.getCompound(BOUNTY_FINDS_KEY).contains(itemId) ||
  bountyAliasesOf(itemId).some((id) => {
    let item;
    if (!Item.exists(id)) return false;
    item = Item.of(id).getItem();
    return player.stats.getItemsCrafted(item) > 0 || player.stats.getItemsPickedUp(item) > 0;
  });

const bountyEntryItems = (type, content) => {
  let ids = [];
  if (!type.endsWith("item_tag") && !content.startsWith("#")) return [content];
  Ingredient.of(content.startsWith("#") ? content : `#${content}`).itemIds.forEach((id) => ids.push(String(id)));
  return ids;
};

const bountyPool = (poolId) => {
  let entries = [];
  let pool = global.mercantilBountifulContent().getPoolMap().get(poolId);
  if (!pool) return entries;
  pool.getItems().forEach((entry) => {
    entries.push({ id: String(entry.getId()), type: String(entry.getType()), content: String(entry.getContent()) });
  });
  return entries;
};

const bountyEntryLived = (player, entry) => {
  let tool;
  if (entry.type.endsWith("criteria")) {
    tool = BOUNTY_CRITERIA_TOOL[entry.content];
    return !tool || bountyMade(player, tool);
  }
  return bountyEntryItems(entry.type, entry.content).some((id) => bountyMade(player, id));
};

global.bountyMade = bountyMade;

// Single items a pool asks for.
global.bountyPoolItems = (poolId) => bountyPool(poolId).filter((entry) => entry.type.endsWith("item")).map((entry) => entry.content);

// Single items of a pool (no tags or criteria) that the player already lives.
global.bountyLivedItems = (player, poolId) => bountyPool(poolId)
  .filter((entry) => entry.type.endsWith("item") && bountyMade(player, entry.content))
  .map((entry) => entry.content);

const bountyDecreePools = (decreeIds) => {
  let pools = [];
  let decrees = global.mercantilBountifulContent().getDecrees();
  decreeIds.forEach((decreeId) => decrees.forEach((decree) => {
    if (String(decree.getId()) !== decreeId) return;
    decree.getObjectives().forEach((poolId) => pools.push(String(poolId)));
  }));
  return pools;
};

// Runs the action on every bounty paper in the player's inventory.
const eachPaper = (player, action) => {
  let BountyStack = Java.loadClass("io.ejekta.bountiful.components.BountyStack");
  let inventory = player.getInventory();
  let slot, stack;
  for (slot = 0; slot < inventory.getContainerSize(); slot++) {
    stack = inventory.getItem(slot);
    if (!stack.isEmpty() && String(stack.id) === "bountiful:bounty") action(new BountyStack(stack));
  }
};

global.bountyGiftOpen = (player, npcId, day) => {
  let known = player.persistentData.npcData;
  let data = known ? known[npcId] : null;
  let last;
  // -1: the home was placed, but the two have not met yet.
  if (!data || global.nbtNum(data.friendship) === -1) return false;
  last = global.nbtNum(data.dayLastGifted);
  return day > last + 3 || last - day > 1;
};

// Contents of the gift contracts in the player's inventory, not yet fulfilled.
const heldGifts = (player) => {
  let contents = [];
  eachPaper(player, (paper) => paper.getObjs().forEach((entry) => {
    if (paper.progressOf(entry) < entry.getAmount()) contents.push(String(entry.getContent()));
  }));
  return contents;
};

// Villagers a new contract may ask a gift for: gift open today and no contract for them in hand.
const bountyGiftNpcs = (player, day) => {
  let held = heldGifts(player);
  return BOUNTY_NPCS.filter((npcId) => global.bountyGiftOpen(player, npcId, day) && held.indexOf(BOUNTY_GIFT_CONTENT + npcId) < 0);
};

global.bountyObjectives = (player, level, decreeIds) => {
  let day = Number(global.getDay(level));
  let contents = {};
  let own = [];
  let others = [];
  let giftContents = bountyGiftNpcs(player, day).map((npcId) => BOUNTY_GIFT_CONTENT + npcId);
  let goods, start;
  const collect = (poolIds, target, accepts) => poolIds.forEach((poolId) => bountyPool(poolId).forEach((entry) => {
    if (contents[entry.content] || !accepts(entry)) return;
    contents[entry.content] = true;
    target.push(entry.id);
  }));
  const lived = (entry) => bountyEntryLived(player, entry);
  // The week's product comes first: its entry has a higher weight than the one in the trade's pool.
  collect(bountyDecreePools(decreeIds.slice().reverse()), own, lived);
  goods = own;
  if (own.length < BOUNTY_OWN_GOODS) {
    collect(BOUNTY_OTHER_POOLS, others, lived);
    // Another slice each day when there is more than what fits.
    start = others.length > 0 ? (day * BOUNTY_OWN_GOODS) % others.length : 0;
    others = others.slice(start).concat(others.slice(0, start)).slice(0, BOUNTY_OWN_GOODS);
    // An id listed twice weighs double: the trade stays ahead of the rest.
    goods = own.concat(own, others);
  }
  if (own.length + others.length < BOUNTY_MIN_GOODS) {
    collect([`${global.getSeasonFromLevel(level)}_objs`], goods, (entry) =>
      player.stats.getFishCaught() > 0 ||
      !bountyEntryItems(entry.type, entry.content).some((id) => Item.of(id).hasTag("minecraft:fishes")));
  }
  bountyPool(BOUNTY_GIFT_POOL).forEach((entry) => {
    if (giftContents.indexOf(entry.content) >= 0) goods.push(entry.id);
  });
  return goods;
};

// Gift contents the player cannot take a contract for now: used to take their papers off the board.
global.bountyClosedGifts = (player, level) => {
  let open = bountyGiftNpcs(player, Number(global.getDay(level)));
  return BOUNTY_NPCS.filter((npcId) => open.indexOf(npcId) < 0).map((npcId) => BOUNTY_GIFT_CONTENT + npcId);
};

// One gift fulfils one contract.
global.advanceGiftBounties = (player, npcId) => {
  let content = BOUNTY_GIFT_CONTENT + npcId;
  let done = false;
  eachPaper(player, (paper) => paper.getObjs().forEach((entry) => {
    if (done || String(entry.getContent()) !== content || paper.progressOf(entry) >= entry.getAmount()) return;
    paper["advance(java.lang.String)"](entry.getId());
    paper.checkForCompletionAndAlert(player);
    done = true;
    console.info(`[bountyboard] gift contract of ${player.username} advanced: ${content}`);
  }));
};
