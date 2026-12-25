package com.pipinha.society.season;

/** Climates the player can pick. The weights are clear, rain and storm mornings in the rainy season. */
public enum SeasonRegion {
    TEMPERATE("temperate", false, 0, 0, 0),
    LATIN_AMERICA("latin_america", true, 3, 5, 2),
    SOUTH_ASIA("south_asia", true, 1, 5, 4),
    AFRICA("africa", true, 5, 4, 1);

    public final String id;
    public final boolean tropical;
    public final int clear;
    public final int rain;
    public final int storm;

    SeasonRegion(String id, boolean tropical, int clear, int rain, int storm) {
        this.id = id;
        this.tropical = tropical;
        this.clear = clear;
        this.rain = rain;
        this.storm = storm;
    }

    public int maxDays() {
        return tropical ? SeasonMath.MAX_PHASE_DAYS : 84;
    }

    public int defaultDays() {
        return tropical ? SeasonMath.MAX_PHASE_DAYS : 28;
    }

    public static SeasonRegion byId(String id) {
        for (SeasonRegion region : values()) {
            if (region.id.equals(id)) {
                return region;
            }
        }
        return TEMPERATE;
    }
}
