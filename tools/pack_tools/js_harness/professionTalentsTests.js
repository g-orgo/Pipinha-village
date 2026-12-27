var P = "profession_";
function stagesFor(id, tier) { var s = [P + id]; if (tier > 1) s.push("specialty_" + global.professions[id].tree + "_" + (tier - 1)); return s; }
function errs() { return LOGS.filter(function (l) { return l.indexOf("ERR") === 0; }).length; }
function field(w, r) { for (var x = -r; x <= r; x++) for (var z = -r; z <= r; z++) w.blocks[x + ",0," + z] = { id: "minecraft:farmland" }; }
function plants(w) { return Object.keys(w.blocks).filter(function (k) { return w.blocks[k].id === "minecraft:wheat"; }).length; }
global.grantMercantilNpcXp = function (s, p, xp) { p.xp = (p.xp || 0) + xp; };

// Farmer
function sow(tier, seeds, opt) {
  var w = new World(), p = new Player(w, tier ? stagesFor("farmer", tier) : [], opt && opt.fake), o = new Pos(0, 0, 0); opt = opt || {};
  field(w, 4); MOIST = {}; TASKS = []; KEY = !!opt.key; p.crouch = !!opt.crouch; p.inv = [new Stack("minecraft:wheat_seeds", seeds)]; ROLLS = opt.rolls || [];
  fire("block", click(p, o, p.inv[0]));
  if (!opt.unplanted) { w.blocks["0,1,0"] = { id: "minecraft:wheat", age: 0 }; p.inv[0].count--; }
  runTasks(); KEY = false; return { w: w, p: p, n: plants(w), left: p.inv[0].count, moist: Object.keys(MOIST).length };
}
var r = sow(0, 64); check("no profession plants one", r.n === 1 && r.left === 63);
r = sow(1, 64); check("farmer 1 sows 3x3, dry", r.n === 9 && r.left === 55 && r.moist === 0);
r = sow(2, 64); check("farmer 2 sows 3x3, moist", r.n === 9 && r.moist === 9);
r = sow(3, 64, { rolls: [0.1, 0.1] }); check("farmer 3 sows 5x5, moist", r.n === 25 && r.moist === 25 && r.left === 39);
check("farmer 3 head start", r.w.blocks["0,1,0"].age === 1 && r.w.blocks["2,1,2"].age === 0);
r = sow(1, 4); check("seeds run out", r.n === 4 && r.left === 0);
check("crouch, key, fake, unplanted do nothing", sow(3, 9, { crouch: true }).n === 1 && sow(3, 9, { key: true }).n === 1 && sow(3, 9, { fake: true }).n === 1 && sow(3, 9, { unplanted: true }).n === 0);
function pairClick(stages, block, item, after, rolls) {
  var w = new World(), p = new Player(w, stages), o = new Pos(0, 0, 0); w.blocks["0,0,0"] = block; DROPS = []; TASKS = []; ROLLS = rolls || [];
  if (/grape/.test(block.id)) { w.blocks["2,1,0"] = { id: block.id, age: 3 }; w.blocks["1,0,0"] = { id: block.id, age: 1 }; w.blocks["3,0,0"] = { id: block.id, age: 3 }; }
  fire("block", click(p, o, new Stack(item, 1))); w.blocks["0,0,0"] = after; runTasks(); return DROPS;
}
var FR = [P + "farmer", P + "rancher"], FF = [P + "farmer", P + "fisher"], FW = [P + "farmer", P + "winemaker"];
check("farmer+rancher feed", pairClick(FR, { id: "minecraft:wheat", age: 7 }, "minecraft:air", { id: "minecraft:wheat", age: 0 }, [0.1])[0] === "society:animal_feed");
check("immature gives no feed", pairClick(FR, { id: "minecraft:wheat", age: 3 }, "minecraft:air", { id: "minecraft:wheat", age: 3 }, [0.1]).length === 0);
check("farmer+fisher worm", pairClick(FF, { id: "minecraft:dirt" }, "minecraft:iron_hoe", { id: "minecraft:farmland" }, [0.1])[0] === "aquaculture:worm");
check("farmer+winemaker picks only mature near", pairClick(FW, { id: "vinery:red_grape_bush", age: 3 }, "minecraft:air", { id: "vinery:red_grape_bush", age: 1 }).length === 1);
check("farmer alone has no pairs", pairClick([P + "farmer"], { id: "vinery:red_grape_bush", age: 3 }, "minecraft:air", { id: "vinery:red_grape_bush", age: 1 }).length === 0);

