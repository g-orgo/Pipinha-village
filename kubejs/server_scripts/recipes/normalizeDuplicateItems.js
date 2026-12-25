// priority: -100
// Duplicate items across mods are normalized so any recipe that asked for one of them
// accepts any other from the same group (example: society:blueberry <-> hearthandharvest:blueberries).
//
// Each group also has the tag sunlit:compat/<group> (kubejs/data/sunlit/tags/items/compat/),
// and its members are added to the forge/c/farmersdelight tags those items already used.
// This script only handles recipes that hardcode one of the ids: the input is swapped for the tag.
// The first id of a group is the canonical one (startup_scripts/globalCanonicalItems.js):
// Kaleidoscope first, then Farmer's Delight, then society:, then the addons of both, then the rest.
// Every food and drink group converts; seed and flower groups stay tag-only.
// Recipe outputs of a duplicate are swapped for the canonical item, and recipes without a
// KubeJS schema get the same swap by rewriting their JSON.
// Runs with the lowest priority so recipes registered by other scripts are covered too.

const SUNLIT_DUPLICATE_GROUPS = {
  "ancient_fruit": ["society:ancient_fruit", "quark:ancient_fruit"],
  "apple_cider": ["farmersdelight:apple_cider", "vinery:apple_cider", "culturaldelights:apple_cider"],
  "apple_jam": ["bakery:apple_jam", "hearthandharvest:apple_jam"],
  "apple_juice": ["legendarysurvivaloverhaul:apple_juice", "vinery:apple_juice"],
  "apple_pie": ["farmersdelight:apple_pie", "bakery:apple_pie"],
  "apple_pie_slice": ["farmersdelight:apple_pie_slice", "bakery:apple_pie_slice"],
  "avocado": ["culturaldelights:avocado", "pamhc2trees:avocadoitem"],
  "bacon": ["farmersdelight:bacon", "farm_and_charm:bacon"],
  "beer": ["brewinandchewin:beer", "culturaldelights:beer", "hearthandharvest:beer"],
  "black_tea": ["farmersrespite:black_tea", "youkaishomecoming:black_tea"],
  "black_tea_leaves": ["farmersrespite:black_tea_leaves", "youkaishomecoming:black_tea_leaves"],
  "bloody_mary": ["kaleidoscope_tavern:bloody_mary", "brewinandchewin:bloody_mary", "culturaldelights:bloody_mary"],
  "blueberry": ["society:blueberry", "hearthandharvest:blueberries", "biomeswevegone:blueberries"],
  "blueberry_pie": ["hearthandharvest:blueberry_pie", "biomeswevegone:blueberry_pie"],
  "borscht": ["kaleidoscope_cookery:borscht", "youkaishomecoming:borscht"],
  "brandy": ["kaleidoscope_tavern:brandy", "culturaldelights:brandy"],
  "bread": ["minecraft:bread", "bakery:bread"],
  "butter": ["farm_and_charm:butter", "youkaishomecoming:butter", "culturaldelights:butter", "hearthandharvest:butter"],
  "candy_cane": ["snowyspirit:candy_cane", "windswept:candy_cane"],
  "candy_corn": ["hauntedharvest:candy_corn", "hearthandharvest:candy_corn"],
  "carrot_cake": ["veggiesdelight:carrot_cake", "hearthandharvest:carrot_cake"],
  "carrot_cake_slice": ["veggiesdelight:carrot_cake_slice", "hearthandharvest:carrot_cake_slice"],
  "carrot_juice": ["veggiesdelight:carrot_juice", "legendarysurvivaloverhaul:carrot_juice"],
  "champagne": ["kaleidoscope_tavern:champagne", "youkaishomecoming:champagne"],
  "cheese_pizza": ["vintagedelight:cheese_pizza", "hearthandharvest:cheese_pizza"],
  "cheese_pizza_slice": ["vintagedelight:cheese_pizza_slice", "hearthandharvest:cheese_pizza_slice"],
  "cheese_sandwich": ["meadow:cheese_sandwich", "refurbished_furniture:cheese_sandwich"],
  "cheese_slice": ["vintagedelight:cheese_slice", "meadow:cheese_slice", "hearthandharvest:cheese_slice"],
  "cherry": ["vinery:cherry", "hearthandharvest:cherry", "pamhc2trees:cherryitem"],
  "cherry_wine": ["vinery:cherry_wine", "hearthandharvest:cherry_wine"],
  "chestnut": ["pamhc2trees:chestnutitem", "windswept:chestnuts"],
  "chocolate_cake": ["bakery:chocolate_cake", "hearthandharvest:chocolate_cake"],
  "chocolate_cake_slice": ["bakery:chocolate_cake_slice"],
  "cinnamon": ["culturaldelights:cinnamon", "pamhc2trees:cinnamonitem"],
  "coconut": ["crabbersdelight:coconut", "beachparty:coconut", "pamhc2trees:coconutitem"],
  "coffee": ["farmersrespite:coffee", "herbalbrews:coffee"],
  "coffee_beans": ["farmersrespite:coffee_beans", "youkaishomecoming:coffee_beans", "herbalbrews:coffee_beans"],
  "coffee_berries": ["farmersrespite:coffee_berries", "youkaishomecoming:coffee_berries"],
  "cooked_bacon": ["farmersdelight:cooked_bacon", "farm_and_charm:cooked_bacon"],
  "cooked_rice": ["kaleidoscope_cookery:cooked_rice", "farmersdelight:cooked_rice"],
  "cooked_sausage": ["culturaldelights:cooked_sausage", "hearthandharvest:cooked_sausage"],
  "cooking_oil": ["kaleidoscope_cookery:oil", "hearthandharvest:cooking_oil"],
  "corn": ["culturaldelights:corn_cob", "farm_and_charm:corn", "hauntedharvest:corn", "hearthandharvest:corn"],
  "corn_kernels": ["culturaldelights:corn_kernels", "farm_and_charm:kernels", "hearthandharvest:corn_kernels"],
  "cornbread": ["hauntedharvest:cornbread", "hearthandharvest:corn_bread"],
  "crab": ["crabbersdelight:crab", "youkaishomecoming:crab"],
  "cucumber": ["vintagedelight:cucumber", "culturaldelights:cucumber", "youkaishomecoming:cucumber"],
  "cucumber_seeds": ["vintagedelight:cucumber_seeds", "culturaldelights:cucumber_seeds", "youkaishomecoming:cucumber_seeds"],
  "dog_food": ["farm_and_charm:dog_food", "farmersdelight:dog_food"],
  "dough": ["kaleidoscope_cookery:raw_dough", "farmersdelight:wheat_dough", "create:dough", "farm_and_charm:dough", "candlelight:dough", "refurbished_furniture:dough"],
  "dragon_fruit": ["atmospheric:dragon_fruit", "pamhc2trees:dragonfruititem"],
  "dumpling": ["kaleidoscope_cookery:dumpling", "farmersdelight:dumplings", "brewery:dumplings"],
  "eggplant": ["society:eggplant", "culturaldelights:eggplant"],
  "flour": ["kaleidoscope_cookery:flour", "farm_and_charm:flour", "create:wheat_flour", "refurbished_furniture:wheat_flour", "hearthandharvest:flour"],
  "fried_egg": ["kaleidoscope_cookery:fried_egg", "farmersdelight:fried_egg", "cuisinedelight:fried_egg"],
  "fried_rice": ["farmersdelight:fried_rice", "cuisinedelight:fried_rice"],
  "ginger": ["snowyspirit:ginger", "culturaldelights:ginger"],
  "gingerbread_cookie": ["snowyspirit:gingerbread_cookie", "windswept:gingerbread_cookie"],
  "glow_berry_jam": ["bakery:glowberry_jam", "hearthandharvest:glow_berry_jam", "refurbished_furniture:glow_berry_jam"],
  "glow_squid": ["minersdelight:glow_squid", "culturaldelights:glow_squid"],
  "goat_cheese_slice": ["meadow:goat_cheese_slice", "hearthandharvest:goat_cheese_slice"],
  "grape_green": ["kaleidoscope_tavern:green_grape", "hearthandharvest:green_grapes"],
  "grape_juice_green": ["hearthandharvest:green_grape_juice"],
  "grape_juice_red": ["vinery:red_grapejuice", "youkaishomecoming:red_grape_juice", "hearthandharvest:red_grape_juice"],
  "grape_juice_white": ["vinery:white_grapejuice", "youkaishomecoming:white_grape_juice"],
  "grape_red": ["kaleidoscope_tavern:grape", "vinery:red_grape", "youkaishomecoming:red_grape", "hearthandharvest:red_grapes"],
  "grape_seeds_red": ["vinery:red_grape_seeds", "youkaishomecoming:red_grape_seeds"],
  "grape_seeds_white": ["vinery:white_grape_seeds", "youkaishomecoming:white_grape_seeds"],
  "grape_white": ["vinery:white_grape", "youkaishomecoming:white_grape"],
  "green_tea": ["farmersrespite:green_tea", "youkaishomecoming:green_tea"],
  "green_tea_leaves": ["farmersrespite:green_tea_leaves", "youkaishomecoming:green_tea_leaves"],
  "hazelnut": ["pamhc2trees:hazelnutitem", "wildernature:hazelnut"],
  "hops": ["brewery:hops", "hearthandharvest:hops"],
  "hot_dog": ["culturaldelights:hot_dog", "hearthandharvest:hot_dog"],
  "jerky": ["brewinandchewin:jerky", "hearthandharvest:jerky"],
  "kimchi": ["vintagedelight:kimchi", "brewinandchewin:kimchi"],
  "lavender": ["herbalbrews:lavender", "windswept:lavender"],
  "lemon": ["culturaldelights:lemon", "pamhc2trees:lemonitem"],
  "lettuce": ["kaleidoscope_cookery:lettuce", "farm_and_charm:lettuce"],
  "lettuce_seeds": ["kaleidoscope_cookery:lettuce_seed", "farm_and_charm:lettuce_seeds"],
  "mantou": ["kaleidoscope_cookery:mantou", "youkaishomecoming:mantou"],
  "mashed_potatoes": ["veggiesdelight:mashed_potatoes", "hearthandharvest:mashed_potatoes", "brewery:mashed_potatoes"],
  "mead": ["kaleidoscope_tavern:honey_wine", "brewinandchewin:mead", "hearthandharvest:mead", "vinery:mead", "youkaishomecoming:mead", "culturaldelights:mead"],
  "meat_pizza": ["vintagedelight:meat_pizza", "hearthandharvest:meat_pizza"],
  "meat_pizza_slice": ["vintagedelight:meat_pizza_slice", "hearthandharvest:meat_pizza_slice", "refurbished_furniture:meatlovers_pizza_slice"],
  "melon_juice": ["kaleidoscope_tavern:watermelon_juice", "farmersdelight:melon_juice", "legendarysurvivaloverhaul:melon_juice"],
  "minced_beef": ["farmersdelight:minced_beef", "farm_and_charm:minced_beef"],
  "mojito": ["kaleidoscope_tavern:mojito", "culturaldelights:mojito"],
  "mushroom_soup": ["candlelight:mushroom_soup", "youkaishomecoming:mushroom_soup"],
  "oat": ["farm_and_charm:oat", "vintagedelight:oat"],
  "oat_seeds": ["farm_and_charm:oat_seeds", "vintagedelight:oat_seeds"],
  "onion": ["farm_and_charm:onion", "farmersdelight:onion"],
  "onion_soup": ["farmersdelight:onion_soup", "farm_and_charm:onion_soup", "hearthandharvest:onion_soup"],
  "oolong_tea": ["kaleidoscope_cookery:oolong", "herbalbrews:oolong_tea", "youkaishomecoming:oolong_tea"],
  "orange": ["atmospheric:orange", "pamhc2trees:orangeitem"],
  "pancake": ["autumnity:pancake", "hearthandharvest:pancake"],
  "passion_fruit": ["atmospheric:passion_fruit", "pamhc2trees:passionfruititem"],
  "peanut": ["vintagedelight:peanut", "hearthandharvest:peanut"],
  "pickle": ["vintagedelight:pickle", "culturaldelights:pickle"],
  "pickled_beetroot": ["vintagedelight:pickled_beetroot", "hearthandharvest:pickled_beetroots"],
  "pickled_onion": ["vintagedelight:pickled_onion", "hearthandharvest:pickled_onions"],
  "pizza": ["brewinandchewin:pizza", "hearthandharvest:pizza"],
  "pizza_slice": ["brewinandchewin:pizza_slice", "hearthandharvest:pizza_slice"],
  "popcorn": ["culturaldelights:popcorn", "hauntedharvest:popcorn", "hearthandharvest:popcorn"],
  "potato_soup": ["farm_and_charm:potato_soup", "large_meals:potato_soup", "youkaishomecoming:potato_soup"],
  "pumpkin_pie_slice": ["farmersdelight:pumpkin_pie_slice"],
  "quiche": ["brewinandchewin:quiche"],
  "raisins": ["hearthandharvest:raisins", "youkaishomecoming:raisin"],
  "raw_pasta": ["farm_and_charm:raw_pasta", "farmersdelight:raw_pasta"],
  "raw_sausage": ["culturaldelights:raw_sausage", "hearthandharvest:raw_sausage"],
  "red_wine": ["vinery:red_wine", "youkaishomecoming:red_wine"],
  "rice": ["kaleidoscope_cookery:rice", "farmersdelight:rice"],
  "rice_panicle": ["kaleidoscope_cookery:rice_panicle", "farmersdelight:rice_panicle"],
  "roasted_chestnut": ["pamhc2trees:roastedchestnutitem", "windswept:roasted_chestnuts"],
  "roasted_peanut": ["vintagedelight:roasted_peanut", "hearthandharvest:roasted_peanuts"],
  "rotten_apple": ["hauntedharvest:rotten_apple", "redomesticate:rotten_apple"],
  "rotten_tomato": ["farmersdelight:rotten_tomato", "farm_and_charm:rotten_tomato"],
  "rum": ["kaleidoscope_tavern:rum", "culturaldelights:rum"],
  "salt": ["vintagedelight:salt", "hearthandharvest:salt"],
  "seafood_miso_soup": ["kaleidoscope_cookery:seafood_miso_soup", "youkaishomecoming:seafood_miso_soup"],
  "squid": ["minersdelight:squid", "culturaldelights:squid"],
  "sweet_berry_cake_slice": ["bakery:sweetberry_cake_slice", "create_central_kitchen:sweet_berry_cake_slice"],
  "sweet_berry_jam": ["brewinandchewin:sweet_berry_jam", "bakery:sweetberry_jam", "hearthandharvest:sweet_berry_jam", "refurbished_furniture:sweet_berry_jam"],
  "sweet_berry_wine": ["kaleidoscope_tavern:sweet_berry_wine", "hearthandharvest:sweet_berry_wine"],
  "syrup": ["autumnity:syrup_bottle", "hearthandharvest:syrup_bottle"],
  "tea_leaves_fresh": ["kaleidoscope_cookery:fresh_tea_leaves", "youkaishomecoming:tea_leaves"],
  "tea_seeds": ["farmersrespite:tea_seeds", "youkaishomecoming:tea_seeds", "kaleidoscope_cookery:tea_seed"],
  "tentacles": ["minersdelight:tentacles", "oceansdelight:tentacles"],
  "toast": ["bakery:toast", "refurbished_furniture:toast"],
  "tomato": ["kaleidoscope_cookery:tomato", "farmersdelight:tomato", "farm_and_charm:tomato"],
  "tomato_sauce": ["farmersdelight:tomato_sauce"],
  "tomato_seeds": ["kaleidoscope_cookery:tomato_seed", "farmersdelight:tomato_seeds", "farm_and_charm:tomato_seeds"],
  "tortilla": ["culturaldelights:tortilla", "hearthandharvest:tortilla"],
  "vinegar": ["kaleidoscope_tavern:vinegar", "culturaldelights:vinegar"],
  "vodka": ["kaleidoscope_tavern:vodka", "brewinandchewin:vodka", "culturaldelights:vodka"],
  "whiskey": ["kaleidoscope_tavern:whiskey", "culturaldelights:whiskey"],
  "wine": ["kaleidoscope_tavern:wine", "culturaldelights:wine"],
  "yellow_tea": ["farmersrespite:yellow_tea", "youkaishomecoming:yellow_tea"],
  "yellow_tea_leaves": ["farmersrespite:yellow_tea_leaves", "youkaishomecoming:yellow_tea_leaves"],
  "yucca_fruit": ["atmospheric:yucca_fruit", "biomeswevegone:yucca_fruit"]
};

