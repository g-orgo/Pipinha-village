package com.pipinha.skybound;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * Keeps every Sable contraption (sub-level) loaded, and the world chunk it stands in loaded and ticking,
 * following its movement. The Sable ticket keeps the sub-level itself alive across restarts; the vanilla
 * region ticket keeps the chunk under it entity ticking. CreateChunkLoader does the same for the ones of Create.
 */
public final class ContraptionChunkLoader {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int CHECK_INTERVAL_TICKS = 10;
    private static final int REGION_DISTANCE = 3;

    private static final SubLevelLoadingTicketType<Unit> SABLE_TICKET = SubLevelLoadingTicketType.create(
            ResourceLocation.fromNamespaceAndPath(PipinhaSkybound.ID, "contraption_chunk_loader"), Unit.CODEC);
    private static final TicketType<UUID> CHUNK_TICKET = TicketType.create(
            "pipinha_skybound_contraption", Comparator.<UUID>naturalOrder());

    // Per dimension: sub-level UUID -> chunk currently held by its vanilla region ticket.
    private static final Map<ResourceKey<Level>, Map<UUID, ChunkPos>> LOADED = new HashMap<>();
    // Sub-levels that already got their Sable ticket added.
    private static final Set<UUID> SABLE_TICKETED = new HashSet<>();
    // Sub-levels whose Sable ticket was released while the feature is off.
    private static final Set<UUID> RELEASED = new HashSet<>();
    private static boolean apiWarned = false;
    private static boolean wasEnabled = true;

    private ContraptionChunkLoader() {
    }

    /** Creates the ticket types and registers the listeners. Called from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(ContraptionChunkLoader::onServerTick);
        NeoForge.EVENT_BUS.addListener(ContraptionChunkLoader::onServerStopped);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % CHECK_INTERVAL_TICKS != 0) {
            return;
        }

        boolean enabled = SkyboundConfig.CONTRAPTION_CHUNK_LOADER_ENABLED.get();
        if (enabled != wasEnabled) {
            wasEnabled = enabled;
            if (enabled) {
                RELEASED.clear();
            }
        }

        for (ServerLevel level : server.getAllLevels()) {
            CreateChunkLoader.update(level, enabled);
            try {
                ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
                if (container == null) {
                    continue;
                }
                if (enabled) {
                    trackLevel(level, container);
                } else {
                    releaseLevel(level, container);
                }
            } catch (RuntimeException e) {
                if (!apiWarned) {
                    apiWarned = true;
                    LOGGER.warn("Contraption chunk loader could not read the Sable sub-level container (logged once, still retrying)", e);
                }
            }
        }
    }

    private static void trackLevel(ServerLevel level, ServerSubLevelContainer container) {
        ResourceKey<Level> dimension = level.dimension();
        Map<UUID, ChunkPos> tracked = LOADED.computeIfAbsent(dimension, key -> new HashMap<>());
        // Copy the list so a mutation during the loop cannot throw ConcurrentModificationException.
        List<ServerSubLevel> present = new ArrayList<>(container.getAllSubLevels());
        Set<UUID> seen = new HashSet<>();

        for (ServerSubLevel subLevel : present) {
            if (subLevel.isRemoved()) {
                continue;
            }
            UUID id = subLevel.getUniqueId();
            seen.add(id);
            if (SABLE_TICKETED.add(id)) {
                container.addForceLoadTicket(subLevel, SABLE_TICKET, Unit.INSTANCE);
            }

            ChunkPos previous = tracked.get(id);
            ChunkPos current = chunkOf(subLevel.logicalPose().position(), previous);
            if (current == null) {
                continue;
            }
            if (previous == null) {
                level.getChunkSource().addRegionTicket(CHUNK_TICKET, current, REGION_DISTANCE, id);
                tracked.put(id, current);
                LOGGER.info("Contraption {} started being loaded in {} at chunk {} ({} active)",
                        id, dimension.location(), current, countActive());
            } else if (!previous.equals(current)) {
                // Add the new region before removing the old one so the chunk never drops out.
                level.getChunkSource().addRegionTicket(CHUNK_TICKET, current, REGION_DISTANCE, id);
                level.getChunkSource().removeRegionTicket(CHUNK_TICKET, previous, REGION_DISTANCE, id);
                tracked.put(id, current);
                LOGGER.debug("Contraption {} moved to chunk {} in {}", id, current, dimension.location());
            }
        }

        Iterator<Map.Entry<UUID, ChunkPos>> iterator = tracked.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ChunkPos> entry = iterator.next();
            UUID id = entry.getKey();
            if (seen.contains(id)) {
                continue;
            }
            // Gone (disassembled, removed or unloaded): drop only the vanilla ticket, keep the Sable one.
            level.getChunkSource().removeRegionTicket(CHUNK_TICKET, entry.getValue(), REGION_DISTANCE, id);
            iterator.remove();
            SABLE_TICKETED.remove(id);
            LOGGER.info("Contraption {} stopped being loaded in {} at chunk {} ({} active)",
                    id, dimension.location(), entry.getValue(), countActive());
        }

        // Vanilla stops ticking entities and block entities after 300 ticks in a dimension with no players
        // and no forced chunks. Region tickets do not count, so keep the dimension awake here.
        if (!tracked.isEmpty()) {
            level.resetEmptyTime();
        }
    }

    private static void releaseLevel(ServerLevel level, ServerSubLevelContainer container) {
        ResourceKey<Level> dimension = level.dimension();
        Map<UUID, ChunkPos> tracked = LOADED.get(dimension);
        if (tracked != null) {
            Iterator<Map.Entry<UUID, ChunkPos>> iterator = tracked.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, ChunkPos> entry = iterator.next();
                level.getChunkSource().removeRegionTicket(CHUNK_TICKET, entry.getValue(), REGION_DISTANCE, entry.getKey());
                iterator.remove();
            }
        }

        // Release Sable tickets once per sub-level, including ones that show up later with a persisted ticket.
        for (ServerSubLevel subLevel : new ArrayList<>(container.getAllSubLevels())) {
            if (subLevel.isRemoved()) {
                continue;
            }
            UUID id = subLevel.getUniqueId();
            if (RELEASED.add(id)) {
                container.removeForceLoadTicket(subLevel, SABLE_TICKET, Unit.INSTANCE);
            }
            SABLE_TICKETED.remove(id);
        }
    }

    /** Returns the chunk for a finite position, or the previous chunk when the position is not finite. */
    private static ChunkPos chunkOf(Vector3d position, ChunkPos previous) {
        if (position == null || !Double.isFinite(position.x) || !Double.isFinite(position.z)) {
            return previous;
        }
        return new ChunkPos(Mth.floor(position.x) >> 4, Mth.floor(position.z) >> 4);
    }

    private static int countActive() {
        int total = 0;
        for (Map<UUID, ChunkPos> tracked : LOADED.values()) {
            total += tracked.size();
        }
        return total;
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        // Sable tickets are not removed here: they must persist. Only the static state is cleared,
        // because the integrated server can reopen worlds in the same JVM.
        LOADED.clear();
        SABLE_TICKETED.clear();
        RELEASED.clear();
        apiWarned = false;
        wasEnabled = true;
    }
}
