package com.pipinha.skybound.hook;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.handlers.hook.def.IClientPlayerHookHandler;
import com.pipinha.skybound.SkyboundClientConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/** Client W/S input while hanging from several ReHooked hooks. */
public final class HookMoveEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static long lastLog;

    private HookMoveEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!SkyboundClientConfig.MOVE_ON_ROPE.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.screen != null || player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        // W is +1 and S is -1 (0 with both held, a menu, Freecam or another mod holding the player still).
        float forward = player.input.forwardImpulse;
        if (forward == 0.0F) {
            return;
        }
        Optional<IClientPlayerHookHandler> handler = IClientPlayerHookHandler.fromPlayer(player);
        if (handler.isEmpty() || !(handler.get() instanceof HookPullBias biased)) {
            return;
        }
        List<HookEntity> pulling = HookMove.pulling(handler.get().getHooks());
        if (pulling.size() < 2) {
            return;
        }
        HookEntity aimed = HookMove.aimed(player, pulling);
        if (aimed == null) {
            return;
        }
        double direction = Math.max(-1.0, Math.min(1.0, forward));
        double amount = direction * HookMove.SPEED;
        Vec3 previous = biased.pipinha$pullBias();
        Vec3 next = HookMove.adjust(previous, pulling, aimed, amount);
        if (next.distanceToSqr(previous) < 1e-12) {
            return;
        }
        biased.pipinha$setPullBias(next);
        PacketDistributor.sendToServer(new HookMovePayload(aimed.getId(), amount));
        long now = System.currentTimeMillis();
        if (now - lastLog >= 500L) {
            lastLog = now;
            LOGGER.info("[hookMove] client {} aimed #{} -> offset {}",
                    forward > 0.0F ? "toward (W)" : "away (S)", aimed.getId(), next);
        }
    }
}
