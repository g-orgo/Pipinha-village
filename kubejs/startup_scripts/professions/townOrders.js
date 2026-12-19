console.info("[SOCIETY] townOrders.js loaded");

// The town and the player's trade, called from server_scripts/npcs/npcInteraction.js.
// townFriendship(player, npcId, amount): friendship gain, +50% with NPCs linked to the trade.
// townOrderOffer(player, npcId, day): after the daily chat, the NPC may ask for goods of the trade.
// townOrderClick(player, server, npcId, npcData, item, day): true when the click delivered the
//   order or gave it up. A click without the goods only reminds, so the shop is always reachable.
// Goods come from global.WEEKLY_DEMAND (cheapest first, never sold by a shop). Orders have no
// deadline and no penalty. State: persistentData "pipinhaTownOrder" and "pipinhaTownOrderDay".
global.PROFESSION_NPCS = {
  farmer: ["market", "witch"],
  rancher: ["shepherd", "carpenter"],
  fisher: ["fisher", "trader"],
  winemaker: ["banker", "librarian"],
  cook: ["market", "shepherd", "blacksmith"],
};
global.TOWN_ORDERS = { chance: 0.3, cooldownDays: 3, payFactor: 1.5, friendship: 25, xp: 40 };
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

global.townOrderOffer = (player, npcId, day) => {
  let trades = townLinked(player, npcId);
  let data = player.persistentData;
  let lastDay = data.getInt(TOWN_ORDER_DAY_KEY);
  let id, pick, itemId, value, count, pay, order;
  if (player.isFake() || trades.length === 0 || data.contains(TOWN_ORDER_KEY)) return false;
  // A last day in the future means the world time was set back.
  if (lastDay > 0 && lastDay <= day && day - lastDay < global.TOWN_ORDERS.cooldownDays) return false;
  if (Math.random() >= global.TOWN_ORDERS.chance) return false;
  id = trades[Math.floor(Math.random() * trades.length)];
  pick = Math.floor(Math.random() * TOWN_ORDER_GOODS[global.talentTier(player, id) - 1]);
  itemId = String(global.WEEKLY_DEMAND[id][pick]);
  if (!global.trades.has(itemId)) return false;
  value = Number(global.trades.get(itemId).value);
  count = Math.max(1, Math.min(16, Math.round(TOWN_ORDER_VALUE[pick < 3 ? 0 : pick < 6 ? 1 : 2] / value)));
  pay = Math.round(value * count * global.TOWN_ORDERS.payFactor);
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
