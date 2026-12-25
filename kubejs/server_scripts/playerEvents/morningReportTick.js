console.info("[SOCIETY] morningReportTick.js loaded");

// Basic shipping bins sell from tick 5 to 14 of the day; the morning starts right after them, so a sale is already known.
const MORNING_START = 15;
const MORNING_END = 35;

ServerEvents.tick((e) => {
  const { server } = e;
  const dayTime = Number(server.overworld().dayTime());
  const morningModulo = dayTime % 24000;
  if (morningModulo < MORNING_START || morningModulo >= MORNING_END) return;
  server.players.forEach((player) => {
    global.startMorning(server, player, Math.floor(dayTime / 24000));
  });
});
