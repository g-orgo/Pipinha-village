package com.pipinha.society.morning;

import com.pipinha.society.morning.client.MorningReportHud;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record MorningReportPayload(Component earnings, Component season, Component tip) implements CustomPacketPayload {

    public static final Type<MorningReportPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("society", "morning_report"));
    private static final StreamCodec<RegistryFriendlyByteBuf, MorningReportPayload> CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, MorningReportPayload::earnings,
            ComponentSerialization.TRUSTED_STREAM_CODEC, MorningReportPayload::season,
            ComponentSerialization.TRUSTED_STREAM_CODEC, MorningReportPayload::tip,
            MorningReportPayload::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC,
                (payload, context) -> context.enqueueWork(() -> MorningReportHud.show(payload)));
    }

    /** Sales during the day come without a tip. */
    public boolean hasTip() {
        return !tip.getString().isEmpty();
    }

    @Override
    public Type<MorningReportPayload> type() {
        return TYPE;
    }
}
