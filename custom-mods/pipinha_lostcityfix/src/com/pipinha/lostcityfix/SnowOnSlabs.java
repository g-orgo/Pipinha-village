package com.pipinha.lostcityfix;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.slf4j.Logger;

/**
 * Snow! Real Magic! turns a snowed-on slab into its own block, which already draws the snow resting on
 * the slab. A plain snow layer left above that block is a duplicate that floats half a block up, because
 * Terrain Slabs only lowers snow over blocks that have the slab "type" property.
 * Worlds saved before the fix are cleaned once per chunk, when it loads; nothing runs per tick.
 */
@EventBusSubscriber(modid = "pipinha_lostcityfix")
public final class SnowOnSlabs {
    private static final ResourceLocation COVERED_SLAB = ResourceLocation.fromNamespaceAndPath("snowrealmagic", "slab");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;

    private SnowOnSlabs() {
    }

    /** First of the listeners, so Distant Horizons reads the chunk without the floating snow. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide() || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        Block coveredSlab = BuiltInRegistries.BLOCK.get(COVERED_SLAB);
        if (coveredSlab != Blocks.AIR) {
            removeFloatingSnow(chunk, coveredSlab);
        }
    }

    private static void removeFloatingSnow(LevelChunk chunk, Block coveredSlab) {
        int removed = 0;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            // Palette lookup: sections without a covered slab are skipped without visiting their blocks
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(coveredSlab))) {
                continue;
            }
            int minY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (!section.getBlockState(x, y, z).is(coveredSlab)) {
                            continue;
                        }
                        above.set(chunk.getPos().getBlockX(x), minY + y + 1, chunk.getPos().getBlockZ(z));
                        BlockState cover = chunk.getBlockState(above);
                        if (cover.is(Blocks.SNOW)) {
                            chunk.setBlockState(above.immutable(), Blocks.AIR.defaultBlockState(), false);
                            removed++;
                        }
                    }
                }
            }
        }
        if (removed > 0 && !logged) {
            logged = true;
            LOGGER.info("[snowslab] first chunk without floating snow: {}, {} blocks", chunk.getPos(), removed);
        }
    }
}
