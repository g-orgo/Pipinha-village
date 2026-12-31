package com.pipinha.skybound.rope;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.rope.RopeHolderBlock;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientRopeStrand;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachment;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachmentPoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerLevelRopeManager;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeDataPacket;
import dev.simulated_team.simulated.network.packets.rope.ClientboundRopeStoppedPacket;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Shared logic for the multi-rope holder patches. */
public final class RopeHelper {
    private RopeHelper() {
    }

    public static MultiRopeHolder multi(RopeStrandHolderBehavior behavior) {
        return (MultiRopeHolder) (Object) behavior;
    }

    public static List<ServerRopeStrand> ownedStrands(RopeStrandHolderBehavior behavior) {
        return multi(behavior).pipinha$ownedServerStrandList();
    }

    public static List<ClientRopeStrand> ownedClientStrands(RopeStrandHolderBehavior behavior) {
        return multi(behavior).pipinha$ownedClientStrandList();
    }

    public static int ropeCount(RopeStrandHolderBehavior behavior) {
        if (behavior instanceof MultiRopeHolder mh) {
            return mh.pipinha$ropeIds().size();
        }
        return behavior.isAttached() ? 1 : 0;
    }

    @Nullable
    public static RopeStrandHolderBehavior holderAt(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SmartBlockEntity smart) {
            return smart.getBehaviour(RopeStrandHolderBehavior.TYPE);
        }
        return null;
    }

    @Nullable
    public static RopeStrandHolderBehavior holderAt(Level level, ServerRopeStrand strand) {
        RopeAttachment start = strand.getAttachment(RopeAttachmentPoint.START);
        return start == null ? null : holderAt(level, start.blockAttachment());
    }

    @Nullable
    public static ServerRopeStrand serverStrand(Level level, RopeStrandHolderBehavior holder, UUID id) {
        ServerRopeStrand strand = multi(holder).pipinha$serverStrands().get(id);
        if (strand == null) {
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
            if (manager != null) {
                strand = manager.getStrand(id);
            }
        }
        return strand;
    }

    /** Highest current length / rest length among the holder's ropes; 1 when none is stretched. */
    public static double stretch(Level level, RopeStrandHolderBehavior holder) {
        double stretch = 1.0;
        for (UUID id : multi(holder).pipinha$ropeIds()) {
            ServerRopeStrand strand = serverStrand(level, holder, id);
            if (strand == null) {
                continue;
            }
            // Every segment rests at one block, except the first one.
            double restLength = strand.getPoints().size() - 2 + strand.getExtension();
            if (restLength > 0.0) {
                stretch = Math.max(stretch, strand.getCurrentExtension() / restLength);
            }
        }
        return stretch;
    }

    /** Shears only the most recently attached rope of the clicked holder. */
    public static <T extends SmartBlockEntity> ItemInteractionResult shearRope(
            RopeHolderBlock<T> block, Level level, BlockPos pos, ServerPlayer player) {
        return block.onBlockEntityUseItemOn(level, pos, be -> {
            RopeStrandHolderBehavior holder = block.getHolder(be);
            if (holder == null) {
                return ItemInteractionResult.FAIL;
            }
            List<UUID> ids = multi(holder).pipinha$ropeIds();
            if (ids.isEmpty()) {
                return ItemInteractionResult.FAIL;
            }
            UUID id = ids.get(ids.size() - 1);
            ServerRopeStrand strand = serverStrand(level, holder, id);
            if (strand == null) {
                return ItemInteractionResult.FAIL;
            }
            RopeAttachment ropeAttachment = strand.getAttachment(RopeAttachmentPoint.START);
            if (ropeAttachment == null) {
                return ItemInteractionResult.FAIL;
            }
            RopeStrandHolderBehavior owner = holderAt(level, ropeAttachment.blockAttachment());
            if (owner == null) {
                return ItemInteractionResult.FAIL;
            }
            multi(owner).pipinha$destroyStrand(player, id, pos.getCenter(), !player.hasInfiniteMaterials());
            return ItemInteractionResult.SUCCESS;
        });
    }

    /** Breaks the rope named in the client packet, not every rope on the holder. */
    public static void handleBreakPacket(UUID id, ServerPlayer player) {
        Level level = player.level();
        ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
        ServerRopeStrand strand = manager == null ? null : manager.getStrand(id);
        if (strand == null) {
            return;
        }
        RopeAttachment startAttachment = strand.getAttachment(RopeAttachmentPoint.START);
        if (startAttachment == null) {
            return;
        }
        BlockPos blockAttachment = startAttachment.blockAttachment();
        if (!level.isLoaded(blockAttachment)) {
            return;
        }
        RopeStrandHolderBehavior holder = holderAt(level, blockAttachment);
        if (holder == null) {
            return;
        }
        multi(holder).pipinha$destroyStrand(player, id, null, !player.hasInfiniteMaterials());
    }

    /** Sends one data packet per moving rope and a single stop packet once the holder rests. */
    public static void sendTrackingData(ServerLevel level) {
        ServerLevelRopeManager ropeManager = ServerLevelRopeManager.getOrCreate(level);
        if (ropeManager == null) {
            return;
        }
        java.util.IdentityHashMap<RopeStrandHolderBehavior, List<ServerRopeStrand>> byHolder =
                new java.util.IdentityHashMap<>();
        for (ServerRopeStrand strand : ropeManager.getAllStrands()) {
            if (!strand.isActive()) {
                continue;
            }
            RopeStrandHolderBehavior holder = holderAt(level, strand);
            if (holder != null) {
                byHolder.computeIfAbsent(holder, k -> new java.util.ArrayList<>()).add(strand);
            }
        }
        for (var entry : byHolder.entrySet()) {
            RopeStrandHolderBehavior holder = entry.getKey();
            List<ServerRopeStrand> strands = entry.getValue();
            boolean sentData = false;
            for (ServerRopeStrand strand : strands) {
                if (strand.needsSync()) {
                    strand.networkingStopped = false;
                    holder.getStrandPacketSink().sendPacket(new CustomPacketPayload[]{
                            multi(holder).pipinha$makeUpdatePacket(strand)});
                    strand.justSynced();
                    sentData = true;
                }
            }
            if (sentData) {
                continue;
            }
            boolean anyRunning = false;
            for (ServerRopeStrand strand : strands) {
                if (!strand.networkingStopped) {
                    anyRunning = true;
                    break;
                }
            }
            if (anyRunning) {
                for (ServerRopeStrand strand : strands) {
                    strand.networkingStopped = true;
                }
                holder.getStrandPacketSink().sendPacket(new CustomPacketPayload[]{holder.makeStopPacket()});
            }
        }
    }

    /** Moves every attached rope to the new position/sublevel when a contraption carries the block. */
    public static void afterMove(ServerLevel originLevel, ServerLevel serverLevel, BlockPos oldPos, BlockPos newPos) {
        List<ServerRopeStrand> ownedStrands = new ArrayList<>();
        List<UUID> ropeIds = new ArrayList<>();
        List<UUID> ownedIds = new ArrayList<>();
        boolean originFound = false;
        RopeStrandHolderBehavior origin = holderAt(originLevel, oldPos);
        if (origin != null) {
            originFound = true;
            MultiRopeHolder originMulti = multi(origin);
            ownedStrands.addAll(originMulti.pipinha$ownedServerStrandList());
            ropeIds.addAll(originMulti.pipinha$ropeIds());
            ownedIds.addAll(originMulti.pipinha$ownedIds());
            originMulti.pipinha$clearState();
        }
        RopeStrandHolderBehavior destination = holderAt(serverLevel, newPos);
        if (destination == null) {
            return;
        }
        MultiRopeHolder destinationMulti = multi(destination);
        if (originFound) {
            destinationMulti.pipinha$restoreState(ropeIds, ownedIds, ownedStrands);
        }
        List<UUID> attached = new ArrayList<>(destinationMulti.pipinha$ropeIds());
        for (UUID id : attached) {
            ServerRopeStrand strand = destinationMulti.pipinha$serverStrands().get(id);
            if (strand == null) {
                ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(serverLevel);
                if (manager != null) {
                    strand = manager.getStrand(id);
                }
            }
            if (strand == null) {
                ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(originLevel);
                if (manager != null) {
                    strand = manager.getStrand(id);
                }
            }
            if (strand == null) {
                continue;
            }
            strand.getTrackingPlayers().clear();
            SubLevel newSubLevel = Sable.HELPER.getContaining(serverLevel, newPos);
            UUID newSubLevelId = newSubLevel != null ? newSubLevel.getUniqueId() : null;
            RopeAttachmentPoint point = destinationMulti.pipinha$ownedIds().contains(id)
                    ? RopeAttachmentPoint.START : RopeAttachmentPoint.END;
            RopeAttachment attachment = new RopeAttachment(point, newSubLevelId, newPos);
            strand.addAttachment(serverLevel, point, attachment);
        }
    }

    @Nullable
    public static AABB clientBounds(RopeStrandHolderBehavior behavior) {
        AABB union = null;
        for (ClientRopeStrand strand : ownedClientStrands(behavior)) {
            AABB bounds = strand.getBounds();
            if (bounds != null) {
                union = union == null ? bounds : union.minmax(bounds);
            }
        }
        return union;
    }

    @Nullable
    public static Iterable<SubLevel> getConnectionDependencies(@Nullable RopeStrandHolderBehavior behavior) {
        if (behavior == null) {
            return null;
        }
        SmartBlockEntity be = behavior.blockEntity;
        Level level = be.getLevel();
        if (level == null) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return null;
        }
        MultiRopeHolder multi = multi(behavior);
        if (level instanceof ServerLevel) {
            ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
            ObjectArrayList<SubLevel> dependencies = new ObjectArrayList<>();
            boolean found = false;
            for (UUID id : multi.pipinha$ropeIds()) {
                ServerRopeStrand strand = multi.pipinha$serverStrands().get(id);
                if (strand == null && manager != null) {
                    strand = manager.getStrand(id);
                }
                if (strand == null) {
                    continue;
                }
                found = true;
                for (RopeAttachment attachment : strand.getAttachments()) {
                    UUID subLevelId = attachment.subLevelID();
                    if (subLevelId != null) {
                        SubLevel subLevel = container.getSubLevel(subLevelId);
                        if (subLevel != null) {
                            dependencies.add(subLevel);
                        }
                    }
                }
            }
            return found ? dependencies : null;
        }
        Collection<ClientRopeStrand> clientStrands = multi.pipinha$clientStrands().values();
        if (clientStrands.isEmpty()) {
            return null;
        }
        ObjectArrayList<SubLevel> dependencies = new ObjectArrayList<>();
        for (ClientRopeStrand strand : new ArrayList<>(clientStrands)) {
            if (strand.startAttachment != null) {
                SubLevel a = Sable.HELPER.getContaining(level, strand.startAttachment);
                if (a != null) {
                    dependencies.add(a);
                }
            }
            if (strand.endAttachment != null) {
                SubLevel b = Sable.HELPER.getContaining(level, strand.endAttachment);
                if (b != null) {
                    dependencies.add(b);
                }
            }
        }
        return dependencies;
    }
}