const $SunlitDupUnknownRecipe = Java.loadClass("dev.latvian.mods.kubejs.recipe.schema.UnknownKubeRecipe");

// Group member -> compat tag, used by the JSON rewrite of recipes without a schema.
const SUNLIT_DUP_MEMBER_TAG = {};
Object.keys(SUNLIT_DUPLICATE_GROUPS).forEach((group) => {
  SUNLIT_DUPLICATE_GROUPS[group].forEach((item) => {
    SUNLIT_DUP_MEMBER_TAG[item] = "sunlit:compat/" + group;
  });
});
const SUNLIT_DUP_OUTPUT_KEYS = ["result", "results", "output", "outputs"];
// Load conditions name items too ("neoforge:item_exists"), but only accept an item id: never rewritten.
const SUNLIT_DUP_CONDITION_KEYS = ["neoforge:conditions", "fabric:load_conditions"];
const sunlitDupKnown = (id) => !!SUNLIT_DUP_MEMBER_TAG[id] || !!global.canonicalItems[id];

// Create reads a compound that holds only a tag as a fluid ingredient ("more fluid inputs (1) than
// supported"), so a compound with a single tag becomes the tag itself.
const sunlitUnwrapSingleTag = (node) => {
  if (node === null || typeof node !== "object" || node.type !== "neoforge:compound") return node;
  let options = node.ingredients || node.children;
  return Array.isArray(options) && options.length === 1 && options[0].tag ? options[0] : node;
};

