console.info("[SOCIETY] townOrders.js loaded");

// The town and the player's trade, called from server_scripts/npcs/npcInteraction.js.
// townFriendship(player, npcId, amount): friendship gain, +50% with NPCs linked to the trade.
// townOrderOffer(player, npcId, day): after the daily chat, the NPC may ask for goods of the trade.
// townOrderClick(player, server, npcId, npcData, item, day): true when the click delivered the
//   order or gave it up. A click without the goods only reminds, so the shop is always reachable.
// An order only asks for what the player already grows, raises or makes, the rule of the bounty board
// (bountyObjectives.js). Goods come from global.WEEKLY_DEMAND (cheapest first, never sold by a shop);
// while the player has made none of those, from the other goods of the trade. Orders have no
// deadline and no penalty. State: persistentData "pipinhaTownOrder" and "pipinhaTownOrderDay".
global.PROFESSION_NPCS = {
  farmer: ["market", "witch"],
  rancher: ["shepherd", "carpenter"],
  fisher: ["fisher", "trader"],
  winemaker: ["banker", "librarian"],
  cook: ["market", "shepherd", "blacksmith"],
  blacksmith: ["blacksmith", "carpenter"],
  scavenger: ["fisher", "librarian", "witch"],
};
global.TOWN_ORDERS = { chance: 0.3, cooldownDays: 3, payFactor: 1.5, friendship: 25, xp: 40 };
// Shops sell some of the other goods from 1.15x their value: paying less leaves no profit in reselling.
global.TOWN_ORDERS.otherPayFactor = 1.1;
const TOWN_ORDER_POOLS = {
  farmer: "farming_objs_shipping",
  rancher: "husbandry_objs",
  fisher: "fishing_objs",
  winemaker: "vinicultura_objs",
  cook: "cooking_objs",
  blacksmith: "smithing_objs",
  scavenger: "scavenger_objs",
};
// Per talent tier: how many of the 8 goods can be asked for and the sale value aimed at.
const TOWN_ORDER_GOODS = [3, 6, 8];
const TOWN_ORDER_VALUE = [300, 800, 1600];
const TOWN_ORDER_KEY = "pipinhaTownOrder";
const TOWN_ORDER_DAY_KEY = "pipinhaTownOrderDay";

const townNpcName = (npcId) => Text.translatable(`dialog.npc.${npcId}.name`);
const townLinked = (player, npcId) =>
  global.professionIds.filter((id) => global.talentTier(player, id) > 0 && global.PROFESSION_NPCS[id].includes(String(npcId)));

global.townFriendship = (player, npcId, amount) =>
  amount > 0 && townLinked(player, npcId).length > 0 ? Math.ceil(amount * 1.5) : amount;

const townOrderEnd = (player, day) => {
  player.persistentData.remove(TOWN_ORDER_KEY);
  player.persistentData.putInt(TOWN_ORDER_DAY_KEY, day);
};

// Goods of the trade the player may be asked for: { itemId, target (sale value aimed at), payFactor }.
const townOrderGoods = (player, id) => {
  let tier = global.talentTier(player, id);
  let goods = [];
  global.WEEKLY_DEMAND[id].slice(0, TOWN_ORDER_GOODS[tier - 1]).forEach((itemId, index) => {
    if (!global.trades.has(String(itemId)) || !global.bountyMade(player, String(itemId))) return;
    goods.push({ itemId: String(itemId), target: TOWN_ORDER_VALUE[index < 3 ? 0 : index < 6 ? 1 : 2], payFactor: global.TOWN_ORDERS.payFactor });
  });
  if (goods.length > 0) return goods;
  return global.bountyLivedItems(player, TOWN_ORDER_POOLS[id])
    .filter((itemId) => global.trades.has(itemId))
    .map((itemId) => ({ itemId: itemId, target: TOWN_ORDER_VALUE[tier - 1], payFactor: global.TOWN_ORDERS.otherPayFactor }));
};

// Orders from before the rule may ask for goods the player never made: they leave without a cooldown.
const townOrderDropUnlived = (player) => {
  let data = player.persistentData;
  let itemId = String(data.getCompound(TOWN_ORDER_KEY).getString("item"));
  if (!data.contains(TOWN_ORDER_KEY) || global.bountyMade(player, itemId)) return false;
  data.remove(TOWN_ORDER_KEY);
  console.info(`[professions] order dropped for ${player.username}: never made ${itemId}`);
  return true;
};

