package com.pipinha.skybound.kinetic;

import com.pipinha.skybound.kinetic.mixin.KineticNetworkAccessor;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A Create network restores its saved totals as "unloaded" stress and capacity, and each block
 * subtracts its own share as it loads. A block that rejoins the network before its first tick is
 * counted again without that subtraction, so the leftover stays as phantom stress and the network
 * reads as overstressed until its source is replaced. A Sable contraption loads as a whole, so
 * once its blocks are in, nothing is left unloaded: the totals are rebuilt from the real blocks.
 */
public final class ContraptionStress {
    private static final Logger LOGGER = LoggerFactory.getLogger("ContraptionStress");
    /** Ticks without a new block joining before the network counts as fully loaded. */
    private static final int SETTLE_TICKS = 20;

    private static final Map<KineticNetwork, Integer> PENDING = new IdentityHashMap<>();

    private ContraptionStress() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ContraptionStress::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> PENDING.clear());
    }

    /** Called for every kinetic block restored from the save. */
    public static void onRestored(KineticNetwork network, KineticBlockEntity block) {
        if (block.getLevel() instanceof ServerLevel level
                && Sable.HELPER.getContaining(level, block.getBlockPos()) != null) {
            PENDING.put(network, level.getServer().getTickCount() + SETTLE_TICKS);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        int now = event.getServer().getTickCount();
        List<KineticNetwork> settled = new ArrayList<>();
        PENDING.forEach((network, due) -> {
            if (now >= due) {
                settled.add(network);
            }
        });
        for (KineticNetwork network : settled) {
            PENDING.remove(network);
            rebuild(network);
        }
    }

    private static void rebuild(KineticNetwork network) {
        KineticNetworkAccessor totals = (KineticNetworkAccessor) (Object) network;
        float phantomStress = totals.pipinha$getUnloadedStress();
        float phantomCapacity = totals.pipinha$getUnloadedCapacity();
        float stressBefore = network.calculateStress();
        float capacityBefore = network.calculateCapacity();
        // Both calls above also dropped the blocks that no longer exist.
        if (network.members.isEmpty()) {
            return;
        }

        totals.pipinha$setUnloadedStress(0);
        totals.pipinha$setUnloadedCapacity(0);
        totals.pipinha$setUnloadedMembers(0);
        network.members.replaceAll((block, stress) -> block.calculateStressApplied());
        network.sources.replaceAll((block, capacity) -> block.calculateAddedStressCapacity());
        network.updateNetwork();
        // Blocks keep the overstressed flag read from the save until the network tells them.
        network.sync();

        float stress = network.calculateStress();
        float capacity = network.calculateCapacity();
        if (stress != stressBefore || capacity != capacityBefore) {
            BlockPos at = network.members.keySet().iterator().next().getBlockPos();
            LOGGER.info("[ContraptionStress] network at {} ({} blocks): stress {} -> {}, capacity {} -> {}"
                    + " (leftover stress {}, capacity {})", at.toShortString(), network.members.size(),
                    stressBefore, stress, capacityBefore, capacity, phantomStress, phantomCapacity);
        }
    }
}
