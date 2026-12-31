package com.pipinha.skybound.hook.client;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.client.KeyBindings;
import com.oe.rehooked.handlers.hook.def.IClientPlayerHookHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;
import tictim.paraglider.api.movement.Movement;

/**
 * While paragliding, hooks can be fired but not called back. The jump key keeps the paraglider open and
 * also releases the hooks, and holding it repeats the click. Only registered with Paraglider installed.
 */
public final class GlideHooks {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Keys held since the glide: they only count again after being let go, even if the hook ends the glide. */
    private static boolean removeAllBlocked;
    private static boolean retractBlocked;

    private GlideHooks() {
    }

    /** Before ReHooked reads its keys in the same event. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            removeAllBlocked = false;
            retractBlocked = false;
            return;
        }
        boolean gliding = Movement.get(player).state().paragliding();
        removeAllBlocked = block(player, KeyBindings.REMOVE_ALL_HOOKS_KEY, gliding, removeAllBlocked);
        retractBlocked = block(player, KeyBindings.RETRACT_HOOK_KEY, gliding, retractBlocked);
    }

    /** Drops the clicks of the key when it is blocked; returns whether it stays blocked on the next tick. */
    private static boolean block(LocalPlayer player, KeyMapping key, boolean gliding, boolean wasBlocked) {
        if (!gliding && !wasBlocked) {
            return false;
        }
        boolean down = key.isDown();
        // Released and pressed again within one tick is not told apart; the next press counts.
        boolean clicked = false;
        while (key.consumeClick()) {
            clicked = true;
        }
        if (clicked && !wasBlocked && IClientPlayerHookHandler.fromPlayer(player)
                .map(handler -> !handler.getHooks().isEmpty()).orElse(false)) {
            LOGGER.info("[glideHooks] {} ignored while paragliding", key.getName());
        }
        return down;
    }
}
