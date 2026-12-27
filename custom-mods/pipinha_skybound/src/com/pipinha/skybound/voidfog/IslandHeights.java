package com.pipinha.skybound.voidfog;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Ground heights of the islands, in cells of 16 blocks, filled by the LODs that Distant Horizons loads. */
public final class IslandHeights {
    /** Blocks on each side of a cell. */
    static final int CELL = 16;
    /** The land of the islands is above this height; lower ground is a structure in the void. */
    private static final int LOWEST_LAND = 52;
    /** Ground this far from the middle height of its cell is a ledge or something loose, not the rim. */
    private static final int LEDGE = 14;
    private static final int REGION = 64;
    private static final short NO_LAND = Short.MIN_VALUE;

    private static final Map<Long, Region> REGIONS = new ConcurrentHashMap<>();
    private static final AtomicInteger CHANGES = new AtomicInteger();
    private static Object current;

    private IslandHeights() {
    }

    /** The heights are of one world at a time. */
    public static synchronized void enter(Object world) {
        if (!world.equals(current)) {
            clear();
            current = world;
        }
    }

    static synchronized void clear() {
        current = null;
        REGIONS.clear();
        CHANGES.incrementAndGet();
    }

    /** Grows every time the heights change. */
    static int changes() {
        return CHANGES.get();
    }

    /**
     * Heights of a square of columns. Finer data replaces coarser data, never the opposite.
     *
     * @param ground top of the ground of each column, x first; Integer.MIN_VALUE over the void, MAX_VALUE if unknown
     */
    public static void put(int minX, int minZ, int detail, int width, int[] ground) {
        int column = 1 << detail;
        int cells = Math.max(1, column / CELL);
        int columns = Math.max(1, CELL / column);
        boolean changed = false;
        for (int z = 0; z < width; z += columns) {
            for (int x = 0; x < width; x += columns) {
                int lowest = Integer.MAX_VALUE;
                int land = 0;
                int known = 0;
                for (int dz = 0; dz < columns; dz++) {
                    for (int dx = 0; dx < columns; dx++) {
                        int height = ground[x + dx + (z + dz) * width];
                        if (height == Integer.MAX_VALUE) {
                            continue;
                        }
                        known++;
                        if (height >= LOWEST_LAND) {
                            land++;
                            lowest = Math.min(lowest, height);
                        }
                    }
                }
                if (known == 0) {
                    continue;
                }
                boolean isLand = land * 4 >= known;
                short low = isLand ? (short) lowest : NO_LAND;
                short rim = isLand ? (short) rim(ground, x + z * width, width, columns) : NO_LAND;
                int cellX = Math.floorDiv(minX + x * column, CELL);
                int cellZ = Math.floorDiv(minZ + z * column, CELL);
                for (int dz = 0; dz < cells; dz++) {
                    for (int dx = 0; dx < cells; dx++) {
                        changed |= region(cellX + dx, cellZ + dz).set(cellX + dx, cellZ + dz, detail, low, rim);
                    }
                }
            }
        }
        if (changed) {
            CHANGES.incrementAndGet();
        }
    }

    /** Between the mean and the lowest ground of a cell, without the few columns far from the others. */
    private static int rim(int[] ground, int first, int width, int columns) {
        int[] heights = new int[columns * columns];
        int count = 0;
        for (int dz = 0; dz < columns; dz++) {
            for (int dx = 0; dx < columns; dx++) {
                int height = ground[first + dx + dz * width];
                if (height != Integer.MAX_VALUE && height >= LOWEST_LAND) {
                    heights[count++] = height;
                }
            }
        }
        Arrays.sort(heights, 0, count);
        int middle = heights[count / 2];
        int lowest = middle;
        int sum = 0;
        int used = 0;
        for (int i = 0; i < count; i++) {
            if (Math.abs(heights[i] - middle) <= LEDGE) {
                lowest = Math.min(lowest, heights[i]);
                sum += heights[i];
                used++;
            }
        }
        return (lowest + sum / used) / 2;
    }

    /** The smoke of a square that starts at a cell, where each of its cells covers this many of these on each side. */
    static float[] field(int startX, int startZ, int scale, float open) {
        int size = IslandField.SIZE;
        float[] low = new float[size * size];
        float[] rim = new float[size * size];
        Arrays.fill(low, IslandField.VOID);
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                float sum = 0.0F;
                int land = 0;
                float lowest = Float.MAX_VALUE;
                for (int dz = 0; dz < scale; dz++) {
                    for (int dx = 0; dx < scale; dx++) {
                        int cellX = startX + x * scale + dx;
                        int cellZ = startZ + z * scale + dz;
                        Region region = REGIONS.get(key(cellX, cellZ));
                        int index = index(cellX, cellZ);
                        if (region != null && region.low[index] != NO_LAND) {
                            land++;
                            sum += region.rim[index];
                            lowest = Math.min(lowest, region.low[index]);
                        }
                    }
                }
                if (land * 4 >= scale * scale) {
                    low[x + z * size] = lowest;
                    rim[x + z * size] = sum / land;
                }
            }
        }
        return IslandField.build(low, rim, CELL * scale, open);
    }

    private static Region region(int cellX, int cellZ) {
        return REGIONS.computeIfAbsent(key(cellX, cellZ), key -> new Region());
    }

    private static long key(int cellX, int cellZ) {
        return (long) Math.floorDiv(cellX, REGION) << 32 | Math.floorDiv(cellZ, REGION) & 0xFFFFFFFFL;
    }

    private static int index(int cellX, int cellZ) {
        return Math.floorMod(cellX, REGION) + Math.floorMod(cellZ, REGION) * REGION;
    }

    private static final class Region {
        final short[] low = new short[REGION * REGION];
        final short[] rim = new short[REGION * REGION];
        final byte[] detail = new byte[REGION * REGION];

        Region() {
            Arrays.fill(low, NO_LAND);
            Arrays.fill(detail, Byte.MAX_VALUE);
        }

        synchronized boolean set(int cellX, int cellZ, int newDetail, short newLow, short newRim) {
            int i = index(cellX, cellZ);
            if (newDetail > detail[i]) {
                return false;
            }
            boolean changed = low[i] != newLow || rim[i] != newRim;
            detail[i] = (byte) newDetail;
            low[i] = newLow;
            rim[i] = newRim;
            return changed;
        }
    }
}
