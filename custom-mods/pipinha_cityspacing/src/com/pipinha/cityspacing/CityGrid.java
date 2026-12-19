package com.pipinha.cityspacing;

/**
 * Grid of city cells, all lengths in chunks: each cell holds at most one center, inside a jitter window that keeps
 * any two centers at least minCenter apart. Free of game classes, like IslandCities.
 */
public record CityGrid(int cell, int jitter, int minCenter) {

    /** minCellBlocks widens the jitter window of profiles with small cities, so the cell keeps at least that size. */
    public static CityGrid of(int minGapBlocks, int jitterBlocks, int minCellBlocks, int maxRadius, float threshold) {
        // Farthest city chunk from its center: factor (r - d) / r must exceed the threshold, plus one chunk.
        double reach = (1.0 - Math.max(0f, threshold)) * maxRadius + 16.0;
        int minCenter = (int) Math.ceil((minGapBlocks + 2.0 * reach) / 16.0);
        int jitter = Math.max(Math.max(0, jitterBlocks / 16), minCellBlocks / 16 - minCenter);
        return new CityGrid(minCenter + jitter, jitter, minCenter);
    }

    /** Cell of a chunk coordinate. The window of cell 0 is centered on the world origin. */
    public int cellOf(int chunk) {
        return Math.floorDiv(chunk + jitter / 2, cell);
    }

    /** First chunk of the jitter window of a cell; the window is jitter + 1 chunks long. */
    public int windowStart(int cellIndex) {
        return cellIndex * cell - jitter / 2;
    }

    public static long hash(long seed, int cellX, int cellZ) {
        return mix(seed ^ (cellX * 0x9E3779B97F4A7C15L) ^ (cellZ * 0xC2B2AE3D27D4EB4FL));
    }

    /** The cell at world 0,0 always holds a city. */
    public static boolean hasCity(long hash, int cellX, int cellZ, double chance) {
        return (cellX == 0 && cellZ == 0) || (mix(hash ^ 0x5DEECE66DL) >>> 11) * 0x1.0p-53 < chance;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
