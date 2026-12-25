package com.pipinha.curiosfix.wheel;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: send all Curios items back from the hotbar to their slots. */
public record CurioReturnPayload() implements CustomPacketPayload {

    public static final Type<CurioReturnPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix", "curio_return"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CurioReturnPayload> STREAM_CODEC =
            StreamCodec.unit(new CurioReturnPayload());

    @Override
    public Type<CurioReturnPayload> type() {
        return TYPE;
    }

    void handle(IPayloadContext context) {
        if (CurioTakePayload.canUseWheel(context.player())) {
            HandLinks.returnAll(context.player());
        }
    }
}
