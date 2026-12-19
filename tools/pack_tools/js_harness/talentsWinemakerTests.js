// Winemaker talent: real handleBETick, winemakerMarkInsert and winemakerClearMark. See run_talents_winemaker.sh.
global.convertFromLegacy = function () {};
var TIER3 = { isFake: function () { return false; }, tier: 3 };
var TIER1 = { isFake: function () { return false; }, tier: 1 };
var TIER2 = { isFake: function () { return false; }, tier: 2 };
var NOTAL = { isFake: function () { return false; }, tier: 0 };
var FAKE = { isFake: function () { return true; }, tier: 3 };
var KEG = 'society:wine_keg';

// Stage after one dawn: stage counted from data.stage, mature from properties.
function run(name, id, stage, tier, rnd, time, halve, upgraded, expectStage, expectMature) {
  var b = makeBlock(id, stage, tier, upgraded);
  RND = rnd;
  dawn(b, time, halve);
  var got = b.nbt.data.stage + ' ' + b.props.mature;
  same(name, got, expectStage + ' ' + expectMature);
}
// Tier 0 to 3 with an always-extra roll and a never-extra roll.
run('tier1 chance 0.15 hit', KEG, 0, 1, 0.1, 8, false, false, 2, 'false');
run('tier1 chance 0.15 miss', KEG, 0, 1, 0.2, 8, false, false, 1, 'false');
run('tier2 chance 0.25 hit', KEG, 0, 2, 0.2, 8, false, false, 2, 'false');
run('tier2 chance 0.25 miss', KEG, 0, 2, 0.3, 8, false, false, 1, 'false');
run('tier3 chance 0.35 hit', KEG, 0, 3, 0.3, 8, false, false, 2, 'false');
run('tier3 chance 0.35 miss', KEG, 0, 3, 0.36, 8, false, false, 1, 'false');
run('tier0 never extra', KEG, 0, 0, 0, 8, false, false, 1, 'false');
// Maturity edge: stage 1 of 4, extra stage reaches 3 which is not mature yet.
run('edge stage 1 of 4 extra not mature', KEG, 1, 3, 0, 4, false, false, 3, 'false');
// Stage 2 of 4: extra would reach 4, which is mature now.
run('edge stage 2 of 4 extra mature', KEG, 2, 3, 0, 4, false, false, 4, 'true');
// Stage 3 of 4: extra would go past maturity, so it is skipped and the machine is mature.
run('edge stage 3 of 4 no overshoot', KEG, 3, 3, 0, 4, false, false, 4, 'true');
// Upgraded cask with halveTime: cut at 2, stage 0 gets an extra stage and is mature.
run('upgraded cask halved extra', 'society:aging_cask', 0, 3, 0, 4, true, true, 2, 'true');
run('upgraded cask halved no extra', 'society:aging_cask', 0, 0, 0, 4, true, true, 1, 'false');
run('ancient cask tier2 extra', 'society:ancient_cask', 0, 2, 0.1, 8, false, false, 2, 'false');
// Other machine untouched even with a mark.
run('other machine untouched', 'society:sunlit_pot', 0, 3, 0, 8, false, false, 1, 'false');
// Unmarked identical to the old rule (stage + 1 >= resolved).
run('unmarked keg mature rule', KEG, 3, 0, 0, 4, false, false, 4, 'true');

// Insert: talented player writes the tier; a fake player writes nothing.
var m1 = makeNbt(0, '', 0);
global.winemakerMarkInsert(m1, TIER2, true);
same('insert talented writes tier', m1.data.vintnerTier, 2);
var m2 = makeNbt(0, '', 0);
global.winemakerMarkInsert(m2, FAKE, true);
same('insert fake player stores nothing', m2.data.vintnerTier, 0);
// Auto insertion (no player) stores nothing on a new batch.
var m3 = makeNbt(0, '', 0);
global.winemakerMarkInsert(m3, null, true);
same('insert auto stores nothing', m3.data.vintnerTier, 0);
// Non-talented new batch clears a stale mark.
var m4 = makeNbt(0, '', 3);
global.winemakerMarkInsert(m4, NOTAL, true);
same('other player new batch clears mark', m4.data.vintnerTier, 0);
// Non-talented insert on a running batch keeps the mark.
var m5 = makeNbt(2, 'society:wine', 3);
global.winemakerMarkInsert(m5, NOTAL, false);
same('running batch keeps mark', m5.data.vintnerTier, 3);
// Harvest clears the mark.
var h = makeNbt(4, 'society:wine', 1);
global.winemakerClearMark(h);
same('harvest clears mark', h.data.vintnerTier, 0);
// Marked machine after another player's new batch gets no extra stage at dawn.
var b = makeBlock(KEG, 0, 0, false);
global.winemakerMarkInsert(b.nbt, NOTAL, true);
RND = 0;
dawn(b, 8, false);
same('cleared mark gives no extra', b.nbt.data.stage, 1);
// Jade line only for marked wine machines. Jade gets the NBT keys flat, as jadeClient.js reads them.
same('jade marked', global.winemakerIsMarked(makeBlock(KEG, 0, 2, false), { vintnerTier: 2 }), true);
same('jade unmarked', global.winemakerIsMarked(makeBlock(KEG, 0, 0, false), { vintnerTier: 0 }), false);
same('jade other machine', global.winemakerIsMarked(makeBlock('society:sunlit_pot', 0, 2, false), { vintnerTier: 2 }), false);
check('no errors logged', ERRORS.length === 0);
