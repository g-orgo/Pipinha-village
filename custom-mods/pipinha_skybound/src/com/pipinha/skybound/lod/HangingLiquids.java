package com.pipinha.skybound.lod;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.voidliquid.VoidLiquids;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;

/** Hides the falls that LODs saved before VoidLiquids. The saved data does not change. */
public final class HangingLiquids {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private HangingLiquids() {
    }

    private static long anyAir(FullDataSourceV2 source, LongArrayList column) {
        for (int i = 0; i < column.size(); i++) {
            long entry = column.getLong(i);
            if (entry != FullDataPointUtil.EMPTY_DATA_POINT
                    && source.mapping.getBlockStateWrapper(FullDataPointUtil.getId(entry)).isAir()) {
                return entry;
            }
        }
        return FullDataPointUtil.EMPTY_DATA_POINT;
    }

    /** The column, from top to bottom, with air in place of each liquid over the void; the same list if it has none. */
    public static LongArrayList without(FullDataSourceV2 source, LongArrayList column, int minY) {
        LongArrayList result = column;
        // From the bottom up: the closest ground, and the closest air to copy. A fall that reaches the bottom of the
        // world has no air below, so it starts with the one above the island.
        int ground = Integer.MIN_VALUE;
        long air = anyAir(source, column);
        for (int i = column.size() - 1; i >= 0; i--) {
            long entry = column.getLong(i);
            if (entry == FullDataPointUtil.EMPTY_DATA_POINT) {
                continue;
            }
            IBlockStateWrapper block = source.mapping.getBlockStateWrapper(FullDataPointUtil.getId(entry));
            int bottom = FullDataPointUtil.getBottomY(entry) + minY;
            if (block.isAir()) {
                air = entry;
            } else if (!block.isLiquid()) {
                ground = bottom + FullDataPointUtil.getHeight(entry);
            } else if (air != FullDataPointUtil.EMPTY_DATA_POINT
                    && ground < Math.min(bottom - VoidLiquids.LONGEST_FALL, VoidLiquids.GROUND)) {
                if (result == column) {
                    result = new LongArrayList(column);
                }
                result.set(i, FullDataPointUtil.setHeight(FullDataPointUtil.setBottomY(air, bottom - minY),
                        FullDataPointUtil.getHeight(entry)));
            }
        }
        if (result != column && LOGGED.compareAndSet(false, true)) {
            LOGGER.info("[voidliquid] LODs hide the liquids that fall from the islands");
        }
        return result;
    }
}