// Rewrites a parsed recipe JSON in place: an input naming a group member becomes the compat tag,
// an output naming a duplicate becomes its canonical item. Returns true when something changed.
const sunlitRewriteDuplicates = (node, inOutput) => {
  let changed = false;
  if (node === null || typeof node !== "object") return false;
  if (Array.isArray(node)) {
    node.forEach((child, index) => {
      if (!sunlitRewriteDuplicates(child, inOutput)) return;
      node[index] = sunlitUnwrapSingleTag(child);
      changed = true;
    });
    return changed;
  }
  // Fluid stacks ({ id, amount }) share ids with the drinks but are not items: never swapped.
  if (node.amount !== undefined) return false;
  if (inOutput) {
    ["item", "id"].forEach((key) => {
      if (typeof node[key] !== "string" || !global.canonicalItems[node[key]]) return;
      node[key] = global.canonicalItems[node[key]];
      changed = true;
    });
  } else if (typeof node.item === "string" && SUNLIT_DUP_MEMBER_TAG[node.item]) {
    node.tag = SUNLIT_DUP_MEMBER_TAG[node.item];
    delete node.item;
    return true;
  }
  Object.keys(node).forEach((key) => {
    if (SUNLIT_DUP_CONDITION_KEYS.indexOf(key) >= 0) return;
    if (sunlitRewriteDuplicates(node[key], inOutput || SUNLIT_DUP_OUTPUT_KEYS.indexOf(key) >= 0)) changed = true;
  });
  return changed;
};

