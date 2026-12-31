package com.pipinha.skybound.hook.client;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.handlers.hook.def.IClientPlayerHookHandler;
import com.pipinha.skybound.hook.Hanging;
import com.pipinha.skybound.hook.mixin.RopeRideDispatcherInvoker;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/** Ropes the local player is on, climbing or sliding, and the swap between a rope and a hook: the last one wins. */
public final class RopeGrip {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Climbable Ropes rides (hanging rope, plunger rope and plunger zipline), kept by RopeRideMixin. */
    private static boolean climbing;
    private static boolean wasRiding;
    private static boolean wasHanging;

    private RopeGrip() {
    }

    public static void setClimbing(boolean value) {
        climbing = value;
    }

    public static boolean isRiding(Player player) {
        return player.isLocalPlayer() && (climbing || ZiplineClientManager.ridingRope != null);
    }

    public static void release(String reason) {
        if (!climbing && ZiplineClientManager.ridingRope == null) {
            return;
        }
        LOGGER.info("[grip] rope released: {}", reason);
        if (ZiplineClientManager.ridingRope != null) {
            ZiplineClientManager.disembark();
        }
        if (climbing && ModList.get().isLoaded("climbable_ropes")) {
            RopeRideDispatcherInvoker.pipinha$leaveActiveRides();
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            // Leaving the world drops the ride without the usual goodbye.
            climbing = false;
            wasRiding = false;
            wasHanging = false;
            return;
        }
        boolean riding = isRiding(player);
        if (riding && !wasRiding) {
            // Also calls back the hooks still in the air.
            IClientPlayerHookHandler.fromPlayer(player).ifPresent(handler -> {
                if (!handler.getHooks().isEmpty()) {
                    LOGGER.info("[grip] rope grabbed, {} hook(s) released", handler.getHooks().size());
                    handler.removeAllHooks();
                }
            });
        }
        boolean hanging = Hanging.isHanging(player);
        if (riding && hanging && !wasHanging) {
            release("a hook caught");
            riding = false;
        }
        wasRiding = riding;
        wasHanging = hanging;
    }
}
