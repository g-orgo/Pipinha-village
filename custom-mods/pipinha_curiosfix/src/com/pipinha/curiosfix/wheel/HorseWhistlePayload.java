package com.pipinha.curiosfix.wheel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: bring the player's last tamed horse to the player. */
public record HorseWhistlePayload() implements CustomPacketPayload {

    public static final Type<HorseWhistlePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "horse_whistle"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HorseWhistlePayload> STREAM_CODEC =
            StreamCodec.unit(new HorseWhistlePayload());

    @Override
    public Type<HorseWhistlePayload> type() {
        return TYPE;
    }

    void handle(IPayloadContext context) {
        if (CurioTakePayload.canUseWheel(context.player())) {
            HorseWhistle.call((net.minecraft.server.level.ServerPlayer) context.player());
        }
    }
}
