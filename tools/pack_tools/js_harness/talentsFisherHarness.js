// Node vm harness for kubejs/startup_scripts/professions/talentsFisher.js and
// kubejs/server_scripts/professions/talentsFisher.js. Run: node talentsFisherHarness.js
const fs = require("fs");
const path = require("path");
const vm = require("vm");
const assert = require("assert");

const ROOT = path.resolve(__dirname, "..", "..", "..");
const STARTUP = path.join(ROOT, "kubejs/startup_scripts/professions/talentsFisher.js");
const SERVER = path.join(ROOT, "kubejs/server_scripts/professions/talentsFisher.js");

const STARDEW = {
  BAR_SIZE: "bar_size",
  LINE_STRENGTH: "line_strength",
  TREASURE_CHANCE_BONUS: "treasure_chance_bonus",
};

function makeContext() {
  const logs = [];
  const handlers = { loggedIn: [], respawned: [], tick: [] };
  const global = {};
  global.talentTier = () => 0;
  global.hasProfessionCombo = () => false;
  global.playerTicks = () => 0;
  global.getQualityLevel = (s) => s.quality || 0;
  global.setQualityLevel = (s, l) => { s.quality = l; };
  global.handleExtraFishing = () => {};
  const classes = {
    "net.minecraft.world.entity.ai.attributes.AttributeModifier": function (id, amount, op) {
      this.id = id; this.amountValue = amount; this.op = op;
      this.amount = () => this.amountValue;
    },
    "net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation": { ADD_VALUE: "ADD_VALUE" },
    "com.bonker.stardewfishing.common.init.SFAttributes": STARDEW,
    "com.teammetallurgy.aquaculture.api.AquacultureAPI": {
      FISH_DATA: {
        hasFilletAmount: (item) => item.id === "minecraft:cod" || item.id === "minecraft:salmon",
        "getFilletAmount(net.minecraft.world.item.Item)": (item) => (item.id === "minecraft:cod" ? 2 : 3),
      },
    },
  };
  const sandbox = {
    console: {
      info: (m) => logs.push(["info", m]),
      error: (m) => logs.push(["error", m]),
    },
    global,
    Java: { loadClass: (n) => classes[n] },
    Item: {
      of: (id, count) => ({ id, count, quality: 0 }),
    },
    PlayerEvents: {
      loggedIn: (f) => handlers.loggedIn.push(f),
      respawned: (f) => handlers.respawned.push(f),
      tick: (f) => handlers.tick.push(f),
    },
  };
  sandbox.$AttributeModifier = undefined;
  vm.createContext(sandbox);
  return { sandbox, global, logs, handlers };
}

// Fake attribute instance with a modifier map like the game's AttributeInstance.
function makeAttrs() {
  const inst = () => {
    const map = {};
    return {
      getModifier: (id) => map[id] || null,
      "removeModifier(net.minecraft.resources.ResourceLocation)": (id) => { delete map[id]; },
      addTransientModifier: (m) => { map[m.id] = m; },
      _map: map,
    };
  };
  const byName = {};
  return {
    get(holder) {
      if (!byName[holder]) byName[holder] = inst();
      return byName[holder];
    },
    raw: byName,
  };
}

function makePlayer(attrs, opts = {}) {
  return {
    fake: !!opts.fake,
    isFake() { return this.fake; },
    isCrouching() { return !!opts.crouch; },
    getAttribute(holder) { return attrs.get(holder); },
  };
}

function makeDrops(items) {
  const list = items.slice();
  return {
    size: () => list.length,
    get: (i) => list[i],
    set: (i, v) => { list[i] = v; },
    items: list,
  };
}

function fish(id, count, quality) {
  return { id, count, quality: quality || 0, hasTag: (t) => t === "minecraft:fishes", getItem: () => ({ id }) };
}

const results = [];
function test(name, fn) {
  try {
    fn();
    results.push(`PASS ${name}`);
  } catch (err) {
    results.push(`FAIL ${name}: ${err.message}`);
  }
}

function loadAll(ctx) {
  vm.runInContext("(() => {" + fs.readFileSync(STARTUP, "utf8") + "\n})();", ctx.sandbox, { filename: "startup" });
  vm.runInContext(fs.readFileSync(SERVER, "utf8") + "\nglobal.syncFisherTalent = syncFisherTalent;", ctx.sandbox, { filename: "server" });
}

// Sync logic (server script) --------------------------------------------------
test("tier 0 leaves no fisher modifiers", () => {
  const ctx = makeContext(); loadAll(ctx);
  const attrs = makeAttrs();
  const p = makePlayer(attrs);
  ctx.global.syncFisherTalent(p);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 0);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.LINE_STRENGTH)._map).length, 0);
});

for (const tier of [1, 2, 3]) {
  test(`tier ${tier} sets bar size and line strength`, () => {
    const ctx = makeContext(); loadAll(ctx);
    ctx.global.talentTier = () => tier;
    const attrs = makeAttrs();
    ctx.global.syncFisherTalent(makePlayer(attrs));
    const bar = attrs.get(STARDEW.BAR_SIZE)._map["society:talent_fisher_bar"];
    const line = attrs.get(STARDEW.LINE_STRENGTH)._map["society:talent_fisher_line"];
    assert.strictEqual(bar.amountValue, ctx.global.FISHER_TALENT.barSize[tier]);
    assert.ok(Math.abs(line.amountValue - ctx.global.FISHER_TALENT.lineStrength[tier]) < 1e-9);
    assert.strictEqual(bar.op, "ADD_VALUE");
  });
}

