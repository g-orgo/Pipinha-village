package com.pipinha.skybound.lod;

import com.mojang.logging.LogUtils;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.util.FullDataPointUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;

/** Tells a cave inside an island from the void between an island and something floating below it, like a mineshaft. */
public final class VoidGaps {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();
    /** Taller dark air is void even when the ground below it is thick. */
    private static final int MAX_CAVE_HEIGHT = 16;
    /** Thinner ground below dark air is a structure floor, not the rest of the island. */
    private static final int MIN_CAVE_FLOOR = 8;

    private VoidGaps() {
    }

    /**
     * Whether the rendered block ending at renderedBottom may be stretched down over the culled entry starting at bottomY.
     * Columns are ordered from top to bottom. Outside island worlds, only columns open at the bottom are floating.
     */
    public static boolean canFill(boolean islands, FullDataSourceV2 source, LongArrayList column, int renderedBottom, int bottomY) {
        int last = column.size() - 1;
        if (!islands && !isAir(source, column.getLong(last))) {
            return true;
        }
        int index = last;
        while (index > 0 && FullDataPointUtil.getBottomY(column.getLong(index)) < bottomY) {
            index--;
        }
        long entry = column.getLong(index);
        // A void gap was left open above, so a rail or slab under it must not pull the island down.
        if (renderedBottom > top(entry)) {
            return false;
        }
        if (!isAir(source, entry)) {
            return true;
        }
        // Distant Horizons may split one gap into several air entries.
        int first = index;
        while (first > 0 && isAir(source, column.getLong(first - 1))) {
            first--;
        }
        int end = index;
        while (end < last && isAir(source, column.getLong(end + 1))) {
            end++;
        }
        int height = top(column.getLong(first)) - FullDataPointUtil.getBottomY(column.getLong(end));
        int floor = 0;
        for (int i = end + 1; i <= last && !isAir(source, column.getLong(i)); i++) {
            floor += FullDataPointUtil.getHeight(column.getLong(i));
        }
        if (height <= MAX_CAVE_HEIGHT && floor >= MIN_CAVE_FLOOR) {
            return true;
        }
        if (floor > 0 && LOGGED.compareAndSet(false, true)) {
            LOGGER.info("[islandlod] LODs keep the void between islands and structures below them");
        }
        return false;
    }

    private static int top(long entry) {
        return FullDataPointUtil.getBottomY(entry) + FullDataPointUtil.getHeight(entry);
    }

    private static boolean isAir(FullDataSourceV2 source, long entry) {
        return source.mapping.getBlockStateWrapper(FullDataPointUtil.getId(entry)).isAir();
    }
}
