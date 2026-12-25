#!/usr/bin/env node
// Prints the final shipping bin values (global.trades) as JSON, without opening the game:
//   node tools/pack_tools/sell_values.js   ->   {"trades": {id: [value, attribute]}, "metals": [...], "rebalanced": n}
// It runs the startup scripts that write global.trades, in KubeJS order (priority, then path), so the crop
// rebalance, canonical items and unsellable items are already applied. Used by check_shops.py and
// mercantil_discounts.py. Any script that throws aborts the run: a partial price list is worse than none.
const fs = require("fs");
const path = require("path");
const vm = require("vm");

const ROOT = path.resolve(__dirname, "../..");
const SCRIPTS = path.join(ROOT, "kubejs/startup_scripts");
// Scripts that write prices, plus the ones they read from (machine recipes, canonical ids, aged names).
const PRICE_CHAIN = /global\.trades\.(set|delete)\(|global\.(canonicalItems|agedName|\w*Recipes)\s*=/;

const files = fs
  .readdirSync(SCRIPTS, { recursive: true })
  .map((file) => String(file).split(path.sep).join("/"))
  .filter((file) => file.endsWith(".js"))
  .map((file) => {
    const source = fs.readFileSync(path.join(SCRIPTS, file), "utf8");
    const priority = source.match(/^\/\/ *priority: *(-?\d+)/m);
    return { file, source, priority: priority ? Number(priority[1]) : 0 };
  })
  .filter(({ file, source }) => PRICE_CHAIN.test(source))
  .sort((a, b) => b.priority - a.priority || (a.file < b.file ? -1 : 1));

const logs = [];
// Stands for any game class or event: callable, constructible, and every property is itself.
const anything = new Proxy(function () {}, {
  get: (target, key) => (key === Symbol.toPrimitive ? () => "" : anything),
  apply: () => anything,
  construct: () => anything,
});
const log = (message) => logs.push(String(message));
const global_ = { playerTicks: () => 0 };
const context = vm.createContext({
  global: global_,
  console: { info: log, log, warn: log, error: log },
  StartupEvents: anything, ItemEvents: anything, BlockEvents: anything, ForgeEvents: anything,
  NativeEvents: anything, Java: anything, JsonIO: anything, Text: anything, Utils: anything,
  booleanProperty: anything, integerProperty: anything, directionProperty: anything,
  Platform: { isLoaded: () => true, isClientEnvironment: () => false },
  Item: { of: (item) => item, exists: () => true },
  Ingredient: { of: (item) => item },
});
// Rhino gives item ids a ResourceLocation-like path and namespace.
vm.runInContext(
  `["namespace", "path"].forEach((key, index) => Object.defineProperty(String.prototype, key, {
    get() { return String(this).split(":")[index]; },
  }));`,
  context
);
for (const { file, source } of files) {
  try {
    vm.runInContext(`(function () {${source}\n})();`, context, { filename: file });
  } catch (error) {
    console.error(`${file}: ${error.message}`);
    process.exit(1);
  }
}

const trades = {};
global_.trades.forEach((trade, id) => {
  trades[id] = [Number(trade.value), String(trade.multiplier).replace(/^shippingbin:|_sell_multiplier$/g, "")];
});
const rebalanced = logs.map((line) => line.match(/globalPriceBalance\.js: (\d+)/)).find(Boolean);
console.log(JSON.stringify({
  trades,
  metals: Array.from(global_.createMetalItems || []).map(String),
  rebalanced: rebalanced ? Number(rebalanced[1]) : 0,
  // Read by villager_catalog.py.
  meals: ["cooking", "cocktails", "herbalBrews", "brews", "wines"].map((key) =>
    Array.from(global_[key] || []).map((meal) => String(meal.item))
  ),
  duplicates: Object.keys(global_.canonicalItems || {}),
}));