// Every replaceOutput/replaceInput over {} walks all ~83k recipes, and there are hundreds of them (105 s of
// the world load). The recipes are walked once instead: the ids and tags written in the JSON tell which
// operations can match, and only those run, by recipe id, in the original order.
// ops: { out, item, to }; byItem: item -> positions in ops.
const sunlitDupBuildOps = () => {
  const plan = { ops: [], byItem: {}, all: [], tagItems: {} };
  const add = (op) => {
    if (!plan.byItem[op.item]) plan.byItem[op.item] = [];
    plan.byItem[op.item].push(plan.ops.length);
    plan.all.push(plan.ops.length);
    plan.ops.push(op);
  };
  Object.keys(global.canonicalItems).forEach((dup) => {
    if (Item.exists(dup)) add({ out: true, item: dup, to: String(global.canonicalItems[dup]) });
  });
  Object.keys(SUNLIT_DUPLICATE_GROUPS).forEach((group) => {
    SUNLIT_DUPLICATE_GROUPS[group].forEach((item) => {
      // Some group members are not installed; skip them.
      if (Item.exists(item)) add({ out: false, item: item, to: "#sunlit:compat/" + group });
    });
  });
  return plan;
};

// Items with an operation that a tag contains (cached: the same tags show up in thousands of recipes).
const sunlitDupTagItems = (plan, tag) => {
  if (plan.tagItems[tag]) return plan.tagItems[tag];
  const found = [];
  Ingredient.of("#" + tag).itemIds.forEach((id) => {
    if (plan.byItem[String(id)]) found.push(String(id));
  });
  plan.tagItems[tag] = found;
  return found;
};

