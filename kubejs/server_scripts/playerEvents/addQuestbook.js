console.info("[SOCIETY] addQuestbook.js loaded");

// The starting kit and the city note are given by startingKit.js, a few ticks after the first login.

// Quest book (2026-12-24, owner request): every new player starts with it, only once per world.
// The first login marks the player as pending and the book is given together with the starting kit.
// The mark only leaves when the book is really delivered, so a failed delivery is tried again on
// the next login. Without the mark nothing is given: losing or storing the book never brings another.
// Log tag: [questbook].
const QUEST_BOOK_PENDING_STAGE = "pipinha_quest_book_pending";
const QUEST_BOOK_DELAY = 60;

const sunlitHasQuestBook = (player) => {
  let found = false;
  player.inventory.items.forEach((item) => {
    if (!found && item.id === "ftbquests:book") found = true;
  });
  return found;
};

const questBookGive = (player) => {
  let already = false;
  if (!player.stages.has(QUEST_BOOK_PENDING_STAGE) || !player.isAlive()) return;
  already = sunlitHasQuestBook(player);
  if (!already) player.give("ftbquests:book");
  // With no free slot the book falls next to the player, which also counts as delivered.
  if (!sunlitHasQuestBook(player) && player.inventory.getFreeSlot() !== -1) {
    console.error(`[questbook] ${player.username}: not in the inventory after the give, trying again on the next login`);
    return;
  }
  player.stages.remove(QUEST_BOOK_PENDING_STAGE);
  console.info(`[questbook] ${player.username}: ${already ? "already had it" : "given"}`);
};

PlayerEvents.loggedIn((e) => {
  const { player, server } = e;
  const name = String(player.username);
  const isNew = !player.stages.has("starting_items_4_0") && !player.stages.has("starting_items_4_1");
  if (player.stages.has("starting_items_4_0")) {
    player.tell(Text.translatable("society.login_update.title").gray());
    player.tell(Text.translatable("society.login_update.desc_0").white());
    player.tell(Text.translatable("society.login_update.desc_1").white());
    player.give("furniture:blueprints");
    player.stages.add("starting_items_4_1");
    player.stages.remove("starting_items_4_0");
  }
  if (isNew) {
    player.stages.add("starting_items_4_1");
    player.stages.add(QUEST_BOOK_PENDING_STAGE);
    player.stages.add("pipinha_start_kit_pending");
  }
  if (player.stages.has(QUEST_BOOK_PENDING_STAGE)) {
    server.scheduleInTicks(QUEST_BOOK_DELAY, () => {
      let current = null;
      try {
        // The player may have left, died or changed dimension meanwhile.
        current = server.getPlayerList().getPlayerByName(name);
        if (current) questBookGive(current);
      } catch (err) {
        console.error(`[questbook] ${name} failed, trying again on the next login: ${err}`);
      }
    });
  }
  if (isNew && global.multiplayerSharestones) {
    player.give(
      global.getNotePaperItem(
        Text.translatable("society.starting_item_sharestone.author"),
        Text.translatable("society.starting_item_sharestone.text"),
        Text.translatable("society.starting_item_sharestone.title")
      )
    );
    // The Waystones of 1.21.1 has no white sharestone: this throws, so it goes after the notice.
    player.give("waystones:white_sharestone");
  }
});
