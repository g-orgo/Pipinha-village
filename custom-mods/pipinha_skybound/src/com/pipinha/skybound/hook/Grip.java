package com.pipinha.skybound.hook;

import com.alrex.parcool.api.action.ParCoolActionEvent;
import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.handlers.hook.def.IServerPlayerHookHandler;
import com.pipinha.skybound.hook.client.RopeGrip;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/** A player holds one thing at a time: a rope, a hook or, with free hands, the walls and ledges of ParCool. */
public final class Grip {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Covers the chain of every hook, so the ones on their way back are found too. */
    private static final double HOOK_SEARCH = 128.0;

    private Grip() {
    }

    /** The server does not know who is on a rope, but ParCool starts its moves on the player's own client. */
    private static boolean isBusy(Player player) {
        return Hanging.isHanging(player) || player.level().isClientSide() && RopeGrip.isRiding(player);
    }

    /** Runs before the player leaves the old place, on every real teleport. */
    public static void onTeleport(ServerPlayer player) {
        // Also called while the player is still being placed in the world.
        if (player.connection == null) {
            return;
        }
        if (player.connection.hasChannel(RopeReleasePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, RopeReleasePayload.INSTANCE);
        }
        IServerPlayerHookHandler.fromPlayer(player).ifPresent(handler -> {
            if (!handler.getHooks().isEmpty()) {
                LOGGER.info("[grip] teleport released {} hook(s)", handler.getHooks().size());
                handler.removeAllHooks();
                handler.removeAllClientHooks();
            }
        });
        // Reeling in would drag the hook across the world after its owner.
        for (HookEntity hook : player.serverLevel().getEntitiesOfClass(HookEntity.class,
                player.getBoundingBox().inflate(HOOK_SEARCH), hook -> hook.getOwner() == player)) {
            hook.discard();
        }
    }

    /** Apart from the rest because ParCool is optional. */
    public static final class NoParkour {
        private NoParkour() {
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onTryToStart(ParCoolActionEvent.TryToStart event) {
            if (isBusy(event.getPlayer())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onTryToContinue(ParCoolActionEvent.TryToContinue event) {
            if (isBusy(event.getPlayer())) {
                event.setCanceled(true);
            }
        }
    }
}