// Positions of the operations that can touch a recipe, in order. A replacement can make a later
// operation match (tag with more members, canonical item), so its items are followed too.
const sunlitDupOpsFor = (plan, text) => {
  const picked = {};
  const queue = [];
  const visit = (item) => {
    if (!plan.byItem[item] || picked[item]) return;
    picked[item] = true;
    queue.push(item);
  };
  const visitTag = (tag) => sunlitDupTagItems(plan, tag).forEach(visit);
  (text.match(/"[^"]+"/g) || []).forEach((quoted) => {
    const value = quoted.slice(1, -1);
    if (value.charAt(0) === "#") visitTag(value.slice(1));
    else visit(value.indexOf(":") < 0 ? "minecraft:" + value : value);
  });
  (text.match(/"tag":"[^"]+"/g) || []).forEach((quoted) => visitTag(quoted.slice(7, -1)));
  const positions = [];
  for (let i = 0; i < queue.length; i++) {
    plan.byItem[queue[i]].forEach((position) => {
      positions.push(position);
      if (plan.ops[position].out) visit(plan.ops[position].to);
      else visitTag(plan.ops[position].to.slice(1));
    });
  }
  return positions.sort((x, y) => x - y);
};

ServerEvents.recipes((event) => {
  const started = Date.now();
  const plan = sunlitDupBuildOps();
  const pending = [];
  event.forEachRecipe({}, (recipe) => {
    if (recipe instanceof $SunlitDupUnknownRecipe) return;
    // The JSON of a recipe changed by an earlier script is only written at the end, and ingredients that
    // match by mod, regex or block tag do not name their items: those try every operation.
    let text = recipe.json == null ? null : String(JsonIO.toString(recipe.json));
    let blind = text === null || recipe.changed || text.indexOf('"kubejs:') >= 0 || text.indexOf("block_tag") >= 0;
    let positions = blind ? plan.all : sunlitDupOpsFor(plan, text);
    if (positions.length > 0) pending.push({ id: String(recipe.getId()), positions: positions });
  });
  pending.forEach((entry) => {
    entry.positions.forEach((position) => {
      const op = plan.ops[position];
      if (op.out) event.replaceOutput({ id: entry.id }, op.item, op.to);
      else event.replaceInput({ id: entry.id }, op.item, op.to);
    });
  });
  console.info(`[sunlit] normalizeDuplicateItems: ${pending.length} recipes checked, ${plan.ops.length} operations, ${Date.now() - started} ms`);
  // Recipes without a KubeJS schema (Let's Do, Refurbished Furniture, Youkai...) ignore
  // replaceInput/replaceOutput, so their JSON is rewritten instead.
  let rewritten = 0;
  event.forEachRecipe({}, (recipe) => {
    if (!(recipe instanceof $SunlitDupUnknownRecipe) || recipe.json == null) return;
    let text = String(JsonIO.toString(recipe.json));
    let quoted = text.match(/"[a-z0-9_.-]+:[a-z0-9_\/.-]+"/g);
    if (!quoted || !quoted.some((q) => sunlitDupKnown(q.slice(1, -1)))) return;
    let parsed = JSON.parse(text);
    if (!sunlitRewriteDuplicates(parsed, false)) return;
    // Keg pouring without a container relies on the output's crafting remainder. Canonical drinks
    // have none, and the recipe constructor then throws and stops every world from loading.
    if (parsed.type === "brewinandchewin:keg_pouring" && !parsed.container) {
      parsed.container = { count: 1, id: "minecraft:glass_bottle" };
    }
    recipe.json = JsonIO.parseRaw(JSON.stringify(parsed));
    recipe.changed = true;
    rewritten++;
  });
  console.info(`[sunlit] normalizeDuplicateItems: ${rewritten} JSON recipes rewritten`);
});
