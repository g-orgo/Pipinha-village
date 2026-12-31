package com.pipinha.skybound.rope;

import dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientRopeStrand;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Mixed into {@code RopeStrandHolderBehavior}: the holder keeps up to three ropes. */
public interface MultiRopeHolder {
    int MAX_ROPES = 3;

    /** All ropes attached to this holder (owned or targeted), oldest first. */
    List<UUID> pipinha$ropeIds();

    /** Attached ropes this holder owns (winches own all their ropes; connectors may own or target). */
    List<UUID> pipinha$ownedIds();

    Map<UUID, ServerRopeStrand> pipinha$serverStrands();

    Map<UUID, ClientRopeStrand> pipinha$clientStrands();

    /** Owned strands loaded from NBT that still wait to be added to the level rope manager. */
    Set<UUID> pipinha$queuedIds();

    void pipinha$syncLegacy();

    ClientboundRopeDataPacket pipinha$makeUpdatePacket(ServerRopeStrand strand);

    void pipinha$destroyStrand(@Nullable ServerPlayer player, UUID id, @Nullable Vec3 ropeDropPos, boolean returnItem);

    /** Detaches one rope from this holder without touching the other ropes. */
    void pipinha$detachStrand(UUID id);

    /** Adds a rope owned by another holder to this holder's attached list. */
    void pipinha$addAttachedId(UUID id);

    /** Forgets every rope reference of this holder (used when a contraption moves the block). */
    void pipinha$clearState();

    /** Replaces the holder state after a move; owned strands are queued for the new level manager. */
    void pipinha$restoreState(List<UUID> ropeIds, List<UUID> ownedIds, List<ServerRopeStrand> strands);

    List<ServerRopeStrand> pipinha$ownedServerStrandList();

    List<ClientRopeStrand> pipinha$ownedClientStrandList();
}
