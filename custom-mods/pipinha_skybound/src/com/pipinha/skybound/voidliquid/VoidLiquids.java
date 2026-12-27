package com.pipinha.skybound.voidliquid;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import com.pipinha.skybound.voidfog.VoidWorlds;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.slf4j.Logger;

/**
 * Liquids end where the island ends: they do not flow into a place with only void below. FlowingFluidMixin stops the
 * new ones, and the falls that chunks already had are taken out when the chunk loads. Sources always stay.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class VoidLiquids {
    /** A longer fall leaves the island, unless it ends above GROUND. Caves are lower than this. */
    public static final int LONGEST_FALL = 32;
    /** The land of the islands is above this height, and the smoke covers what is below. */
    public static final int GROUND = 52;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;

    private VoidLiquids() {
    }

    /** Whether a liquid may not flow into this place. */
    public static boolean isLost(ServerLevel level, BlockPos pos) {
        return VoidWorlds.isIslands(level) && !onShip(level, new ChunkPos(pos)) && overVoid(level, pos);
    }

    /** Only air and liquids below, for longer than a fall inside an island. */
    public static boolean overVoid(BlockGetter level, BlockPos pos) {
        int end = Math.max(level.getMinBuildHeight(), Math.min(pos.getY() - LONGEST_FALL, GROUND));
        BlockPos.MutableBlockPos below = pos.mutable();
        for (int y = pos.getY() - 1; y >= end; y--) {
            BlockState state = level.getBlockState(below.setY(y));
            if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock)) {
                return false;
            }
        }
        return true;
    }

    /** First of the listeners, so Distant Horizons reads the chunk without the falls. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)
                || !VoidWorlds.isIslands(level) || onShip(level, chunk.getPos())) {
            return;
        }
        int removed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(VoidLiquids::isFlowing)) {
                continue;
            }
            int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int index = 0; index < 4096; index++) {
                int x = index & 15;
                int z = index >> 4 & 15;
                int y = index >> 8;
                if (!isFlowing(section.getBlockState(x, y, z))) {
                    continue;
                }
                pos.set(chunk.getPos().getMinBlockX() + x, bottom + y, chunk.getPos().getMinBlockZ() + z);
                if (overVoid(chunk, pos)) {
                    chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                    removed++;
                }
            }
        }
        if (removed > 0 && !logged) {
            logged = true;
            LOGGER.info("[voidliquid] first chunk without its falls: {}, {} blocks", chunk.getPos(), removed);
        }
    }

    private static boolean isFlowing(BlockState state) {
        return state.getBlock() instanceof LiquidBlock && !state.getFluidState().isSource();
    }

    /** The blocks of a ship are stored in far away chunks, where everything is over the void. */
    private static boolean onShip(ServerLevel level, ChunkPos pos) {
        SubLevelContainer ships = SubLevelContainer.getContainer(level);
        return ships != null && ships.inBounds(pos);
    }
}
