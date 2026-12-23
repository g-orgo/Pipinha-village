// SVDialog 1.6 fast-forwards a dialog while Ctrl is held (DialogScreen.render checks GLFW keys
// 341/345) and calls DialogManager.showNextDialog without sending the entry's "commands".
// Ctrl is the sprint key, so a player who runs up to an NPC closed the daily chat at once and the
// shop ("openshop @p <npc>" at the end of the chatter) only opened on the second click.
// When a dialog closes while the fast-forward flag is still set, this sends the last entry's
// commands the way a normal click would (NetworkHandler.sendExecuteCommandToServer).

// Diagnostic logs "[dialogskip]" in logs/kubejs/client.log; turn off after the owner confirms in game.
const DIALOG_SKIP_DEBUG = true;

const $DialogSkipMinecraft = Java.loadClass("net.minecraft.client.Minecraft");
const $DialogSkipScreen = Java.loadClass("top.yourzi.dialog.ui.DialogScreen");
const $DialogSkipManager = Java.loadClass("top.yourzi.dialog.DialogManager");
const $DialogSkipNetwork = Java.loadClass("top.yourzi.dialog.network.NetworkHandler");

let dialogSkipOpen = false;
let dialogSkipEntry = null;
let dialogSkipFailed = false;

let dialogSkipDebug = (message) => {
  if (!DIALOG_SKIP_DEBUG) return;
  try {
    console.info(`[dialogskip] ${message}`);
  } catch (err) {
    console.info(`[dialogskip] debug message failed: ${err}`);
  }
};

let dialogSkipLastEntry = () => {
  let history = $DialogSkipManager.getInstance().getDialogHistory();
  if (!history || history.isEmpty()) return null;
  return history.get(history.size() - 1);
};

let dialogSkipResend = (entry) => {
  let commands = entry ? entry.getCommand() : null;
  let i;
  let command;
  if (!commands || commands.isEmpty()) {
    dialogSkipDebug(`dialog skipped with Ctrl, last entry has no commands`);
    return;
  }
  for (i = 0; i < commands.size(); i++) {
    command = commands.get(i);
    if (command == null || String(command).length == 0) continue;
    $DialogSkipNetwork.sendExecuteCommandToServer(String(command));
    dialogSkipDebug(`dialog skipped with Ctrl, sent "${command}"`);
  }
};

ClientEvents.tick(() => {
  let screen;
  if (dialogSkipFailed) return;
  try {
    screen = $DialogSkipMinecraft.getInstance().screen;
    if (screen != null && screen instanceof $DialogSkipScreen) {
      dialogSkipOpen = true;
      dialogSkipEntry = dialogSkipLastEntry();
      return;
    }
    if (!dialogSkipOpen) return;
    // The ESC confirmation is not a DialogScreen; wait until it either closes or goes back.
    if (screen != null && String(screen).indexOf("ConfirmScreen") !== -1) return;
    dialogSkipOpen = false;
    if ($DialogSkipManager.isFastForwardingNext()) {
      $DialogSkipManager.setFastForwardingNext(false);
      dialogSkipResend(dialogSkipEntry);
    }
    dialogSkipEntry = null;
  } catch (err) {
    dialogSkipFailed = true;
    console.error(`[dialogskip] disabled after error: ${err}`);
  }
});