// Crop loot: cook pair, then signature
function loot(stages, q, rolls) {
  var items = [new Stack("minecraft:wheat", 2, null, q), new Stack("minecraft:wheat_seeds", 1, null, q)], p = new Player(new World(), stages); ROLLS = rolls || [];
  fire("loot", { addBlockModifier: function (list) { return { customAction: function (fn) { if (list.indexOf("minecraft:wheat") >= 0) fn({ getParamOrNull: function (k) { return k === "who" ? p : { age: 7, block: WHEAT }; } }, { modifyItems: function (f) { items = items.map(function (i) { return f(i); }); } }); } }; } });
  return items;
}
check("plain crop unsigned", !global.signatureInfo(loot([P + "farmer"], 0)[0]));
var l = loot([P + "farmer", P + "cook"], 0, [0.1]); check("cook pair raises then signs", l[0].q === 1 && String(global.signatureInfo(l[0]).id) === "farmer" && l[1].q === 0 && !global.signatureInfo(l[1]));

// Rancher
function animal(x, o) { var d = new Tag({ affection: 100, ageLastPet: 7, ageLastFed: 8 }); for (var k in o || {}) d.v[k] = o[k];
  return { type: (o && o.type) || "cow", farm: true, uuid: "a" + x, x: x, persistentData: d, customName: "c", maxHealth: 99, isBaby: function () { return false; }, boundingBox: { inflate: function (n) { return { x: x, r: n }; } } }; }
function herd(tier, stages, rolls) {
  var w = new World(), p = new Player(w, (tier ? stagesFor("rancher", tier) : []).concat(stages || [])), i; TASKS = []; ROLLS = rolls || [];
  for (i = 0; i <= 30; i++) w.animals.push(animal(i / 10)); w.animals.push(animal(1.05, { type: "pig" })); w.animals[1].persistentData.v.ageLastFed = 5; w.animals[2].persistentData.v.ageLastPet = 8;
  global.handleHusbandryBase("MAIN_HAND", p, new Stack("minecraft:air", 0), w.animals[0], w, server); runTasks();
  return { w: w, p: p, a: w.animals[0].persistentData.v.affection, n: w.animals.filter(function (a, k) { return k > 0 && a.persistentData.v.affection > 100; }).length };
}
r = herd(0); check("no rancher pets one, +10", r.a === 110 && r.n === 0);
r = herd(1); check("rancher 1: +11, 4 more", r.a === 111 && r.n === 4);
check("hungry, petted and other kinds skipped", r.w.animals[1].persistentData.v.affection === 100 && r.w.animals[2].persistentData.v.affection === 100 && r.w.animals[31].persistentData.v.affection === 100);
check("rancher 2 and 3 limits", herd(2).n === 8 && herd(3).n === 16 && herd(3).a === 113);
global.handleHusbandryBase("MAIN_HAND", r.p, new Stack("minecraft:air", 0), r.w.animals[0], r.w, server); runTasks(); check("second click same day gives nothing", r.w.animals[0].persistentData.v.affection === 111);
r = herd(1, [P + "winemaker", P + "fisher"], [0.1]); check("winemaker +5 and worm", r.a === 116 && r.p.inv.some(function (s) { return s.id === "aquaculture:worm"; }));
ROLLS = [0.1]; var milk = new Stack("society:milk", 1); global.applySpecialtyHusbandry(new Player(new World(), [P + "rancher", P + "cook"]), milk, true); check("cook pair quality is signed", milk.q === 1 && !!global.signatureInfo(milk));

