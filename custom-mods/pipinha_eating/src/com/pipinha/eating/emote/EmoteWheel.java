package com.pipinha.eating.emote;

import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import punchymoves.client.emote.EmoteKeybindManager;

/** Key state of the Punchy! Moves emote menu, used here as a wheel: hold the key, release it to pick. */
public final class EmoteWheel {

    public static final Logger LOGGER = LogUtils.getLogger();
    private static final String MENU_KEY = "key.punchy_moves.emote_menu";
    private static final String EMOTE_KEY = "key.punchy_moves.emote.";
    /** Emotes on each page of the Punchy! Moves menu. */
    private static final int PAGE_SIZE = 4;

    /** From the opening until the key goes up, even if the wheel was left before that. */
    private static boolean held;

    private EmoteWheel() {
    }

    public static void opened() {
        held = true;
    }

    /** The key that opens the menu, or null before Punchy! Moves registers it. */
    public static KeyMapping key() {
        return EmoteKeybindManager.shortcuts().stream().map(EmoteKeybindManager.Shortcut::mapping)
                .filter(mapping -> mapping.getName().equals(MENU_KEY)).findFirst().orElse(null);
    }

    public static int pages() {
        long emotes = EmoteKeybindManager.shortcuts().stream()
                .filter(shortcut -> shortcut.mapping().getName().startsWith(EMOTE_KEY)).count();
        return Math.max(1, (int) (emotes + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    public static boolean isKey(int key, int scan) {
        KeyMapping mapping = key();
        return mapping != null && mapping.matches(key, scan);
    }

    /**
     * True for the repeats of the held key. Punchy! Moves would close the menu with them, and once the
     * wheel is left they would reach whatever else shares the key (the wireless terminal, for one).
     */
    public static boolean swallows(int key, int scan, int action) {
        if (!held || !isKey(key, scan)) {
            return false;
        }
        if (action != GLFW.GLFW_REPEAT) {
            held = false;
        }
        return action == GLFW.GLFW_REPEAT;
    }
}
