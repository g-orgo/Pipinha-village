// Builds the villager conversations from tools/pack_tools/villager_talks/*.txt: the index in
// kubejs/startup_scripts/villagerTalks.js and the texts in kubejs/assets/society_talk/lang/.
// Usage: node tools/pack_tools/gen_villager_talks.js   (fails when a text is malformed)
//
// pairs_*.txt    "= Name+Name bond" opens a pair, "-" opens its next conversation (they are told in
//                order), "Name: english | portuguese" is one message. They never address the player.
// direct_*.txt   "= Name" opens a villager and low, mid or high the friendship level.
//                "+ en | pt" is small talk to the player.
//                bought, gift, meh, bad and visit open what is said about something the player did with
//                that villager (global.rememberVillager), also with "+". All but visit name the {item}.
//                "+" suits any item; "+food", "+drink", "+food,drink" and "+thing" only that sort of item
//                (global.villagerItemSort). Every sort needs at least one text. Clothes count as thing.
// partners.txt   "= Name profession" opens the player's partner in that profession (professionPartners, in
//                townLines.js), with the same low, mid and high small talk.
// Nothing said to the player may wait for an answer. %s is the player's name. In Portuguese the player's
// gender and the item's gender are never assumed.
const fs = require("fs");
const path = require("path");

const root = path.join(__dirname, "..", "..");
const source = path.join(__dirname, "villager_talks");
const NAMES = {
  Caroline: "banker", Aiden: "blacksmith", Ace: "carpenter", Haruna: "fisher", Veronica: "librarian",
  Leon: "market", Maria: "shepherd", Carlos: "trader", Evelyne: "witch",
};
const PARTNERS = JSON.parse(fs.readFileSync(path.join(__dirname, "profession_romance_texts.json"), "utf8"));
const BONDS = ["couple", "crush", "friends", "boss", "rivals", "tense", "neighbors"];
const TIERS = ["low", "mid", "high"];
const MEMORIES = ["bought", "gift", "meh", "bad", "visit"];
const SORTS = ["food", "drink", "thing"];
const texts = { en_us: {}, pt_br: {} };
const pairs = [];
const direct = [];
const recent = {};
let where = "";
const fail = (why) => { throw new Error(`${where}: ${why}`); };

const put = (key, raw) => {
  const parts = raw.split(" | ").map((part) => part.trim());
  if (parts.length !== 2 || !parts[0] || !parts[1]) fail(`needs "english | portuguese": ${raw}`);
  parts.forEach((part) => {
    if (part.replace(/%s/g, "").includes("%")) fail("only %s is allowed after %");
    if (/[\u2013\u2014]/.test(part)) fail("no dashes");
  });
  if ((parts[0].match(/%s/g) || []).length !== (parts[1].match(/%s/g) || []).length) fail("%s differs between languages");
  if (texts.en_us[key]) fail(`duplicate key ${key}`);
  if (key.includes(".recent.")) {
    // Name and item change places between texts, so both are numbered.
    parts.forEach((part, i) => {
      if (part.split("{item}").length !== (key.includes(".visit.") ? 1 : 2)) fail("wrong number of {item}");
      parts[i] = part.replace(/%s/g, "%1$s").replace("{item}", "%2$s");
    });
  } else if (raw.includes("{item}")) fail("{item} only goes in bought, gift, meh and bad");
  [texts.en_us[key], texts.pt_br[key]] = parts;
};
const npcOf = (name) => NAMES[name] || fail(`unknown villager ${name}`);

const readPairs = (line) => {
  const talk = pairs[pairs.length - 1];
  let match;
  if ((match = line.match(/^= (\w+)\+(\w+) (\w+)$/))) {
    if (!BONDS.includes(match[3])) fail(`unknown bond ${match[3]}`);
    const npcs = [npcOf(match[1]), npcOf(match[2])].sort();
    if (pairs.some((other) => other.npcs.join() === npcs.join())) fail("pair listed twice");
    pairs.push({ id: npcs.join("_"), npcs, bond: match[3], talks: [] });
  } else if (line === "-") {
    talk.talks.push([]);
  } else if ((match = line.match(/^(\w+): (.+)$/))) {
    const npc = npcOf(match[1]);
    const lines = talk.talks[talk.talks.length - 1];
    if (!talk.npcs.includes(npc)) fail(`${match[1]} is not in this pair`);
    if (match[2].includes("%s")) fail("villagers talking to each other do not address the player");
    put(`society_talk.pair.${talk.id}.${talk.talks.length - 1}.${lines.length}`, match[2]);
    lines.push(npc);
  } else fail(`cannot read "${line}"`);
};