test("fisher + winemaker pair adds treasure bonus", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.talentTier = () => 1;
  ctx.global.hasProfessionCombo = (p, a, b) => a === "fisher" && b === "winemaker";
  const attrs = makeAttrs();
  ctx.global.syncFisherTalent(makePlayer(attrs));
  const t = attrs.get(STARDEW.TREASURE_CHANCE_BONUS)._map["society:talent_fisher_treasure"];
  assert.ok(t && Math.abs(t.amountValue - 0.05) < 1e-9);
});

test("treasure bonus removed when pair is gone", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.talentTier = () => 1;
  let paired = true;
  ctx.global.hasProfessionCombo = () => paired;
  const attrs = makeAttrs();
  const p = makePlayer(attrs);
  ctx.global.syncFisherTalent(p);
  paired = false;
  ctx.global.syncFisherTalent(p);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.TREASURE_CHANCE_BONUS)._map).length, 0);
});

test("modifiers removed when profession is lost", () => {
  const ctx = makeContext(); loadAll(ctx);
  let tier = 2;
  ctx.global.talentTier = () => tier;
  const attrs = makeAttrs();
  const p = makePlayer(attrs);
  ctx.global.syncFisherTalent(p);
  tier = 0;
  ctx.global.syncFisherTalent(p);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 0);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.LINE_STRENGTH)._map).length, 0);
});

test("resync does not duplicate or churn modifiers", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.talentTier = () => 3;
  const attrs = makeAttrs();
  const p = makePlayer(attrs);
  const first = ctx.global.syncFisherTalent(p);
  const second = ctx.global.syncFisherTalent(p);
  assert.ok(first > 0);
  assert.strictEqual(second, 0);
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 1);
});

test("fake player is ignored", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.talentTier = () => 3;
  const attrs = makeAttrs();
  ctx.global.syncFisherTalent(makePlayer(attrs, { fake: true }));
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 0);
});

test("tick sync runs only every 100 ticks", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.talentTier = () => 1;
  const attrs = makeAttrs();
  const p = makePlayer(attrs);
  ctx.global.playerTicks = () => 1;
  ctx.handlers.tick[0]({ player: p });
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 0);
  ctx.global.playerTicks = () => 200;
  ctx.handlers.tick[0]({ player: p });
  assert.strictEqual(Object.keys(attrs.get(STARDEW.BAR_SIZE)._map).length, 1);
});

// Fillet logic (startup script) -----------------------------------------------
test("fillets replace fish, keep count and quality", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.hasProfessionCombo = (p, a, b) => a === "fisher" && b === "cook";
  const drops = makeDrops([fish("minecraft:cod", 2, 3)]);
  const e = { getEntity: () => makePlayer(makeAttrs(), { crouch: true }), getDrops: () => drops };
  const changed = ctx.global.fisherFilletDrops(e);
  assert.strictEqual(changed, 1);
  assert.strictEqual(drops.items.length, 1);
  assert.strictEqual(drops.items[0].id, "aquaculture:fish_fillet_raw");
  assert.strictEqual(drops.items[0].count, 4);
  assert.strictEqual(drops.items[0].quality, 3);
});

test("fish without fillet amount stays untouched", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.hasProfessionCombo = () => true;
  const junk = fish("minecraft:leather", 1);
  junk.hasTag = () => false;
  const drops = makeDrops([junk]);
  const e = { getEntity: () => makePlayer(makeAttrs(), { crouch: true }), getDrops: () => drops };
  assert.strictEqual(ctx.global.fisherFilletDrops(e), 0);
  assert.strictEqual(drops.items[0], junk);
});

test("no fillets without crouch or without fisher+cook", () => {
  const ctx = makeContext(); loadAll(ctx);
  ctx.global.hasProfessionCombo = () => true;
  const drops = makeDrops([fish("minecraft:cod", 1)]);
  const standing = { getEntity: () => makePlayer(makeAttrs(), { crouch: false }), getDrops: () => drops };
  assert.strictEqual(ctx.global.fisherFilletDrops(standing), 0);
  ctx.global.hasProfessionCombo = () => false;
  const crouching = { getEntity: () => makePlayer(makeAttrs(), { crouch: true }), getDrops: () => drops };
  assert.strictEqual(ctx.global.fisherFilletDrops(crouching), 0);
});

test("fillet error is logged and original fishing still runs", () => {
  const ctx = makeContext(); loadAll(ctx);
  let calls = 0;
  ctx.global.handleExtraFishing = () => { calls++; };
  vm.runInContext("(() => {" + fs.readFileSync(STARTUP, "utf8") + "\n})();", ctx.sandbox, { filename: "startup3" });
  const bad = { getEntity: () => { throw new Error("boom"); }, getDrops: () => null };
  ctx.global.handleExtraFishing(bad);
  assert.strictEqual(calls, 1);
  assert.ok(ctx.logs.some((l) => l[0] === "error" && l[1].includes("[professions] fisher fillets failed")));
});

console.log(results.join("\n"));
const failed = results.filter((r) => r.startsWith("FAIL")).length;
console.log(`${results.length - failed}/${results.length} passed`);
process.exit(failed ? 1 : 0);
