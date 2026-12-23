// Opens a shop or selector chosen in a dialog option.
// SVDialog 1.6 sends an option's command to the server and then jumps to the option's target.
// Our options target the empty "end" entry, which the client shows as a blank dialog box
// (DialogScreen with no text) until something replaces it. Opening the shop a few ticks later
// replaces that box with the shop screen. The delay was 20 ticks for a fade-out that 1.6 does not
// do on this path (bytecode of DialogScreen.lambda$createOptionButtons$3 and
// DialogManager.jumpToDialog: setScreen, no onClose), and it left the blank box on screen for a second.
// Entry-level commands (chatter) close the dialog themselves and keep openshop.
// The server knows which menu the player has open, so after each attempt it checks that the shop
// is still open and tries again (up to DIALOG_SHOP_ATTEMPTS) when the dialog closed it.

// Diagnostic logs "[dialogshop]" in logs/latest.log; turn off after the owner confirms in game.
const DIALOG_SHOP_DEBUG = true;
const DIALOG_SHOP_ATTEMPTS = 3;

let dialogShopDebug = (message) => {
  if (DIALOG_SHOP_DEBUG) console.info(`[dialogshop] ${message}`);
};

ServerEvents.commandRegistry((event) => {
  const { commands: Commands, arguments: Arguments } = event;
  const delayTicks = 4;
  const retryTicks = 20;
  const checkTicks = 10;

  let hasMenuOpen = (player) => player.containerMenu != null && player.containerMenu !== player.inventoryMenu;

  let tryOpen = (server, name, command, shopId, attempt) => {
    let player = server.getPlayerList().getPlayerByName(name);
    let result;
    if (!player) {
      dialogShopDebug(`attempt ${attempt}: player ${name} is gone`);
      return;
    }
    if (hasMenuOpen(player)) {
      dialogShopDebug(`attempt ${attempt}: ${name} already has a menu open, done`);
      return;
    }
    result = server.runCommandSilent(`${command} ${name} ${shopId}`);
    dialogShopDebug(`attempt ${attempt}: ${command} ${name} ${shopId} result=${result}`);
    server.scheduleInTicks(checkTicks, () => {
      let current = server.getPlayerList().getPlayerByName(name);
      if (!current) return;
      if (hasMenuOpen(current)) {
        dialogShopDebug(`attempt ${attempt}: shop ${shopId} is open for ${name}`);
      } else if (attempt < DIALOG_SHOP_ATTEMPTS) {
        dialogShopDebug(`attempt ${attempt}: shop ${shopId} closed for ${name}, retrying`);
        server.scheduleInTicks(retryTicks, () => tryOpen(server, name, command, shopId, attempt + 1));
      } else {
        dialogShopDebug(`attempt ${attempt}: shop ${shopId} did not stay open for ${name}, giving up`);
      }
    });
  };

  let openAfterDialog = (source, kind, id) => {
    let player = source.player;
    let command = String(kind) == "selector" ? "openselector" : "openshop";
    let shopId = String(id);
    let name;
    let server;
    if (!player) {
      dialogShopDebug(`received ${kind} ${shopId} without a player source`);
      return 0;
    }
    name = String(player.username);
    server = player.server;
    dialogShopDebug(`received ${kind} ${shopId} from ${name}`);
    server.scheduleInTicks(delayTicks, () => tryOpen(server, name, command, shopId, 1));
    return 1;
  };

  event.register(
    Commands.literal("dialogshop")
      .requires((source) => source.hasPermission(2))
      .then(
        Commands.argument("kind", Arguments.STRING.create(event)).then(
          Commands.argument("id", Arguments.STRING.create(event)).executes((c) =>
            openAfterDialog(c.source, Arguments.STRING.getResult(c, "kind"), Arguments.STRING.getResult(c, "id"))
          )
        )
      )
  );
});