global.townOrderOffer = (player, npcId, day) => {
  let trades = townLinked(player, npcId);
  let data = player.persistentData;
  let lastDay = data.getInt(TOWN_ORDER_DAY_KEY);
  let goods, pick, itemId, value, count, pay, order;
  if (player.isFake() || trades.length === 0) return false;
  townOrderDropUnlived(player);
  if (data.contains(TOWN_ORDER_KEY)) return false;
  // A last day in the future means the world time was set back.
  if (lastDay > 0 && lastDay <= day && day - lastDay < global.TOWN_ORDERS.cooldownDays) return false;
  if (Math.random() >= global.TOWN_ORDERS.chance) return false;
  goods = trades.map((id) => townOrderGoods(player, id)).filter((list) => list.length > 0);
  if (goods.length === 0) return false;
  goods = goods[Math.floor(Math.random() * goods.length)];
  pick = goods[Math.floor(Math.random() * goods.length)];
  itemId = pick.itemId;
  value = Number(global.trades.get(itemId).value);
  count = Math.max(1, Math.min(16, Math.round(pick.target / value)));
  pay = Math.round(value * count * pick.payFactor);
  order = data.getCompound(TOWN_ORDER_KEY);
  order.putString("npc", String(npcId));
  order.putString("item", itemId);
  order.putInt("count", count);
  order.putInt("pay", pay);
  data.put(TOWN_ORDER_KEY, order);
  player.tell(Text.translatable("society.profession.order.request",
    townNpcName(npcId), `${count}`, Item.of(itemId).getHoverName(), global.formatPrice(pay)).gold());
  player.tell(Text.translatable("society.profession.order.request_hint").gray());
  console.info(`[professions] order for ${player.username}: ${npcId} wants ${count} ${itemId}, pays ${pay}`);
  return true;
};

global.townOrderClick = (player, server, npcId, npcData, item, day) => {
  let data = player.persistentData;
  let order, itemId, count, left, slot, stack, taken, inventory;
  if (player.isFake() || !data.contains(TOWN_ORDER_KEY)) return false;
  order = data.getCompound(TOWN_ORDER_KEY);
  if (String(order.getString("npc")) !== String(npcId)) return false;
  if (player.isCrouching()) {
    if (!item.isEmpty()) return false;
    townOrderEnd(player, day);
    player.tell(Text.translatable("society.profession.order.given_up", townNpcName(npcId)).gray());
    return true;
  }
  itemId = String(order.getString("item"));
  count = order.getInt("count");
  inventory = player.getInventory();
  left = count;
  for (slot = 0; slot < inventory.getContainerSize(); slot++) {
    stack = inventory.getItem(slot);
    if (!stack.isEmpty() && String(stack.id) === itemId) left -= stack.count;
  }
  if (left > 0) {
    if (townOrderDropUnlived(player)) return false;
    player.setStatusMessage(Text.translatable("society.profession.order.reminder",
      townNpcName(npcId), `${count}`, Item.of(itemId).getHoverName()).yellow());
    return false;
  }
  left = count;
  for (slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
    stack = inventory.getItem(slot);
    if (stack.isEmpty() || String(stack.id) !== itemId) continue;
    taken = Math.min(left, stack.count);
    stack.count = stack.count - taken;
    left -= taken;
  }
  townOrderEnd(player, day);
  global.calculateCoinsFromValue(order.getInt("pay"), []).forEach((coin) => {
    if (coin.count > 0) player.give(Item.of(coin.id, coin.count));
  });
  npcData.friendship = global.nbtNum(npcData.friendship) + global.TOWN_ORDERS.friendship;
  global.grantMercantilNpcXp(server, player, global.TOWN_ORDERS.xp);
  player.tell(Text.translatable("society.profession.order.delivered",
    townNpcName(npcId), global.formatPrice(order.getInt("pay"))).green());
  server.runCommandSilent(`playsound stardew_fishing:complete block ${player.username} ${player.x} ${player.y} ${player.z}`);
  console.info(`[professions] order delivered by ${player.username}: ${count} ${itemId} to ${npcId}`);
  return true;
};
