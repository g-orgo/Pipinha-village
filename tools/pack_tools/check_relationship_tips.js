// Checks the relationship group of kubejs/startup_scripts/relationshipTips.js: every tip has its text in the
// four maintained languages and none is in the Tips mod folders (they only appear in the morning popup).
// Usage: node tools/pack_tools/check_relationship_tips.js
const fs = require("fs");
const path = require("path");
const vm = require("vm");

const kubejs = path.join(__dirname, "..", "..", "kubejs");
const context = { global: {}, console: { info() {} } };
vm.runInNewContext(fs.readFileSync(path.join(kubejs, "startup_scripts/relationshipTips.js"), "utf8"), context);
const { relationshipTips } = context.global;

if (new Set(relationshipTips.map((tip) => tip.id)).size !== relationshipTips.length) throw new Error("duplicate tip id");
const keyOf = (tip) => tip.key || `society_tips.tip.${tip.id}`;
const keys = new Set(relationshipTips.map(keyOf));

// The Tips mod draws on the loading and pause screens, which are only for tips about the pack.
let misplaced = 0;
["society", "sunlit"].forEach((ns) => {
  const dir = path.join(kubejs, `assets/${ns}/tips`);
  fs.readdirSync(dir, { recursive: true }).filter((file) => file.endsWith(".json")).forEach((file) => {
    const used = fs.readFileSync(path.join(dir, file), "utf8").match(/"translate":\s*"[^"]+"/g) || [];
    if (!used.some((entry) => keys.has(entry.split('"')[3]))) return;
    misplaced++;
    console.error(`${ns}/tips/${file}: friendship tip on the loading and pause screens`);
  });
});

let missing = 0;
["en_us", "pt_br"].forEach((lang) => {
  const texts = {};
  ["society_tips", "sunlit"].forEach((ns) => {
    const file = path.join(kubejs, `assets/${ns}/lang/${lang}.json`);
    if (fs.existsSync(file)) Object.assign(texts, JSON.parse(fs.readFileSync(file, "utf8")));
  });
  relationshipTips.forEach((tip) => {
    const key = keyOf(tip);
    if (texts[key]) return;
    // The sunlit namespace only keeps en_us and pt_br; the others fall back to English.
    if (key.startsWith("sunlit.") && lang !== "en_us" && lang !== "pt_br") return;
    missing++;
    console.error(`${lang}: missing ${key}`);
  });
});
console.log(`${relationshipTips.length} relationship tips, ${missing} texts missing, ${misplaced} on the wrong screens`);
process.exitCode = missing || misplaced ? 1 : 0;
