package com.pipinha.society.season;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.season.SeasonTime;

import java.util.Locale;

/** "Day 1 of the first week of winter". Texts in kubejs/assets/sunlit/lang. */
public final class SeasonText {

    private SeasonText() {
    }

    /** @param tropical show rain or dry; always the case in a tropical region */
    public static MutableComponent date(Level level, boolean tropical) {
        Moment moment = moment(level, tropical);
        return Component.translatable("pipinha.season.date", moment.day() % SeasonMath.DAYS_PER_WEEK + 1,
                week(moment), Component.translatable("pipinha.season.of." + moment.season()));
    }

    /** "First week, Dry season", for the HUD and the minimap. Client only: the week is resolved here to capitalize it. */
    public static MutableComponent hud(Level level, boolean tropical) {
        Moment moment = moment(level, tropical);
        String week = week(moment).getString();
        return Component.translatable("pipinha.season.hud", week.substring(0, 1).toUpperCase(Locale.ROOT) + week.substring(1),
                Component.translatable("desc.seasonhud.season." + moment.season()));
    }

    /** @param day days since the season started, from 0 */
    private record Moment(int day, String season) {
    }

    private static MutableComponent week(Moment moment) {
        return Component.translatable("pipinha.season.week." + (moment.day() / SeasonMath.DAYS_PER_WEEK + 1));
    }

    private static Moment moment(Level level, boolean tropical) {
        SeasonPlan plan = SeasonPlans.current();
        SeasonTime time = new SeasonTime(SeasonHelper.getSeasonState(level).getSeasonCycleTicks());
        int ticks = time.getSeasonCycleTicks();
        boolean phase = tropical || plan.region().tropical;
        int day = ticks % (phase ? plan.phaseTicks() : plan.seasonTicks()) / time.getDayDuration();
        String name = phase ? (SeasonPlans.isWet(ticks) ? "wet" : "dry") : time.getSeason().name().toLowerCase(Locale.ROOT);
        return new Moment(day, name);
    }

    /** "28 days until Summer!". @param tropical same meaning as in {@link #date} */
    public static MutableComponent untilNext(Level level, boolean tropical) {
        SeasonPlan plan = SeasonPlans.current();
        SeasonTime time = new SeasonTime(SeasonHelper.getSeasonState(level).getSeasonCycleTicks());
        int ticks = time.getSeasonCycleTicks();
        boolean phase = tropical || plan.region().tropical;
        int days = SeasonMath.daysLeft(ticks, phase ? plan.phaseTicks() : plan.seasonTicks(), time.getDayDuration());
        Season[] seasons = Season.values();
        String next = phase ? (SeasonPlans.isWet(ticks) ? "dry" : "wet")
                : seasons[(time.getSeason().ordinal() + 1) % seasons.length].name().toLowerCase(Locale.ROOT);
        return Component.translatable(days == 1 ? "pipinha.season.until.one" : "pipinha.season.until", days,
                Component.translatable("pipinha.season.next." + next));
    }

    public static MutableComponent region(SeasonRegion region) {
        return Component.translatable("pipinha.season.region." + region.id);
    }

    public static MutableComponent current(Level level) {
        SeasonPlan plan = SeasonPlans.current();
        return Component.translatable("pipinha.season.current", date(level, false), region(plan.region()), plan.days());
    }
}
