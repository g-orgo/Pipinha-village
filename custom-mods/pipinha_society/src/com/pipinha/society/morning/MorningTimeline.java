package com.pipinha.society.morning;

/** Timing of the morning report in ticks, free of Minecraft classes so it can be checked outside the game. */
public final class MorningTimeline {

    public static final int EARNINGS_TICKS = 160;
    /** The content closes in this time, and the tip opens in the same time. */
    public static final int HALF_BLINK_TICKS = 4;
    public static final int TIP_TICKS = 200;
    public static final int TOTAL_TICKS = EARNINGS_TICKS + 2 * HALF_BLINK_TICKS + TIP_TICKS;

    private MorningTimeline() {
    }

    /** Without a tip the report ends with the earnings, before the blink. */
    public static int totalTicks(boolean hasTip) {
        return hasTip ? TOTAL_TICKS : EARNINGS_TICKS;
    }

    public static boolean showsTip(float time) {
        return time >= EARNINGS_TICKS + HALF_BLINK_TICKS;
    }

    /** 0 while the earnings are up, 1 once the tip is fully open. */
    public static float blink(float time) {
        return Math.max(0F, Math.min(1F, (time - EARNINGS_TICKS) / (2F * HALF_BLINK_TICKS)));
    }

    /** Vertical scale of the content: 1, down to 0 in the middle of the blink, back to 1. */
    public static float scaleY(float time) {
        return Math.abs(1F - 2F * blink(time));
    }
}
