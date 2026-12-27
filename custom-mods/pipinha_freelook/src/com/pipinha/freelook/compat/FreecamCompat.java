package com.pipinha.freelook.compat;

import com.alrex.parcool.api.action.ParCoolActionEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.xolt.freecam.Freecam;
import net.xolt.freecam.config.ModBindings;
import net.xolt.freecam.config.ModConfig;

/** Makes the Freecam camera behave like spectator mode. Only loaded when Freecam is installed. */
public final class FreecamCompat {

    /** Grappling hook keys: they pull the player around, and one of them shares the jump key. */
    private static final String HOOK_CATEGORY = "key.categories.rehooked";

    /** True while the free camera itself ticks, the only reader of the player keys in that state. */
    private static boolean cameraReading;

    private FreecamCompat() {
    }

    public static void register() {
        // Runs before Shoulder Surfing and the game read the perspective keys in this same tick.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientTickEvent.Pre.class, event -> leaveOnPerspectiveKey());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, event -> dropPendingItemKeys());
        // Runs after every mod that writes the movement input (auto walk, controllers, Shoulder Surfing).
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MovementInputUpdateEvent.class, FreecamCompat::holdStill);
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

    /** Marks the tick of the free camera, when the player keys may be read. */
    public static void setCameraReading(boolean reading) {
        cameraReading = reading;
    }

    /**
     * True for the keys that command the player while they are moving the free camera. Many mods read them directly
     * instead of the player's input: Punchy! Moves plays the walk and cancels emotes, Let's Do Vinery double jumps.
     */
    public static boolean mutesKey(KeyMapping key) {
        Minecraft mc = Minecraft.getInstance();
        // The player check also keeps Freecam's classes from loading before the game is up.
        if (cameraReading || mc == null || mc.player == null || !isSpectating()) {
            return false;
        }
        Options options = mc.options;
        if (key == options.keyUp || key == options.keyDown || key == options.keyLeft || key == options.keyRight
                || key == options.keyJump || key == options.keyShift || key == options.keySprint) {
            return true;
        }
        if (key == options.keyAttack) {
            return blocksInteraction();
        }
        if (key == options.keyUse) {
            // An item already in use (food, a drawn bow) still ends when the button goes up.
            return blocksInteraction() && !mc.player.isUsingItem();
        }
        return HOOK_CATEGORY.equals(key.getCategory());
    }

    /** Clears whatever a mod put in the player's input and stops the momentum from before the free camera. */
    private static void holdStill(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player || !isSpectating()) {
            return;
        }
        // Sneaking is left alone: Freecam keeps it as it was, so nobody falls off an edge.
        Input input = event.getInput();
        input.forwardImpulse = 0F;
        input.leftImpulse = 0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        player.setSprinting(false);
        if (player.isPassenger()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        if (player.getAbilities().flying) {
            player.setDeltaMovement(Vec3.ZERO);
        } else if (player.onGround() || player.isInWater() || player.isInLava()) {
            // In the air the fall runs its course, so the player lands instead of hanging there.
            player.setDeltaMovement(0D, motion.y, 0D);
        }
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

    /** Spectators cannot drop, swap or select items, and with the HUD hidden it would go unnoticed. */
    private static void dropPendingItemKeys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !blocksInteraction()) {
            return;
        }
        discardClicks(mc.options.keyDrop);
        discardClicks(mc.options.keySwapOffhand);
        // With one of these keys held, the numbers pick a Freecam tripod.
        if (!ModBindings.KEY_TOGGLE.get().isDown() && !ModBindings.KEY_TRIPOD_RESET.get().isDown()) {
            for (KeyMapping slot : mc.options.keyHotbarSlots) {
                discardClicks(slot);
            }
        }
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
