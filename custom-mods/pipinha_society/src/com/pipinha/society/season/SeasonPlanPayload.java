package com.pipinha.society.season;

import com.pipinha.society.season.client.ClientSeasonPlan;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells the client which plan the server follows, so its calendar and colors match. */
public record SeasonPlanPayload(String region, int days) implements CustomPacketPayload {

    public static final Type<SeasonPlanPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("society", "season_plan"));
    private static final StreamCodec<ByteBuf, SeasonPlanPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SeasonPlanPayload::region,
            ByteBufCodecs.VAR_INT, SeasonPlanPayload::days,
            SeasonPlanPayload::new);

    static SeasonPlanPayload of(SeasonPlan plan) {
        return new SeasonPlanPayload(plan.region().id, plan.days());
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientSeasonPlan.receive(SeasonPlan.of(payload.region(), payload.days()))));
    }

    @Override
    public Type<SeasonPlanPayload> type() {
        return TYPE;
    }
}
