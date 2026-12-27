package com.pipinha.skybound.voidfog;

import com.pipinha.skybound.PipinhaSkybound;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells the client which dimensions are floating islands: it does not know the generator of the world it is in. */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class VoidWorlds {
    private static final ResourceKey<NoiseGeneratorSettings> ISLANDS = ResourceKey.create(
            Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("pipinha", "ilhas_flutuantes"));

    /** Client side only, received at login. */
    static volatile Set<ResourceKey<Level>> known = Set.of();

    private VoidWorlds() {
    }

    /** Client side only. */
    public static boolean isIslands(ResourceKey<Level> dimension) {
        return known.contains(dimension);
    }

    public static boolean isIslands(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                && generator.stable(ISLANDS);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.connection.hasChannel(Payload.TYPE)) {
            return;
        }
        List<ResourceKey<Level>> islands = new ArrayList<>();
        for (ServerLevel level : player.server.getAllLevels()) {
            if (isIslands(level)) {
                islands.add(level.dimension());
            }
        }
        PacketDistributor.sendToPlayer(player, new Payload(islands));
    }

    record Payload(List<ResourceKey<Level>> islands) implements CustomPacketPayload {
        static final Type<Payload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "void_worlds"));
        static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION).apply(ByteBufCodecs.list()), Payload::islands,
                Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = PipinhaSkybound.ID)
    public static final class Network {
        private Network() {
        }

        @SubscribeEvent
        public static void onRegister(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToClient(Payload.TYPE, Payload.CODEC,
                    (payload, context) -> known = Set.copyOf(payload.islands()));
        }
    }
}
