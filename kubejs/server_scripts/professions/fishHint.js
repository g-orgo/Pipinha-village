console.info("[SOCIETY] fishHint.js loaded");

// Fisher talent: casting the rod shows which fish can bite here now, from the
// same lists and rules as loot/seasonfish.js (season, water, weather, time).
// Other dimensions have their own tables and show nothing.
const FISH_HINT_NAMES = [3, 6, 10];
const FISH_HINT_TICKS = 200;
const FISH_HINT_WATERS = [
  ["Ocean", ["minecraft:is_ocean", "minecraft:is_beach"]],
  ["River", ["minecraft:is_river"]],
];
const $HintTagKey = Java.loadClass("net.minecraft.tags.TagKey");
const $HintRegistries = Java.loadClass("net.minecraft.core.registries.Registries");
const $HintLocation = Java.loadClass("net.minecraft.resources.ResourceLocation");
const fishHintLast = {};

const fishHintList = (level, pos) => {
  let biome = level.getBiome(pos);
  let water = FISH_HINT_WATERS.find((entry) => entry[1].some((tag) =>
    biome["is(net.minecraft.tags.TagKey)"]($HintTagKey.create($HintRegistries.BIOME, $HintLocation.parse(tag)))));
  let night = Number(level.getDayTime()) % 24000 >= 13000;
  let rain = level.isRaining();
  let seen = {};
  return (global[`${global.getSeasonFromLevel(level)}${water ? water[0] : "Fresh"}`] || [])
    .filter((fish) => !!fish.night === night && (rain ? !fish.requiresClear : !fish.requiresRain))
    .sort((a, b) => b.weight - a.weight)
    .map((fish) => String(fish.fish))
    .filter((id) => {
      if (seen[id]) return false;
      seen[id] = true;
      return true;
    });
};

ItemEvents.rightClicked((e) => {
  let { player, server } = e;
  if (!player || player.isFake() || !e.item.hasTag("c:tools/fishing_rod")) return;
  let tier = global.talentTier(player, "fisher");
  let key = String(player.uuid);
  let now = global.playerTicks(player);
  if (tier === 0 || (fishHintLast[key] !== undefined && now >= fishHintLast[key] && now - fishHintLast[key] < FISH_HINT_TICKS)) return;
  server.scheduleInTicks(20, () => {
    let names, text;
    try {
      if (!player.fishing || String(player.level.dimension) !== "minecraft:overworld") return;
      fishHintLast[key] = now;
      names = fishHintList(player.level, player.fishing.blockPosition()).slice(0, FISH_HINT_NAMES[tier - 1]);
      if (names.length === 0) return;
      text = Text.empty();
      names.forEach((id, index) => {
        if (index > 0) text.append(", ");
        text.append(Item.of(id).getHoverName());
      });
      player.setStatusMessage(Text.translatable("society.profession.fish_hint", text).aqua());
      console.info(`[professions] fish hint for ${player.username}: ${names.join(" ")}`);
    } catch (err) {
      console.error(`[professions] fish hint failed: ${err}`);
    }
  });
});
