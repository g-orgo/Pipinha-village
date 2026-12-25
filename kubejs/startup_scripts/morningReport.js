console.info("[SOCIETY] morningReport.js loaded");
// Bell and popup of every morning, and of each sale of a smart bin during the day: what the player earned and the days
// to the next season, then, only in the morning, a friendship tip. Drawn by custom-mods/pipinha_society (package morning). Basic bins sell in
// the same 10 ticks, right before startMorning, so the sales are summed and the bell and the popup come once.
const MORNING_REPORT_DELAY = 20;
// The "bin is full" message uses the same corner for 160 ticks
const MORNING_REPORT_DELAY_FULL_BIN = 170;
// Villagers (and the general tips, which count as one) that stay out of the draw after appearing, of the 10 in the list
const MORNING_TIP_REST = 7;
const morningSales = {};
const morningDays = {};
const fullBinMornings = {};

// Random tip that does not bring back a recent villager, nor a tip already seen while its villager has unseen ones.
// The player keeps the ids already shown, oldest first, so the rule also holds after leaving the world.
const drawMorningTip = (player) => {
  const speakerOf = (tip) => tip.npc || "general";
  const tips = global.relationshipTips;
  const stored = global.nbtStr(player.persistentData.morningTipsSeen);
  const seen = stored
    .split(",")
    .map((id) => tips.find((tip) => tip.id === id))
    .filter((tip) => tip);
  const speakers = [];
  const recent = [];
  tips.forEach((tip) => {
    if (speakers.indexOf(speakerOf(tip)) < 0) speakers.push(speakerOf(tip));
  });
  seen
    .slice()
    .reverse()
    .forEach((tip) => {
      if (recent.length < MORNING_TIP_REST && recent.indexOf(speakerOf(tip)) < 0) recent.push(speakerOf(tip));
    });
  const rested = speakers.filter((name) => recent.indexOf(name) < 0);
  const speaker = rested[Math.floor(Math.random() * rested.length)];
  const own = tips.filter((tip) => speakerOf(tip) === speaker);
  const ownSeen = seen.filter((tip) => speakerOf(tip) === speaker);
  const last = ownSeen[ownSeen.length - 1];
  const unseen = own.filter((tip) => ownSeen.indexOf(tip) < 0);
  // All seen: starts over, without the last one
  const options = unseen.length ? unseen : own.filter((tip) => tip !== last);
  const kept = unseen.length ? seen : seen.filter((tip) => speakerOf(tip) !== speaker || tip === last);
  const drawn = options[Math.floor(Math.random() * options.length)];
  player.persistentData.morningTipsSeen = kept
    .concat([drawn])
    .map((tip) => tip.id)
    .join(",");
  return drawn;
};

const sendMorningReport = (server, uuid) => {
  const sale = morningSales[uuid];
  delete morningSales[uuid];
  if (!sale) return;
  // Loaded here, not at startup: the class reads Serene Seasons
  const MorningReport = Java.loadClass("com.pipinha.society.morning.MorningReport");
  const earnings = {
    translate: "society.shipping_bin.goods_sold",
    with: [sale.name ? ` ${sale.name} ` : "", global.formatPrice(sale.value.toFixed())],
  };
  server.players.forEach((player) => {
    if (String(player.getUuid()) !== uuid) return;
    // Friendship tips belong to the morning: a sale during the day shows only the earnings
    const tip = sale.morning ? JSON.stringify(global.relationshipTipText(drawMorningTip(player))) : "";
    MorningReport.send(player, JSON.stringify(earnings), tip);
  });
};

const ringMorningBell = (server, player) => {
  // Only for the player: everyone has their own bell in the morning
  server.runCommandSilent(
    `playsound etcetera:item.handbell.ring block ${player.username} ${player.x} ${player.y} ${player.z} 0.3`
  );
};

const queueMorningReport = (server, player, value, name, delay) => {
  const uuid = String(player.getUuid());
  morningSales[uuid] = { server: server, value: value, name: name };
  ringMorningBell(server, player);
  server.scheduleInTicks(delay, () => sendMorningReport(server, uuid));
};

// binName: shown only when every bin that sold has the same name
global.queueMorningSale = (server, player, value, binName) => {
  const name = binName ? String(binName) : "";
  const sale = morningSales[String(player.getUuid())];
  // A sale left by another world (closed before the popup) is dropped
  if (sale && sale.server === server) {
    sale.value += Number(value);
    if (sale.name !== name) sale.name = "";
    return;
  }
  queueMorningReport(server, player, Number(value), name, MORNING_REPORT_DELAY);
};

global.noteFullBin = (server, player) => {
  fullBinMornings[String(player.getUuid())] = server;
};

// Called in the first ticks after the basic bins sell (morningReportTick.js). A sale already queued the bell and the popup.
global.startMorning = (server, player, day) => {
  const uuid = String(player.getUuid());
  const last = morningDays[uuid];
  const sale = morningSales[uuid];
  const binFull = fullBinMornings[uuid] === server;
  if (last && last.server === server && last.day === day) return;
  morningDays[uuid] = { server: server, day: day };
  delete fullBinMornings[uuid];
  if (!sale || sale.server !== server) {
    queueMorningReport(server, player, 0, "", binFull ? MORNING_REPORT_DELAY_FULL_BIN : MORNING_REPORT_DELAY);
  }
  morningSales[uuid].morning = true;
};
