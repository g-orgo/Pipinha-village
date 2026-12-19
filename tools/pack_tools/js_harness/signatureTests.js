// Node harness for kubejs/startup_scripts/professions/signature.js.
// Loads the real module in a sandbox with stubs for the KubeJS and NBT objects it uses.
// Usage: node tools/pack_tools/js_harness/signatureTests.js (from the project root).
"use strict";
const fs = require("fs");
const path = require("path");
const vm = require("vm");

const ROOT = path.resolve(__dirname, "../../..");
const SOURCE = fs.readFileSync(path.join(ROOT, "kubejs/startup_scripts/professions/signature.js"), "utf8");

// Minimal compound tag: merge, contains, getCompound, getString, getInt.
function makeTag(data) {
  const store = Object.assign({}, data || {});
  return {
    merge(obj) { Object.assign(store, JSON.parse(JSON.stringify(obj))); },
    contains(key) { return Object.prototype.hasOwnProperty.call(store, key); },
    getCompound(key) { return makeTag(store[key] || {}); },
    getString(key) { return store[key] === undefined ? "" : String(store[key]); },
    getInt(key) { return store[key] === undefined ? 0 : Number(store[key]); },
    isEmpty() { return Object.keys(store).length === 0; },
    snapshot() { return JSON.parse(JSON.stringify(store)); },
  };
}

function makeStack(empty, data) {
  const stack = { data: makeTag(data), isEmpty() { return empty; } };
  stack.customData = undefined;
  Object.defineProperty(stack, "customData", {
    get() { return makeTag(stack.data.snapshot()); },
  });
  stack.setCustomData = (tag) => { stack.data = makeTag(tag.snapshot()); };
  return stack;
}

function makePlayer(name, fake) {
  return { username: name, isFake() { return !!fake; } };
}

// Tier table per player and profession; unknown profession gives 0 like the real talentTier.
function run(tiers, extra) {
  const log = [];
  const sandbox = {
    console: {
      info(m) { log.push(m); },
      error(m) { log.push(m); },
      warn() {},
      log() {},
    },
    String,
    Number,
    JSON,
    Math,
    global: {
      talentTier(player, id) { return (tiers[player.username] || {})[id] || 0; },
      getQualityLevel(stack) { return stack.quality || 0; },
      applySpecialtyArtisan(blockId, player, stack) { return "artisan"; },
      applySpecialtyHusbandry(player, stack, canHaveQuality) { return stack; },
      applySpecialtyFishing(player, drops) { return "fishing"; },
      vinicultureMachines: ["society:wine_keg", "society:aging_cask", "society:ancient_cask"],
    },
  };
  Object.assign(sandbox.global, extra || {});
  vm.createContext(sandbox);
  vm.runInContext(SOURCE, sandbox, { filename: "signature.js" });
  return { g: sandbox.global, log };
}

let failures = 0;
const results = [];
function check(name, ok) {
  if (!ok) failures++;
  results.push((ok ? "OK   " : "FAIL ") + name);
}

const tiers = { Ana: { farmer: 1, winemaker: 2, rancher: 3, fisher: 0 } };
const ana = makePlayer("Ana");
const fake = makePlayer("Bot", true);

{
  const { g } = run(tiers);
  // Tier multipliers.
  const expect = [1, 1.05, 1.08, 1.12];
  [1, 2, 3].forEach((tier) => {
    const s = makeStack(false, {});
    s.data = makeTag({ pipinha_maker: { id: "x", name: "a", tier: tier } });
    check(`multiplier tier ${tier}`, g.signatureMultiplier(s) === expect[tier]);
  });
  check("multiplier unsigned is 1", g.signatureMultiplier(makeStack(false, {})) === 1);
  check("multiplier empty stack is 1", g.signatureMultiplier(makeStack(true, {})) === 1);

  // Signing by tier.
  const farm = makeStack(false, { other: { keep: 1 } });
  check("sign farmer tier 1", g.signProduct(ana, "farmer", farm) === true);
  const info = g.signatureInfo(farm);
  check("info id/name/tier", info && info.id === "farmer" && info.name === "Ana" && info.tier === 1);
  check("other custom data kept", farm.data.snapshot().other.keep === 1);

  // Tier 0 is a no-op.
  const none = makeStack(false, {});
  check("tier 0 not signed", g.signProduct(ana, "fisher", none) === false && g.signatureInfo(none) === null);

  // Fake player and empty stack.
  check("fake player not signed", g.signProduct(fake, "farmer", makeStack(false, {})) === false);
  check("empty stack not signed", g.signProduct(ana, "farmer", makeStack(true, {})) === false);

  // Double-sign keeps the first signature.
  const twice = makeStack(false, {});
  g.signProduct(ana, "winemaker", twice);
  check("double-sign first wins", g.signProduct(ana, "farmer", twice) === false && g.signatureInfo(twice).id === "winemaker");
  check("double-sign tier stays 2", g.signatureInfo(twice).tier === 2);
}

{
  // Specialty wrappers sign the output with the right profession.
  const { g } = run(tiers);
  const wine = makeStack(false, {});
  g.applySpecialtyArtisan("society:wine_keg", ana, wine);
  check("artisan wine signed as winemaker", g.signatureInfo(wine) && g.signatureInfo(wine).id === "winemaker");

  const other = makeStack(false, {});
  g.applySpecialtyArtisan("society:oven", ana, other);
  check("artisan non-wine not signed", g.signatureInfo(other) === null);

  const milk = makeStack(false, {});
  milk.quality = 2;
  g.applySpecialtyHusbandry(ana, milk, true);
  check("husbandry quality>=1 signed as rancher", g.signatureInfo(milk) && g.signatureInfo(milk).id === "rancher");

  const plain = makeStack(false, {});
  g.applySpecialtyHusbandry(ana, plain, true);
  check("husbandry quality 0 not signed", g.signatureInfo(plain) === null);
}

{
  // Missing wrapped globals must not break loading; the module wraps only what exists.
  const { g } = run({}, { applySpecialtyArtisan: undefined });
  check("fake player not signed via wrapper", g.signProduct(fake, "winemaker", makeStack(false, {})) === false);
}


console.log(results.join("\n"));
console.log(failures === 0 ? "PASS signatureTests" : `FAIL signatureTests (${failures})`);
process.exit(failures === 0 ? 0 : 1);
