package com.pipinha.curiosfix.wheel;

import java.util.Set;

/** Curios slots for clothes and hats. They are worn, never used from the hand, so the wheel leaves them out. */
public final class ClothingSlots {

    private static final Set<String> IDS = Set.of("head", "body", "legs", "feet");

    private ClothingSlots() {
    }

    public static boolean contains(String slotId) {
        return IDS.contains(slotId);
    }
}
