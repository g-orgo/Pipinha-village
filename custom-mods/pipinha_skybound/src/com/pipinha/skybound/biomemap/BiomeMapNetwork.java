package com.pipinha.skybound.biomemap;

import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.biomemap.client.ForecastCache;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The client does not know the seed, so the open map asks the server for the squares it shows. */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class BiomeMapNetwork {
    /** Most tiles in one request. The client asks again for what is still missing. */
    public static final int MAX_TILES = 128;

    private BiomeMapNetwork() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(Request.TYPE, Request.CODEC, (request, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ForecastQueue.request(player, request);
            }
        });
        registrar.playToClient(Reply.TYPE, Reply.CODEC, (reply, context) -> ForecastCache.accept(reply));
    }

    public static long tileKey(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    public static int tileX(long key) {
        return (int) (key >> 32);
    }

    public static int tileZ(long key) {
        return (int) key;
    }

    /** Every tile still missing on the screen, the most wanted first. It replaces the previous request. */
    public record Request(ResourceKey<Level> dimension, int step, List<Long> tiles) implements CustomPacketPayload {
        public static final Type<Request> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "biome_map_request"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION), Request::dimension,
                ByteBufCodecs.VAR_INT, Request::step,
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(MAX_TILES)), Request::tiles,
                Request::new);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    public record Reply(ResourceKey<Level> dimension, int step, long tile, List<ResourceLocation> palette,
            byte[] cells) implements CustomPacketPayload {
        public static final Type<Reply> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "biome_map_tile"));
        static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION), Reply::dimension,
                ByteBufCodecs.VAR_INT, Reply::step,
                ByteBufCodecs.VAR_LONG, Reply::tile,
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Reply::palette,
                ByteBufCodecs.byteArray(BiomeForecast.CELLS * BiomeForecast.CELLS), Reply::cells,
                Reply::new);

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }
}