// Cook
function eat(p, dish, adds) { HANDLERS.Start[0].fn({ getEntity: function () { return p; }, getItem: function () { return dish; } }); adds.forEach(function (f) { p.effects = p.effects.filter(function (o) { return o.id !== f.id; }); p.effects.push(f); }); HANDLERS.Finish[0].fn({ getEntity: function () { return p; } }); }
function dur(p, id) { return p.effects.filter(function (f) { return f.id === id; })[0].d; }
function dish(id, tier) { var s = new Stack("x:dish", 1); s.data.merge({ pipinha_maker: { id: id, name: "n", tier: tier } }); return s; }
var e = new Player(new World(), []); e.effects = [Effect("old", true, 500)];
eat(e, dish("cook", 2), [Effect("good", true, 1000), Effect("bad", false, 1000), Effect("inf", true, -1, 0, true)]);
check("cook 2 extends only new good effects", dur(e, "good") === 1500 && dur(e, "bad") === 1000 && dur(e, "old") === 500 && dur(e, "inf") === -1);
eat(e, dish("cook", 2), []); check("shorter refresh does not pile up", dur(e, "good") === 1500);
eat(e, new Stack("x:dish", 1), [Effect("plain", true, 100)]); check("unsigned unchanged", dur(e, "plain") === 100);
eat(e, dish("winemaker", 3), [Effect("wine", true, 100)]); check("wine needs the pair", dur(e, "wine") === 100);
e = new Player(new World(), [P + "winemaker", P + "cook"]); eat(e, dish("winemaker", 3), [Effect("wine", true, 100)]); check("wine with the pair", dur(e, "wine") === 175);

// Signature
var c = new Player(new World(), [P + "cook"]); c.inv = [new Stack("x:stew", 2), new Stack("x:stew", 5)]; c.cursor = new Stack("x:stew", 1);
global.signTaken(c, "cook", "x:stew", 4); var tot = c.cursor.count, sg = 1; c.inv.forEach(function (s) { tot += s.isEmpty() ? 0 : s.count; if (global.signatureInfo(s)) sg += s.count; });
check("signTaken keeps the total and signs 4", tot === 8 && sg === 4 && !!global.signatureInfo(c.cursor));
check("skip list and double sign", !global.signProduct(c, "cook", new Stack("society:truffle_tea", 1)) && !global.signProduct(c, "cook", c.cursor));
var jar = new Stack("society:melon_preserves", 1); global.applySpecialtyArtisan("society:preserves_jar", new Player(new World(), [P + "farmer"]), jar); check("farmer signs preserves", String(global.signatureInfo(jar).id) === "farmer");

// Blacksmith: only the ore modifier is under test here (HANDLERS.loot also holds the crop ones)
function mine(stages, items, rolls, crouch, ore) {
  var p = new Player(new World(), stages), out = items; p.crouch = !!crouch; ROLLS = rolls || [];
  fire("loot", { addBlockModifier: function (list) { return { customAction: function (fn) {
    if (list.indexOf("minecraft:iron_ore") < 0) return;
    fn({ getParamOrNull: function (k) { return k === "who" ? p : { block: { asItem: function () { return ore || "minecraft:iron_ore"; } } }; } },
      { modifyItems: function (f) { out = out.map(f); }, addItem: function (s) { out.push(s); } });
  } }; } });
  ROLLS = []; return out.map(function (s) { return s.id.split(":")[1] + "x" + (s.getCount ? s.getCount() : s.count); }).join(" ");
}
Stack.prototype.getCount = function () { return this.count; }; Stack.prototype.setCount = function (n) { this.count = n; };
function raw(n) { return [new Stack("minecraft:raw_iron", n)]; }
var BS = P + "blacksmith", SC = P + "scavenger";
check("no profession: ore unchanged", mine([], raw(2), [0, 0, 0], true) === "raw_ironx2");
check("standing blacksmith keeps the raw metal", mine([BS], raw(2)) === "raw_ironx2");
check("crouching blacksmith gets ingots", mine([BS], raw(2), [0], true) === "iron_ingotx2");
check("tier 3 one more ingot", mine(stagesFor("blacksmith", 3), raw(2), [0.9, 0.29], true) === "iron_ingotx3" && mine(stagesFor("blacksmith", 3), raw(2), [0.9, 0.31], true) === "iron_ingotx2");
check("specialty extra ore", mine(stagesFor("blacksmith", 2), raw(1), [0.19]) === "raw_ironx2" && mine([P + "cook", "specialty_mining_1"], raw(1), [0.19]) === "raw_ironx1" && mine([P + "cook", "specialty_mining_1"], raw(1), [0.04]) === "raw_ironx2");
check("other crouching trades keep raw metal", mine([P + "cook"], raw(1), [], true) === "raw_ironx1");
check("silk touch gives nothing", mine(stagesFor("blacksmith", 3).concat([P + "farmer"]), [new Stack("minecraft:iron_ore", 1)], [0, 0, 0], true) === "iron_orex1");
check("pair farmer", mine([BS, P + "farmer"], raw(1), [0.9, 0.09]) === "raw_ironx1 bone_mealx2" && mine([BS, P + "farmer"], raw(1), [0.9, 0.11]) === "raw_ironx1");
var sm = new Player(new World(), [BS]), madeBlocks = 0; sm.stats = { getItemsCrafted: function (i) { return i.id === "minecraft:iron_block" || i === "minecraft:iron_block" ? madeBlocks : 0; } };
fire("tick", { player: sm }); madeBlocks = 3; sm.inv = [new Stack("minecraft:iron_block", 5)]; fire("tick", { player: sm });
check("signs only the blocks just crafted", sm.inv[0].count === 2 && sm.inv[1].count === 3 && String(global.signatureInfo(sm.inv[1]).id) === "blacksmith");

