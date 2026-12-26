package com.pipinha.curiosfix.client.wheel;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** What the pet wheel shows. Health and affection only inform. */
enum PetOption {
    FOLLOW("follow", 2),
    STAY("stay", 1),
    AFFECTION(null, -1),
    ATTACK("attack", -1),
    HEALTH(null, -1),
    WANDER("wander", 0),
    WHISTLE("whistle", -1);

    /** Ring order, clockwise from the top. The whistle sits at the center. */
    static final PetOption[] RING = {FOLLOW, STAY, AFFECTION, ATTACK, HEALTH, WANDER};

    /** Name of the order sent to the server, null for the ones that only inform. */
    final String action;
    /** Pet mode this option stands for (0 wander, 1 stay, 2 follow), or -1. */
    private final int mode;
    final ResourceLocation icon;

    PetOption(String action, int mode) {
        this.action = action;
        this.mode = mode;
        this.icon = action == null ? null : WheelDraw.icon(action);
    }

    boolean isButton() {
        return action != null;
    }

    boolean isCurrentMode() {
        return mode >= 0 && mode == PetWheel.mode;
    }

    Component label() {
        String key = "gui.pipinha_curiosfix.wheel.pet." + name().toLowerCase(java.util.Locale.ROOT);
        if (this == AFFECTION) {
            return Component.translatable(key, PetWheel.hearts);
        }
        return Component.translatable(key);
    }
}
