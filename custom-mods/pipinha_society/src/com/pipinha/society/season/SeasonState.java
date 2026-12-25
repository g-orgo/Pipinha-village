package com.pipinha.society.season;

/**
 * Only the flag read by the Holder mixin, which runs on every tag check. Kept apart so that check never loads Serene
 * Seasons classes while the game is still starting.
 */
public final class SeasonState {

    public static volatile boolean tropicalRegion;

    private SeasonState() {
    }
}