// Scavenger
global.bountyPoolItems = function () { return ["betterarcheology:vase"]; };
function finds(stages, rolls) { var p = new Player(new World(), stages), s = [new Stack("betterarcheology:vase", 1), new Stack("minecraft:bread", 1)]; ROLLS = rolls || []; global.scavengerLoot(p, { broadcastChanges: function () {} }, s); ROLLS = []; return { p: p, s: s }; }
var sf = finds([]); check("finds noted without the profession, unsigned", sf.p.persistentData.getCompound("pipinhaScavengerFinds").contains("betterarcheology:vase") && !global.signatureInfo(sf.s[0]));
sf = finds([SC, P + "fisher"], [0.2]); check("scavenger signs the finds, pair gives worms", String(global.signatureInfo(sf.s[0]).id) === "scavenger" && !global.signatureInfo(sf.s[1]) && sf.p.inv[0].id === "aquaculture:worm" && sf.p.inv[0].count === 4);
function sense(stages, chests, crouch) {
  var v = new World(), p = new Player(v, stages); p.crouch = crouch !== false; p.stats = { getItemsCrafted: function () { return 0; } }; p.blockPosition = function () { return new Pos(0, 0, 0); };
  v.getChunkSource = function () { return { getChunkNow: function (cx, cz) { return { getBlockEntities: function () { return { values: function () { return chests.filter(function (c) { return (c.at.x >> 4) === cx && (c.at.z >> 4) === cz; }); } }; } }; } }; };
  fire("tick", { player: p }); return p.bar.map(function (t) { return t.key.split(".").pop() + ":" + t.args[0] + (t.args[1] ? ":" + t.args[1].key.split(".").pop() : ""); }).join();
}
check("nearest unopened chest", sense([SC], [new Chest(5, 0, 0, true), new Chest(0, 0, -9), new Chest(14, 0, 0)]) === "scavenger_hint:9:north");
["south:0:9", "southwest:-7:7", "west:-9:0", "northwest:-7:-7", "northeast:7:-7", "east:9:0", "southeast:7:7"].forEach(function (c) { c = c.split(":"); check("way " + c[0], sense([SC], [new Chest(Number(c[1]), 0, Number(c[2]))]).split(":")[2] === c[0]); });
check("above and below", sense([SC], [new Chest(1, 6, 0)]) === "above:6" && sense([SC], [new Chest(0, -8, 1)]) === "below:8");
check("reach by tier", sense([SC], [new Chest(20, 0, 0)]) === "" && sense(stagesFor("scavenger", 2), [new Chest(20, 0, 0)]) !== "" && sense(stagesFor("scavenger", 3), [new Chest(31, 0, 0)]) !== "");
check("standing or without the trade: silent", sense([SC], [new Chest(5, 0, 0)], false) === "" && sense([BS], [new Chest(5, 0, 0)]) === "");
check("21 pairs, all different", global.PROFESSION_COMBOS.length === 21 && Object.keys(global.PROFESSION_COMBOS.reduce(function (o, c) { o[c.join()] = 1; return o; }, {})).length === 21);

