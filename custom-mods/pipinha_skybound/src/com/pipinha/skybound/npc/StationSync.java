package com.pipinha.skybound.npc;

import com.pipinha.skybound.PipinhaSkybound;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Keeps the station of each NPC as a synced attachment. Absent while the NPC is not standing at a block. */
public final class StationSync {
    private static final Station.Motion[] MOTIONS = Station.Motion.values();
    private static final StreamCodec<ByteBuf, Station> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(id -> MOTIONS[Mth.clamp(id, 0, MOTIONS.length - 1)], Station.Motion::ordinal),
            Station::motion,
            ByteBufCodecs.FLOAT, Station::halfWidth,
            ByteBufCodecs.FLOAT, Station::height,
            ByteBufCodecs.FLOAT, Station::forward,
            Station::new);

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, PipinhaSkybound.ID);
    // Never saved: the goals set it again after the world loads.
    private static final Supplier<AttachmentType<Station>> TYPE = ATTACHMENTS.register("npc_station",
            () -> AttachmentType.builder(() -> new Station(Station.Motion.WATCH, 0.0F, 0.0F, 0.0F))
                    .sync(STREAM_CODEC).build());

    private StationSync() {
    }

    static void init(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }

    @Nullable
    public static Station of(PathfinderMob mob) {
        return mob.getExistingDataOrNull(TYPE);
    }

    /** Sent to the clients only when it changes. */
    static void set(PathfinderMob mob, @Nullable Station station) {
        if (Objects.equals(of(mob), station)) {
            return;
        }
        if (station == null) {
            mob.removeData(TYPE);
        } else {
            mob.setData(TYPE, station);
        }
    }
}
