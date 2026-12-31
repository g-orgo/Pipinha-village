package com.pipinha.skybound.hook;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.utils.HandlerHelper;
import com.pipinha.skybound.PipinhaSkybound;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Logger;

/** Client to server: one W/S step while hanging on several hooks and aiming at one of them. */
public record HookMovePayload(int hookId, double amount) implements CustomPacketPayload {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static long lastLog;

    public static final Type<HookMovePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "hook_move"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HookMovePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HookMovePayload::hookId,
            ByteBufCodecs.DOUBLE, HookMovePayload::amount,
            HookMovePayload::new);

    @Override
    public Type<HookMovePayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(TYPE, STREAM_CODEC, HookMovePayload::handle);
    }

    private static void handle(HookMovePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        HandlerHelper.getHookHandler(player).ifPresent(handler -> {
            if (!(handler instanceof HookPullBias biased)) {
                return;
            }
            List<HookEntity> pulling = HookMove.pulling(handler.getHooks());
            if (pulling.size() < 2) {
                return;
            }
            HookEntity aimed = null;
            for (HookEntity hook : pulling) {
                if (hook.getId() == payload.hookId()) {
                    aimed = hook;
                    break;
                }
            }
            if (aimed == null) {
                return;
            }
            double amount = Math.max(-HookMove.MAX_STEP, Math.min(HookMove.MAX_STEP, payload.amount()));
            if (amount == 0.0) {
                return;
            }
            Vec3 previous = biased.pipinha$pullBias();
            Vec3 next = HookMove.adjust(previous, pulling, aimed, amount);
            if (next.distanceToSqr(previous) < 1e-12) {
                return;
            }
            biased.pipinha$setPullBias(next);
            long now = System.currentTimeMillis();
            if (now - lastLog >= 500L) {
                lastLog = now;
                LOGGER.info("[hookMove] server step {} aimed #{} -> offset {}", amount, aimed.getId(), next);
            }
        });
    }
}
