package com.pipinha.skybound.shipmap;

import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.shipmap.client.ShipDrawings;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/** The drawings of the contraptions on the map: where each one is, 4 times a second, and its picture when it changes. */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class ShipMapNetwork {
    /** The entity of a part that is not one: a Sable contraption is known by its id. */
    public static final int NO_ENTITY = -1;

    private static final StreamCodec<RegistryFriendlyByteBuf, Vector3d> VECTOR = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vector3d::x, ByteBufCodecs.DOUBLE, Vector3d::y, ByteBufCodecs.DOUBLE, Vector3d::z,
            Vector3d::new);

    private ShipMapNetwork() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Places.TYPE, Places.CODEC, (places, context) -> ShipDrawings.accept(places));
        registrar.playToClient(Picture.TYPE, Picture.CODEC, (picture, context) -> ShipDrawings.accept(picture));
    }

    /**
     * One thing to draw: a contraption, or one mounted on it (a propeller).
     *
     * @param ship the map entry it belongs to
     * @param pivot the point of the contraption that is at the position, in its own coordinates
     */
    public record Part(UUID ship, UUID id, int entity, Vector3d position, Vector3d pivot, Quaternionf turn) {
        static final StreamCodec<RegistryFriendlyByteBuf, Part> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Part::ship,
                UUIDUtil.STREAM_CODEC, Part::id,
                ByteBufCodecs.VAR_INT, Part::entity,
                VECTOR, Part::position,
                VECTOR, Part::pivot,
                ByteBufCodecs.QUATERNIONF, Part::turn,
                Part::new);
    }

    /** Everything the player sees on the map. What is not in the list is gone, with its pictures. */
    public record Places(List<Part> parts) implements CustomPacketPayload {
        public static final Type<Places> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "ship_map_places"));
        static final StreamCodec<RegistryFriendlyByteBuf, Places> CODEC =
                Part.CODEC.apply(ByteBufCodecs.list()).map(Places::new, Places::parts);

        @Override
        public Type<Places> type() {
            return TYPE;
        }
    }

    public record Picture(UUID part, ShipPicture picture) implements CustomPacketPayload {
        public static final Type<Picture> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "ship_map_picture"));
        static final StreamCodec<RegistryFriendlyByteBuf, Picture> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Picture::part, ShipPicture.CODEC, Picture::picture, Picture::new);

        @Override
        public Type<Picture> type() {
            return TYPE;
        }
    }
}
