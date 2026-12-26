package com.pipinha.freelook.compat;

import com.alrex.parcool.api.action.ParCoolActionEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.xolt.freecam.Freecam;
import net.xolt.freecam.config.ModConfig;

/** Makes the Freecam camera behave like spectator mode. Only loaded when Freecam is installed. */
public final class FreecamCompat {

    private FreecamCompat() {
    }

    public static void register() {
        // Runs before Shoulder Surfing and the game read the perspective keys in this same tick.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientTickEvent.Pre.class, event -> leaveOnPerspectiveKey());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, event -> dropPendingItemKeys());
        if (ModList.get().isLoaded("parcool")) {
            ParCoolGuard.register();
        }
    }

    /** True while the keys move the free camera instead of the player. */
    public static boolean isSpectating() {
        return Freecam.isEnabled() && !Freecam.isPlayerControlEnabled();
    }

    /** True while the player left behind must not use anything; follows Freecam's "allow interact" option. */
    public static boolean blocksInteraction() {
        return isSpectating() && !ModConfig.INSTANCE.utility.allowInteract;
    }

    /**
     * The perspective keys (vanilla and Shoulder Surfing's) leave the free camera. Their clicks are used up here,
     * so the perspective from before the free camera comes back unchanged.
     */
    private static void leaveOnPerspectiveKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !Freecam.isEnabled()) {
            return;
        }
        boolean pressed = discardClicks(mc.options.keyTogglePerspective);
        if (SsCompat.isLoaded()) {
            pressed |= discardClicks(SsCompat.toggleFirstPersonKey());
        }
        if (pressed) {
            Freecam.toggle();
        }
    }

    /** Spectators cannot drop or swap items, and with the HUD hidden it would go unnoticed. */
    private static void dropPendingItemKeys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !blocksInteraction()) {
            return;
        }
        discardClicks(mc.options.keyDrop);
        discardClicks(mc.options.keySwapOffhand);
    }

    /** Empties the pending clicks of the key and tells whether there was any. */
    private static boolean discardClicks(KeyMapping key) {
        boolean clicked = false;
        while (key.consumeClick()) {
            clicked = true;
        }
        return clicked;
    }

    /** ParCool reads the movement keys directly, so the player left behind would still dodge and jump. */
    private static final class ParCoolGuard {

        static void register() {
            NeoForge.EVENT_BUS.addListener(ParCoolActionEvent.TryToStart.class, event -> {
                if (event.getPlayer() == Minecraft.getInstance().player && isSpectating()) {
                    event.setCanceled(true);
                }
            });
        }
    }
}
