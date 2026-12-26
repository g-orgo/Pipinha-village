console.info("[SOCIETY] treeLeftovers.js loaded");

// No piece of a felled tree stays in the air (2026-12-19, owner request).
// TreeChop spreads the chops over the neighbour logs when the target is full. When the tree is
// ready, Panda's Falling Trees cancels TreeChop's own felling, skips the chopped logs, and only
// takes the logs from the first whole one upwards. The chopped logs in between (and branches
// lower than that point) used to float. The logs of the tree are read before it falls, and one
// tick later the ones still there are broken with their drops.
// Logs below the chopped block are the stump and stay.
// Log tag: [treeleft].
var TREE_LEFT_PRIORITY = Java.loadClass("net.neoforged.bus.api.EventPriority");
var treeLeftFailed = false;

function treeLeftError(where, err) {
  if (treeLeftFailed) return;
  treeLeftFailed = true;
  console.error("[treeleft] " + where + " failed (logged once): " + err);
}

function treeLeftSweep(level, logs, target, player) {
  var broken = 0;
  logs.forEach((pos) => {
    if (!level.getBlock(pos).hasTag("minecraft:logs")) return;
    // With the player as the breaker, wood that falls into the void comes back to them (VoidItems).
    level["destroyBlock(net.minecraft.core.BlockPos,boolean,net.minecraft.world.entity.Entity)"](pos, true, player);
    broken++;
  });
  if (broken > 0) console.info("[treeleft] " + broken + " leftover logs broken, tree cut at " + target);
}

NativeEvents.onEvent(TREE_LEFT_PRIORITY.HIGHEST, Java.loadClass("ht.treechop.api.ChopEvent$BeforeFellEvent"), (e) => {
  var level = null;
  var target = null;
  var logs = [];
  var player = null;
  try {
    level = e.getLevel();
    if (level.isClientSide()) return;
    target = e.getChoppedBlockPos().immutable();
    player = e.getPlayer();
    e.getFellData().getTree().streamLogs().toList().forEach((pos) => {
      if (pos.getY() >= target.getY()) logs.push(pos.immutable());
    });
    level.getServer().scheduleInTicks(1, () => {
      try {
        treeLeftSweep(level, logs, target.toShortString(), player);
      } catch (err) {
        treeLeftError("sweep", err);
      }
    });
  } catch (err) {
    treeLeftError("reading the tree", err);
  }
});