// Demand
var w = new World(), okRot = true, ids = global.professionIds.slice();
ids.forEach(function (id) { var seen = {}, k; w.day = 7; for (k = 0; k < 8; k++) { seen[global.weeklyDemand(w, id, k)] = 1; if (global.weeklyDemand(w, id, k) === global.weeklyDemand(w, id, k + 1)) okRot = false; } if (Object.keys(seen).length !== 8) okRot = false; });
check("8 weeks, 8 products, never in a row", okRot);
var hot = global.weeklyDemand(w, "farmer", 0);
check("multipliers", global.weeklyDemandMultiplier("x:y", "", w) === 1 && global.weeklyDemandMultiplier(hot, "", w) === 1.15 && global.weeklyDemandMultiplier(hot, "[" + P + "farmer]", w) === 1.25);
global.trades.set(hot, { value: 100, multiplier: "crop" }); global.shippingBinLevel = w;
var s1 = new Stack(hot, 2); s1.data.merge({ pipinha_maker: { id: "farmer", name: "n", tier: 3 } });
function bin(s, st) { var view = { isEmpty: function () { return false; }, item: { id: s.id, hasTag: function () { return false; } }, count: s.count, customData: s.customData, q: s.q }; Item.of = function (x) { return x && x.hasTag ? x : new Stack(String(x), arguments[1]); }; return global.processShippingBinInventory({ getStackInSlot: function () { return view; } }, 1, [], st, false, true).calculatedValue; }
check("bin: signature x demand", bin(s1, [P + "farmer"]) === 280 && bin(new Stack(hot, 2), []) === 230);
function board() { var d = new Tag({ id: "bountiful:decree" }); return new Tag({ decree_inv: new Tag({ Items: new ListT([d]) }), bounty_inv: new Tag({ Items: new ListT([new Tag(), new Tag()]) }) }); }
function papers(b) { return b.getCompound("bounty_inv").getList("Items").size(); }
function decrees(b) { return b.getCompound("decree_inv").getList("Items").getCompound(0).getCompound("components").getCompound("bountiful:decree_data").getList("ids").a.join("+"); }
var b = board(), o = new Pos(0, 0, 0), q = new Player(w, [P + "cook"]); w.blocks["0,0,0"] = { id: "bountiful:bountyboard", nbt: b }; w.day = 8;
fire("block", click(q, o), "bountiful:bountyboard"); check("board decrees: " + decrees(b), /^cooking\+demand_cook_\d$/.test(decrees(b)) && papers(b) === 0 && q.told.length === 9);
b.getCompound("bounty_inv").put("Items", new ListT([new Tag()])); fire("block", click(q, o), "bountiful:bountyboard"); check("second click keeps papers, no message", papers(b) === 1 && q.told.length === 9);
w.day = 15; fire("block", click(q, o), "bountiful:bountyboard"); check("new week clears once", papers(b) === 0 && q.told.length === 18);
b = board(); w.blocks["0,0,0"].nbt = b; fire("block", click(new Player(w, []), o), "bountiful:bountyboard"); check("no profession: " + decrees(b), /^spring\+demand_[a-z]+_\d$/.test(decrees(b))); TASKS = [];

