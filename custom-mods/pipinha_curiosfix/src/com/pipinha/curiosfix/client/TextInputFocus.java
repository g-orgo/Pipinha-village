package com.pipinha.curiosfix.client;

import java.lang.ref.WeakReference;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Tells whether the player is typing in a text field, whatever screen or mod draws it (vanilla, EMI,
 * storage terminals). Fields report themselves while drawn, because many mods never register theirs
 * as the focused child of the screen.
 */
public final class TextInputFocus {
    /** A field not drawn for this long belongs to a closed screen. Generous, so low frame rates still count. */
    private static final long STALE_MS = 1500;

    private static WeakReference<AbstractWidget> field = new WeakReference<>(null);
    private static BooleanSupplier typing = () -> false;
    private static long drawnAt;

    private TextInputFocus() {
    }

    /** Called on every draw of a field that accepts typing right now. */
    public static void onDraw(AbstractWidget widget, BooleanSupplier stillTyping) {
        if (field.get() != widget) {
            field = new WeakReference<>(widget);
            typing = stillTyping;
        }
        drawnAt = Util.getMillis();
    }

    public static boolean isTyping() {
        return field.get() != null && Util.getMillis() - drawnAt < STALE_MS && typing.getAsBoolean();
    }
}
