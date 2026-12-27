package com.pipinha.skybound.lod;

import com.pipinha.skybound.voidfog.IslandHeights;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Tells the smoke of the void how high the ground is in each LOD section that is about to be drawn. */
public final class IslandGround {
    private IslandGround() {
    }

    public static void read(FullDataSourceV2 source, Level level) {
        int width = FullDataSourceV2.WIDTH;
        int[] ground = new int[width * width];
        for (int z = 0; z < width; z++) {
            for (int x = 0; x < width; x++) {
                ground[x + z * width] = top(source, source.tryGetColumnAtRelPos(x, z), level.getMinBuildHeight());
            }
        }
        IslandHeights.enter(level.dimension());
        IslandHeights.put(DhSectionPos.getMinCornerBlockX(source.getPos()),
                DhSectionPos.getMinCornerBlockZ(source.getPos()), source.getDataDetailLevel(), width, ground);
    }

    /** Columns go from top to bottom. */
    private static int top(FullDataSourceV2 source, LongArrayList column, int minY) {
        boolean known = false;
        for (int i = 0; column != null && i < column.size(); i++) {
            long entry = column.getLong(i);
            if (entry == FullDataPointUtil.EMPTY_DATA_POINT) {
                continue;
            }
            known = true;
            if (isGround(source.mapping.getBlockStateWrapper(FullDataPointUtil.getId(entry)))) {
                return FullDataPointUtil.getBottomY(entry) + FullDataPointUtil.getHeight(entry) + minY;
            }
        }
        return known ? Integer.MIN_VALUE : Integer.MAX_VALUE;
    }

    /** Trees and plants stand on the ground; the smoke must stay below their feet, not below their tops. */
    private static boolean isGround(IBlockStateWrapper block) {
        return !block.isAir() && !block.isLiquid() && !(block.getWrappedMcObject() instanceof BlockState state
                && (!state.blocksMotion() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)));
    }
}