let npc, tier;
let prof;
const readPartners = (line) => {
  let match;
  if ((match = line.match(/^= (\w+) (\w+)$/))) {
    npc = npcOf(match[1]);
    prof = match[2];
    if (!PARTNERS[prof] || PARTNERS[prof].npc !== npc) fail(`${match[1]} is not the partner of the ${prof}`);
  } else if (TIERS.includes(line)) {
    tier = line;
  } else if ((match = line.match(/^\+ (.+)$/))) {
    const number = direct.filter((talk) => talk.prof === prof && talk.tier === tier).length;
    const id = `${npc}_${prof}_${tier}_${number}`;
    direct.push({ id, npc, tier, prof });
    put(`society_talk.direct.${id}`, match[1]);
  } else fail(`cannot read "${line}"`);
};

const readDirect = (line) => {
  let match;
  if ((match = line.match(/^= (\w+)$/))) {
    npc = npcOf(match[1]);
    recent[npc] = { bought: [], gift: [], meh: [], bad: [], visit: [] };
  } else if (TIERS.includes(line) || MEMORIES.includes(line)) {
    tier = line;
  } else if ((match = line.match(/^\+([a-z,]*) (.+)$/)) && MEMORIES.includes(tier)) {
    if (match[1] && (tier === "visit" || !match[1].split(",").every((sort) => SORTS.includes(sort)))) fail(`unknown sort of item ${match[1]}`);
    put(`society_talk.recent.${npc}.${tier}.${recent[npc][tier].length}`, match[2]);
    recent[npc][tier].push(match[1] || "any");
  } else if ((match = line.match(/^\+ (.+)$/))) {
    const number = direct.filter((talk) => talk.npc === npc && talk.tier === tier).length;
    const id = `${npc}_${tier}_${number}`;
    direct.push({ id, npc, tier });
    put(`society_talk.direct.${id}`, match[1]);
  } else fail(`cannot read "${line}"`);
};

fs.readdirSync(source).filter((file) => file.endsWith(".txt")).sort().forEach((file) => {
  const read = file.startsWith("pairs_") ? readPairs : file === "partners.txt" ? readPartners : readDirect;
  fs.readFileSync(path.join(source, file), "utf8").split("\n").forEach((line, i) => {
    where = `${file}:${i + 1}`;
    if (line.trim() && !line.startsWith("#")) read(line.trim());
  });
});

where = "check";
const ids = Object.values(NAMES);
if (pairs.length !== (ids.length * (ids.length - 1)) / 2) fail("some pair of villagers has no conversation");
pairs.forEach((pair) => pair.talks.forEach((lines) => {
  if (!pair.talks.length || new Set(lines).size !== 2) fail(`${pair.id}: both villagers must speak`);
}));
ids.forEach((id) => TIERS.forEach((level) => {
  if (!direct.some((talk) => talk.npc === id && talk.tier === level && !talk.prof)) fail(`${id} ${level}: no text`);
}));
Object.keys(PARTNERS).forEach((id) => TIERS.forEach((level) => {
  if (!direct.some((talk) => talk.prof === id && talk.tier === level)) fail(`partner of the ${id} ${level}: no text`);
}));
ids.forEach((id) => MEMORIES.forEach((kind) => {
  SORTS.forEach((sort) => {
    if (!recent[id][kind].some((sorts) => sorts === "any" || sorts.split(",").includes(sort))) fail(`${id} ${kind}: no text for ${sort}`);
  });
}));

const langDir = path.join(root, "kubejs/assets/society_talk/lang");
fs.mkdirSync(langDir, { recursive: true });
Object.keys(texts).forEach((lang) => fs.writeFileSync(path.join(langDir, `${lang}.json`), JSON.stringify(texts[lang], null, 2) + "\n"));
const rows = (list) => list.map((row) => `    ${JSON.stringify(row)},`).join("\n");
fs.writeFileSync(path.join(root, "kubejs/startup_scripts/villagerTalks.js"), `console.info("[SOCIETY] villagerTalks.js loaded");
// GENERATED by tools/pack_tools/gen_villager_talks.js from tools/pack_tools/villager_talks/. Do not edit.
// Who talks to whom, in what order. Used by server_scripts/npcs/villagerChat.js.
// talks: one list of speakers per conversation, in the order the bond grows.
global.villagerTalks = {
  pairs: [
${rows(pairs)}
  ],
  direct: [
${rows(direct)}
  ],
  recent: ${JSON.stringify(recent)},
};
`);
console.log(`${pairs.length} pairs, ${pairs.reduce((sum, pair) => sum + pair.talks.length, 0)} conversations, ${direct.length} small talks, ${Object.keys(texts.en_us).length} texts per language`);
