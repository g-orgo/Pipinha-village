package com.pipinha.skybound.hook;

import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.hook.client.RopeGrip;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server to client: the player is about to be teleported and lets go of the rope, which only the client tracks. */
public record RopeReleasePayload() implements CustomPacketPayload {
    public static final RopeReleasePayload INSTANCE = new RopeReleasePayload();
    public static final Type<RopeReleasePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "rope_release"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RopeReleasePayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<RopeReleasePayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> RopeGrip.release("teleport"));
    }
}
