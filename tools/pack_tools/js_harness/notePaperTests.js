// Every place of the pack that gives a written note paper, with the largest values it can show.
var server = { persistentData: {}, runCommandSilent: function () {}, scheduleInTicks: function () {} };
var balance = 0;
var account = { getBalance: function () { return balance; }, setBalance: function (v) { balance = v; } };
global.getPersonalOrCurioAccount = function () { return account; };
global.formatPrice = function (n) { return n.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ','); };
global.nbtStr = String;
global.nbtNum = Number;
global.getDay = function () { return 1; };
global.setDebt = function (s, uuid, amount) { server.persistentData.debts[0].amount = amount; };

function run(label, papers, fn) {
  var before = PAPERS.length;
  LABEL = label;
  try { fn(); } catch (err) { check(label + ' threw: ' + err, false); }
  check(label + ': ' + papers + ' paper(s)', PAPERS.length - before === papers);
}

player = makePlayer([]);
run('first death', 1, function () { H.respawn({ player: player, server: server }); });
check('first death: script went on to the slowness', player.effects === 1);

balance = 1000000;
run('death fee', 1, function () { H.respawn({ player: player, server: server }); });
check('death fee: charged 4096', balance === 995904);

player = makePlayer(['first_death', 'entered_skull_cavern']);
balance = 0;
server.persistentData.debts = [{ uuid: 'uuid-1', amount: 1000000 }];
run('debt', 1, function () { global.handleFee(server, player, 'skull_cavern'); });
check('debt: 8192 added', server.persistentData.debts[0].amount === 1008192);

var slots = [{ isEmpty: function () { return false; } }, { isEmpty: function () { return true; } }];
var bin = {
  slots: slots.length,
  getStackInSlot: function (i) { return slots[i]; },
  insertItem: function (i, stack) { check('debt payment: first empty slot', i === 1); take(stack); },
};
run('debt payment (bin)', 1, function () {
  check('debt payment: nothing left of the sale', global.handleShippingBinDebt(8192, player, server, null, bin, false) === 0);
});
var face = { properties: { get: function () { return 'north'; } }, popItemFromFace: function (stack) { take(stack); } };
run('debt payment (smart bin)', 1, function () {
  check('debt payment: change given back', global.handleShippingBinDebt(1000100, player, server, face, bin, true) === 100);
});

player = makePlayer([]);
run('server welcome', 1, function () {
  // Same as in the game: the white sharestone does not exist in 1.21.1 and must not block the notice.
  try { H.login({ player: player, server: server }); } catch (err) { if (String(err).indexOf('white_sharestone') < 0) throw err; }
});

player = makePlayer([]);
run('skull cavern', 1, function () {
  H.skull({
    block: { x: 0, z: 0 }, player: player, item: '', hand: 'MAIN_HAND', server: server,
    level: { dimension: 'minecraft:overworld', dayTime: function () { return 1000; } },
  });
});
check('skull cavern: player teleported', player.teleported);

run('city note', 1, function () { take(startKitNote([-12800, 100, -12800])); });
run('city note, no city', 1, function () { take(startKitNote(null)); });
