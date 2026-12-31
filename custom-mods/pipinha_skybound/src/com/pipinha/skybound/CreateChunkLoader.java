package com.pipinha.skybound;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import org.slf4j.Logger;

/**
 * The part of ContraptionChunkLoader for the contraptions of Create (elevators, pistons, bearings, carts...). Sable
 * remembers its own over a restart; here the chunks are saved, one list per dimension. Left out: trains, which
 * Create itself keeps going through unloaded land, and what is mounted on a ship, whose chunks are already loaded.
 */
final class CreateChunkLoader extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "pipinha_skybound_create_contraptions";
    private static final int REGION_DISTANCE = 3;
    /** Doors and machines of pistons come and go in less than this, always beside blocks that are loaded anyway. */
    private static final int SETTLED_TICKS = 100;
    /** How long a contraption from the last session has to show up before its chunk is let go. */
    private static final int RESTORE_TICKS = 600;
    private static final TicketType<UUID> TICKET = TicketType.create(
            "pipinha_skybound_create_contraption", Comparator.<UUID>naturalOrder());
    private static final SavedData.Factory<CreateChunkLoader> FACTORY =
            new SavedData.Factory<>(CreateChunkLoader::new, CreateChunkLoader::read);

    private final Map<UUID, ChunkPos> held = new HashMap<>();
    // Read from disk and not seen yet, with the tick to give up on each.
    private final Map<UUID, Integer> awaited = new HashMap<>();
    // The tickets of the last session are not saved, only the list.
    private boolean ticketed;

    private CreateChunkLoader() {
    }

    private static CreateChunkLoader read(CompoundTag tag, HolderLookup.Provider registries) {
        CreateChunkLoader loader = new CreateChunkLoader();
        for (String id : tag.getAllKeys()) {
            loader.held.put(UUID.fromString(id), new ChunkPos(tag.getLong(id)));
        }
        return loader;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        this.held.forEach((id, chunk) -> tag.putLong(id.toString(), chunk.toLong()));
        return tag;
    }

    static void update(ServerLevel level, boolean enabled) {
        CreateChunkLoader loader = level.getDataStorage().computeIfAbsent(FACTORY, FILE);
        if (enabled) {
            loader.track(level);
        } else {
            loader.releaseAll(level);
        }
    }

    private void track(ServerLevel level) {
        int now = level.getServer().getTickCount();
        if (!this.ticketed) {
            this.ticketed = true;
            this.held.forEach((id, chunk) -> {
                level.getChunkSource().addRegionTicket(TICKET, chunk, REGION_DISTANCE, id);
                this.awaited.put(id, now + RESTORE_TICKS);
            });
        }
        Set<UUID> seen = new HashSet<>();
        for (AbstractContraptionEntity contraption : CreateDecks.loaded(level)) {
            if (contraption instanceof CarriageContraptionEntity || new CreateHull(contraption).ship() != null) {
                continue;
            }
            UUID id = contraption.getUUID();
            seen.add(id);
            this.awaited.remove(id);
            ChunkPos current = contraption.chunkPosition();
            ChunkPos previous = this.held.get(id);
            if (current.equals(previous) || previous == null && contraption.tickCount < SETTLED_TICKS) {
                continue;
            }
            // The new region goes in before the old one goes out, so the chunk never drops out.
            level.getChunkSource().addRegionTicket(TICKET, current, REGION_DISTANCE, id);
            if (previous != null) {
                level.getChunkSource().removeRegionTicket(TICKET, previous, REGION_DISTANCE, id);
            }
            this.held.put(id, current);
            this.setDirty();
            if (previous == null) {
                LOGGER.info("Create contraption {} ({}) started being loaded in {} at chunk {} ({} active)", id,
                        contraption.getContraption().getClass().getSimpleName(), level.dimension().location(), current,
                        this.held.size());
            }
        }
        Iterator<Map.Entry<UUID, ChunkPos>> iterator = this.held.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ChunkPos> entry = iterator.next();
            UUID id = entry.getKey();
            Integer limit = this.awaited.get(id);
            if (seen.contains(id) || limit != null && now < limit) {
                continue;
            }
            level.getChunkSource().removeRegionTicket(TICKET, entry.getValue(), REGION_DISTANCE, id);
            this.awaited.remove(id);
            iterator.remove();
            this.setDirty();
            LOGGER.info("Create contraption {} stopped being loaded in {} at chunk {} ({} active)", id,
                    level.dimension().location(), entry.getValue(), this.held.size());
        }
        // See ContraptionChunkLoader: tickets alone do not keep a dimension without players awake.
        if (!this.held.isEmpty()) {
            level.resetEmptyTime();
        }
    }

    private void releaseAll(ServerLevel level) {
        if (this.held.isEmpty()) {
            return;
        }
        this.held.forEach((id, chunk) -> level.getChunkSource().removeRegionTicket(TICKET, chunk, REGION_DISTANCE, id));
        this.held.clear();
        this.awaited.clear();
        this.setDirty();
    }
}
