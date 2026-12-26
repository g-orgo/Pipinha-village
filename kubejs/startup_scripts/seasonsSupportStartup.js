const SeasonHelper = Java.loadClass("sereneseasons.api.season.SeasonHelper")
const Season = Java.loadClass("sereneseasons.api.season.Season")

const seasonName = (seasonObj) => {
  if (seasonObj == Season.SPRING) {
    return 'spring'
  } else if (seasonObj == Season.SUMMER) {
    return 'summer'
  } else if (seasonObj == Season.AUTUMN) {
    return 'autumn'
  } else {
    return 'winter'
  }
}

global.getSeasonFromLevel = (level) => {
  return seasonName(SeasonHelper.getSeasonState(level).getSeason())
}

// The void between the islands has no season.
global.getSeasonFromBiome = (level, pos) => {
  if (level.getBiome(pos).toString().includes("pipinha:vacuo")) return "none";
  return global.getSeasonFromLevel(level);
}

global.isLateSeason = (level) => {
  return SeasonHelper.getSeasonState(level).getSubSeason().toString().includes("LATE");
}
