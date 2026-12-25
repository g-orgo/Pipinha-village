package com.pipinha.society.season;

/**
 * Season arithmetic, free of Minecraft classes so it can be checked outside the game.
 *
 * The four seasons always exist underneath (shops, fish and crops read them). In a tropical region one rainy or dry
 * phase covers two of them: rain = spring + summer, dry = autumn + winter.
 */
public final class SeasonMath {

    public static final int SUB_SEASONS = 12;
    /** A rainy or dry phase never lasts longer than this, in any region or biome. */
    public static final int MAX_PHASE_DAYS = 14;
    public static final int DAYS_PER_WEEK = 7;

    private SeasonMath() {
    }

    public static int subSeasonTicks(boolean tropical, int days, int dayTicks) {
        return (int) ((long) days * dayTicks / (tropical ? 6 : 3));
    }

    public static int seasonTicks(boolean tropical, int days, int dayTicks) {
        return subSeasonTicks(tropical, days, dayTicks) * 3;
    }

    public static int cycleTicks(boolean tropical, int days, int dayTicks) {
        return subSeasonTicks(tropical, days, dayTicks) * SUB_SEASONS;
    }

    /** Length of one rainy or dry phase. In four season regions it is what the tropical biomes follow. */
    public static int phaseTicks(boolean tropical, int days, int dayTicks) {
        int season = seasonTicks(tropical, days, dayTicks);
        return tropical ? season * 2 : season / ((days + MAX_PHASE_DAYS - 1) / MAX_PHASE_DAYS);
    }

    public static boolean isWet(int time, int phaseTicks) {
        return time / phaseTicks % 2 == 0;
    }

    /** Days until a season or phase of this length ends, today included: the last day answers 1. */
    public static int daysLeft(int time, int lengthTicks, int dayTicks) {
        return (lengthTicks - time % lengthTicks + dayTicks - 1) / dayTicks;
    }

    /** 0, 1 or 2: first, middle or last third of the phase. */
    public static int phaseThird(int time, int phaseTicks) {
        return (int) Math.min(2, (long) (time % phaseTicks) * 3 / phaseTicks);
    }

    /**
     * Moves a cycle time to another season length: same season, same fraction of it, and the same time of day, so the
     * calendar still turns at dawn.
     */
    public static int rescale(int time, int oldSeasonTicks, int newSeasonTicks, int dayTicks) {
        int season = time / oldSeasonTicks % 4;
        long inside = (long) (time % oldSeasonTicks) * newSeasonTicks / oldSeasonTicks;
        long start = (long) season * newSeasonTicks;
        long moved = (start + inside) / dayTicks * dayTicks + time % dayTicks;
        if (moved < start) {
            moved += dayTicks;
        } else if (moved >= start + newSeasonTicks) {
            moved -= dayTicks;
        }
        return (int) (moved % (4L * newSeasonTicks));
    }
}