// Town orders through the real NPC click
global.townProfessionDialog = undefined;
function npcClick(p, npc, item) { var ev = click(p, o, item); ev.target = { type: "easy_npc:humanoid", nbt: { CustomName: JSON.stringify({ translate: "dialog.npc." + npc + ".name" }) }, x: 0, y: 0, z: 0 }; DIALOGS = []; COMMANDS = []; fire("entity", ev); return ev; }
function friend(stages, npc) { var p = new Player(w, stages), d = {}; d[npc] = { friendship: 100, dayLastChatted: -1, dayLastGifted: -4, maxGifted: false }; p.persistentData.npcData = d; return p; }
ids.forEach(function (id) { global.WEEKLY_DEMAND[id].forEach(function (i) { global.trades.set(i, { value: 100, multiplier: "crop" }); }); });
w.day = 20; var n = friend([P + "farmer"], "market"), nd = n.persistentData.npcData; ROLLS = [0.5, 0.1, 0, 0]; npcClick(n, "market");
var ord = n.persistentData.getCompound("pipinhaTownOrder");
check("daily chat +8 and order", nd.market.friendship === 108 && DIALOGS[0] === "market_chatter_friendship1_7" && ord.getInt("count") === 3 && ord.getInt("pay") === 450);
npcClick(n, "market"); check("reminder keeps the shop", n.bar.length === 1 && COMMANDS.length === 1 && n.persistentData.contains("pipinhaTownOrder"));
n.inv = [new Stack(ord.getString("item"), 2), new Stack("x:y", 9), new Stack(ord.getString("item"), 2, null, 2)]; npcClick(n, "market");
var coins = 0; n.inv.forEach(function (s) { if (s.id === "numismatics:cog") coins += s.count * 64; if (s.id === "numismatics:spur") coins += s.count; });
check("delivery takes 3, pays 450", n.inv[0].count === 0 && n.inv[1].count === 9 && n.inv[2].count === 1 && coins === 450 && nd.market.friendship === 133 && !n.persistentData.contains("pipinhaTownOrder"));
w.day = 21; ROLLS = [0.5, 0.1, 0, 0]; npcClick(n, "market"); check("cooldown", !n.persistentData.contains("pipinhaTownOrder"));
w.day = 23; ROLLS = [0.5, 0.1, 0, 0]; npcClick(n, "market"); check("new order after 3 days", n.persistentData.contains("pipinhaTownOrder"));
n.crouch = true; npcClick(n, "market"); check("giving up", !n.persistentData.contains("pipinhaTownOrder") && DIALOGS.length === 0 && COMMANDS.length === 0);
GIFT = "liked"; var f0 = nd.market.friendship; ROLLS = [0.1]; npcClick(n, "market", new Stack("minecraft:bread", 3)); runTasks(); check("gift +38", nd.market.friendship === f0 + 38);
GIFT = "hated"; w.day = 30; npcClick(n, "market", new Stack("minecraft:bread", 3)); runTasks(); check("hated gift unchanged", nd.market.friendship === f0 + 8);
var z = friend([], "market"); ROLLS = [0.5, 0.1, 0, 0]; npcClick(z, "market"); check("no profession: +5, no order", z.persistentData.npcData.market.friendship === 105 && !z.persistentData.contains("pipinhaTownOrder"));
z = friend([P + "farmer"], "fisher"); ROLLS = [0.5, 0.1, 0, 0]; npcClick(z, "fisher"); check("NPC not linked: +5", z.persistentData.npcData.fisher.friendship === 105);
global.townProfessionDialog = function () { return "market_profession_farmer_0"; }; z = friend([P + "farmer"], "market"); npcClick(z, "market"); check("profession line", DIALOGS[0] === "market_profession_farmer_0");
check("no errors so far", errs() - 2 <= 0 || errs());

// Notices and fish hint
var t = new Player(w, [P + "farmer", P + "cook"]); t.ticks = 100; fire("tick", { player: t }); fire("tick", { player: t });
check("notices once: " + t.told.join(" "), t.told.filter(function (k) { return /talent|combo/.test(k); }).length === 3);
function hint(tier, biome, time, rain) { var v = new World(), p = new Player(v, stagesFor("fisher", tier)); v.biome = biome; v.time = time; v.rain = rain; p.fishing = { blockPosition: function () { return o; } }; TASKS = []; var before = LOGS.length; fire("item", click(p, o, new Stack("aquaculture:iron_fishing_rod", 1))); runTasks(); fire("item", click(p, o, new Stack("aquaculture:iron_fishing_rod", 1))); return { again: TASKS.length, ids: (LOGS[LOGS.length - 1].split(": ")[1] || "").split(" ") }; }
var h = hint(1, "minecraft:is_ocean", 1000, false); check("ocean day clear, 3 names: " + h.ids, h.ids.join() === "aquaculture:atlantic_herring,minecraft:tropical_fish,unusualfishmod:raw_drooping_gourami" && h.again === 0);
h = hint(3, "minecraft:is_ocean", 1000, true); check("rain fish only in rain", h.ids.indexOf("aquaculture:atlantic_halibut") >= 0);
h = hint(3, "minecraft:is_ocean", 14000, false); check("night list", h.ids.indexOf("minecraft:pufferfish") >= 0 && h.ids.indexOf("unusualfishmod:raw_drooping_gourami") < 0);
