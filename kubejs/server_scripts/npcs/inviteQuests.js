console.info("[SOCIETY] inviteQuests.js loaded");

// Quests that hire a villager have two tasks: holding the invitation (item) and having invited
// the villager (gamestage invited_<type>, given with the villager's home). FTB Quests only closes
// a quest when every task is done, so here either task completes the other one.
(function () {
  // [invitation item task, invited gamestage task]
  const INVITE_TASKS = {
    carpenter: ["44E951A44F1CF7F0", "77941199A5AAA562"],
    banker: ["59E084CB052A33AC", "3289EF10C786A325"],
    blacksmith: ["425CE445701BE19E", "66EF68859A260B35"],
    market: ["6898A763A52A07CB", "06F99A1BA55E885E"],
    shepherd: ["03517B186B1545D2", "2E87112873365470"],
    fisher: ["31C5F2C4CB8E33F1", "06F8F48507B23D58"],
    librarian: ["1FA1D3740CCD0A8D", "62E5A962C8F9D3E3"],
    witch: ["2DA4C5918EDD2952", "47A5E6018A6FB99F"],
    trader: ["0944E1D3F203821B", "48A5EF6D1BB8647A"],
    // Same villagers in the Villagers chapter.
    villagers_carpenter: ["0B63F83931AB06AE", "16D2E50F9EADB791"],
    villagers_banker: ["6A559CD37BBF1E5B", "3CE2EB5FECC7E60D"],
    villagers_blacksmith: ["432B8C3C9C058DD3", "455CAEA83E3ED304"],
    villagers_market: ["233BA4DFB56C7C30", "26990B9DD70471E5"],
    villagers_shepherd: ["587C3337DCD6144D", "304787454C4075C2"],
    villagers_fisher: ["550ADDBC7FEA01A9", "557AEC4197E3EB85"],
  };

  // addProgress only counts when the quest is unlocked, and does nothing on a finished task.
  const completeOther = (data, type, doneTask, otherTask) => {
    if (!data.isCompleted(doneTask) || data.isCompleted(otherTask)) return;
    data.addProgress(otherTask, 1);
    console.info(`[inviteQuests] ${type}: ${doneTask} done, ${otherTask} completed: ${data.isCompleted(otherTask)}`);
  };

  Object.keys(INVITE_TASKS).forEach((type) => {
    const tasks = INVITE_TASKS[type];
    tasks.forEach((taskId, index) => {
      FTBQuestsEvents.completed(taskId, (e) => {
        const data = e.data;
        // Next tick: FTB Quests is still closing the first task when this event fires.
        e.server.scheduleInTicks(1, () => completeOther(data, type, taskId, tasks[1 - index]));
      });
    });
  });

  // Catches up quests that already had one of the two tasks done before this script existed.
  PlayerEvents.loggedIn((e) => {
    const player = e.player;
    e.server.scheduleInTicks(40, () => {
      const data = FTBQuests.getServerDataFromPlayer(player);
      if (!data) return;
      Object.keys(INVITE_TASKS).forEach((type) => {
        const tasks = INVITE_TASKS[type];
        completeOther(data, type, tasks[0], tasks[1]);
        completeOther(data, type, tasks[1], tasks[0]);
      });
    });
  });
})();
