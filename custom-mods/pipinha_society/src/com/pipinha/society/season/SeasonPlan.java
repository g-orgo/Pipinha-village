package com.pipinha.society.season;

import sereneseasons.season.SeasonTime;

/** Region and length in days of each season (of each rainy or dry phase in a tropical region). */
public record SeasonPlan(SeasonRegion region, int days) {

    public static final int MIN_DAYS = 3;
    public static final SeasonPlan DEFAULT = of(SeasonRegion.TEMPERATE, SeasonRegion.TEMPERATE.defaultDays());

    public static SeasonPlan of(SeasonRegion region, int days) {
        return new SeasonPlan(region, Math.max(MIN_DAYS, Math.min(region.maxDays(), days)));
    }

    public static SeasonPlan of(String regionId, int days) {
        return of(SeasonRegion.byId(regionId), days);
    }

    public int subSeasonTicks() {
        return SeasonMath.subSeasonTicks(region.tropical, days, SeasonTime.ZERO.getDayDuration());
    }

    public int seasonTicks() {
        return subSeasonTicks() * 3;
    }

    public int phaseTicks() {
        return SeasonMath.phaseTicks(region.tropical, days, SeasonTime.ZERO.getDayDuration());
    }
}
