// Stubs + tests for kubejs/server_scripts/blockEvents/autoClaimChunk.js, run by run_auto_claim.sh
// through HostileToggleHarness (evaluates: this file's stub part, the script, then runTests()).
var OUT = [];
var RESULT = 0;
function check(name, ok) { if (!ok) RESULT++; OUT.push((ok ? 'OK   ' : 'FAIL ') + name); }
var console = { info: function () {}, error: function (m) { OUT.push('     ERR: ' + m); RESULT++; } };
var global = {};
var PLACED = null;
var BlockEvents = { placed: function (fn) { PLACED = fn; } };
var CLAIMED = {};
var CALLS = [];
var STATUS = [];
var API = {
  isManagerLoaded: function () { return true; },
  getManager: function () {
    return { getChunk: function (p) { return CLAIMED[p.key] || null; } };
  },
  claimAsPlayer: function (player, dim, pos, checkOnly) {
    CALLS.push(dim + ':' + pos.x + ',' + pos.z + ':' + checkOnly);
    var key = dim + ':' + pos.x + ',' + pos.z;
    if (CLAIMED[key] === 'other') return { isSuccess: function () { return false; } };
    CLAIMED[key] = 'me';
    return { isSuccess: function () { return true; } };
  },
};
// Sable: ABOARD is the player's contraption; blocks past x 20000000 are on one.
var ABOARD = null;
var ON_TRAIN = null;
var SABLE = { getTrackingOrVehicleSubLevel: function () { return ABOARD; } };
SABLE['getContaining(net.minecraft.world.level.Level,net.minecraft.core.Vec3i)'] = function (level, pos) { return pos.x > 20000000 ? {} : null; };
function CreateBe() {}
function CopycatBe() {}
CopycatBe.prototype = new CreateBe();
var Java = {
  loadClass: function (name) {
    if (name.indexOf('SyncedBlockEntity') >= 0) return CreateBe;
    if (name.indexOf('CopycatBlockEntity') >= 0) return CopycatBe;
    if (name === 'com.pipinha.skybound.hull.CreateDecks') return { aboard: function () { return ON_TRAIN; } };
    if (name === 'dev.ryanhcode.sable.Sable') return { HELPER: SABLE };
    if (name.indexOf('FTBChunksAPI') >= 0) return { api: function () { return API; } };
    if (name.indexOf('ChunkDimPos') >= 0) return function (dim, x, z) { this.key = dim + ':' + x + ',' + z; };
    return function (x, z) { this.x = x; this.z = z; };
  },
};
var Text = {
  translatable: function (k, a) { return { green: function () { return k + '|' + a; } }; },
};
function player(fake) {
  return {
    isFake: function () { return fake; },
    level: { isClientSide: function () { return false; } },
    setStatusMessage: function (m) { STATUS.push(m); },
  };
}
// slots: -1 is a block without block entity, 0 a block entity without inventory.
function block(tags, slots, x, z, id, be) {
  return {
    id: id || 'minecraft:test',
    level: { dimension: 'minecraft:overworld' },
    pos: { x: x, z: z },
    hasTag: function (t) { return tags.indexOf(t) >= 0; },
    getEntity: function () { return slots < 0 ? null : be || {}; },
    getInventory: function () { return slots > 0 ? { getSlots: function () { return slots; } } : null; },
  };
}
function place(p, b) { PLACED({ player: p, block: b }); }

function runTests() {
  place(player(false), block([], 27, 33, -17));
  check('chest claims its chunk (2,-2)', CALLS.length === 1 && CALLS[0] === 'minecraft:overworld:2,-2:false');
  check('success shows the status message', STATUS.length === 1 && STATUS[0] === 'sunlit_claims.auto_claimed|2, -2');
  place(player(false), block([], 27, 40, -20));
  check('already claimed chunk is not claimed again', CALLS.length === 1);
  place(player(false), block(['minecraft:beds'], -1, 100, 100));
  check('bed claims even without block entity check', CALLS.length === 2);
  place(player(false), block([], -1, 300, 300));
  check('plain block (no block entity) never claims', CALLS.length === 2);
  place(player(false), block(['minecraft:all_signs'], 27, 500, 500));
  check('sign does not claim', CALLS.length === 2);
  place(player(false), block(['minecraft:banners'], 27, 520, 500));
  check('banner does not claim', CALLS.length === 2);
  place(player(true), block([], 27, 700, 700));
  check('fake player (deployer) does not claim', CALLS.length === 2);
  place(null, block([], 27, 720, 700));
  check('no player does not claim nor throw', CALLS.length === 2 && RESULT === 0);
  CLAIMED['minecraft:overworld:60,60'] = 'other';
  place(player(false), block([], 27, 960, 960));
  check('chunk of another team: no claim call, no message', CALLS.length === 2 && STATUS.length === 2);
  ABOARD = {};
  place(player(false), block([], 27, 1500, 1500));
  check('aboard a contraption: chest on land does not claim', CALLS.length === 2);
  ABOARD = null;
  place(player(false), block([], 27, 20481035, 20481029));
  check('block placed on a contraption from outside does not claim', CALLS.length === 2);
  place(player(false), block([], 27, 1500, 1500));
  check('back on land it claims again', CALLS.length === 3 && RESULT === 0);
  ON_TRAIN = {};
  place(player(false), block([], 27, 1700, 1700));
  check('aboard a Create contraption: chest on land does not claim', CALLS.length === 3);
  ON_TRAIN = null;

  var spot = 100000;
  function claims(name, want, b) {
    var before = CALLS.length;
    spot += 100;
    b.pos = { x: spot, z: 0 };
    place(player(false), b);
    check((want ? 'claims: ' : 'does not claim: ') + name, (CALLS.length > before) === want && RESULT === 0);
  }
  claims('furnace (3 slots)', true, block([], 3, 0, 0, 'minecraft:furnace'));
  claims('Create shaft', true, block([], 0, 0, 0, 'create:shaft', new CreateBe()));
  claims('Create addon', true, block([], 0, 0, 0, 'aeronautics:propeller_bearing', new CreateBe()));
  claims('Let it Walk! controls', true, block([], 0, 0, 0, 'let_it_walk:pilot_controls'));
  claims('Society machine', true, block([], 0, 0, 0, 'society:preserves_jar'));
  claims('one-slot drawer', true, block([], 1, 0, 0, 'functionalstorage:oak_1'));
  claims('waystone', true, block([], 0, 0, 0, 'waystones:waystone'));
  claims('furniture', false, block([], 0, 0, 0, 'tanukidecor:clock'));
  claims('plate or pedestal (1 slot)', false, block([], 1, 0, 0, 'another_furniture:shelf'));
  claims('copycat of Create', false, block([], 0, 0, 0, 'create:copycat_panel', new CopycatBe()));
  claims('copycat of Copycats+', false, block([], 0, 0, 0, 'copycats:copycat_slab', new CreateBe()));
  claims('Society block without block entity', false, block([], -1, 0, 0, 'society:lamp'));
  claims('crop with block entity', false, block([], 0, 0, 0, 'society:mana_fruit_crop'));
}
