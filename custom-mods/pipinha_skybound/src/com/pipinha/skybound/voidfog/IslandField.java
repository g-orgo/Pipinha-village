package com.pipinha.skybound.voidfog;

import java.util.Arrays;

/** Turns the ground heights of a square of the world into the height of the smoke around each island. */
final class IslandField {
    /** Cells on each side of the square. A power of two. */
    static final int SIZE = 256;
    /** No ground in the cell. */
    static final float VOID = Float.NEGATIVE_INFINITY;
    private static final int SMOOTHING = 12;
    /** Cells of the largest thing that may be only a floating piece. */
    private static final int PIECE = 12;
    private static final int TINY = 4;
    /** Blocks away from the height of the islands around that make it one. */
    private static final float HANGING = 14.0F;
    /** Blocks the smoke drops for each block away from a rim, at most. */
    private static final float SLOPE = 0.4F;
    /** Blocks from the shore after which the distance no longer matters. */
    private static final float FAR = 1024.0F;

    private IslandField() {
    }

    /**
     * Two numbers per cell: the height of the ground that holds the smoke, which over the void blends the rims of the
     * islands around, and the blocks to the shore, negative over land.
     *
     * @param ground lowest ground of each cell, or VOID
     * @param rim typical ground of each cell, used at the edge of the islands
     * @param open height where there is no island at all
     */
    static float[] build(float[] ground, float[] rim, int cell, float open) {
        float[] low = ground.clone();
        dropPieces(low, rim, open);
        return blend(low, rim, cell, open);
    }

    /** Pieces that float below the islands, and tiny ones above them, must not move the smoke. Other islets stay. */
    private static void dropPieces(float[] low, float[] rim, float open) {
        float[] large = low.clone();
        int[] stack = new int[low.length];
        int[] piece = new int[PIECE];
        boolean[] seen = new boolean[low.length];
        boolean[] tiny = new boolean[low.length];
        boolean small = false;
        for (int start = 0; start < low.length; start++) {
            if (seen[start] || low[start] == VOID) {
                continue;
            }
            int cells = 0;
            int left = 0;
            seen[start] = true;
            stack[left++] = start;
            while (left > 0) {
                int i = stack[--left];
                if (cells < PIECE) {
                    piece[cells] = i;
                }
                cells++;
                for (int side = 0; side < 4; side++) {
                    int x = i % SIZE + (side == 0 ? -1 : side == 1 ? 1 : 0);
                    int z = i / SIZE + (side == 2 ? -1 : side == 3 ? 1 : 0);
                    int next = x + z * SIZE;
                    // A step this tall is a cliff between an island and something under its edge.
                    if (x >= 0 && z >= 0 && x < SIZE && z < SIZE && !seen[next] && low[next] != VOID
                            && Math.abs(rim[next] - rim[i]) < HANGING) {
                        seen[next] = true;
                        stack[left++] = next;
                    }
                }
            }
            for (int n = 0; cells <= PIECE && n < cells; n++) {
                large[piece[n]] = VOID;
                tiny[piece[n]] = cells <= TINY;
                small = true;
            }
        }
        if (!small) {
            return;
        }
        float[] around = heights(large, rim, open);
        for (int i = 0; i < low.length; i++) {
            if (large[i] == VOID && low[i] != VOID && (rim[i] < around[i] - HANGING
                    || tiny[i] && rim[i] > around[i] + HANGING)) {
                low[i] = VOID;
            }
        }
    }

    private static float[] blend(float[] low, float[] rim, int cell, float open) {
        float[] blended = heights(low, rim, open);
        raise(blended, low, cell);
        smooth(blended, low);

        float[] toLand = distance(low, true, cell);
        float[] toVoid = distance(low, false, cell);
        float[] field = new float[low.length * 2];
        for (int i = 0; i < low.length; i++) {
            field[i * 2] = blended[i];
            field[i * 2 + 1] = low[i] == VOID ? toLand[i] : -toVoid[i];
        }
        return field;
    }

    /** The ground of each cell with land, and over the void the mean of the rims around. */
    private static float[] heights(float[] low, float[] rim, float open) {
        int count = SIZE * SIZE;
        float[] height = new float[count];
        float[] weight = new float[count];
        boolean any = false;
        for (int i = 0; i < count; i++) {
            if (low[i] == VOID) {
                continue;
            }
            boolean edge = isVoid(low, i, -1, 0) || isVoid(low, i, 1, 0) || isVoid(low, i, 0, -1) || isVoid(low, i, 0, 1);
            height[i] = edge ? rim[i] : low[i];
            weight[i] = edge ? 1.0F : 0.0F;
            any |= edge;
        }
        float[] blended = height.clone();
        if (any) {
            fill(blended, weight, SIZE);
        } else {
            Arrays.fill(blended, open);
        }
        for (int i = 0; i < count; i++) {
            if (low[i] != VOID) {
                blended[i] = height[i];
            }
        }
        return blended;
    }

    private static boolean isVoid(float[] low, int index, int dx, int dz) {
        int x = index % SIZE + dx;
        int z = index / SIZE + dz;
        return x >= 0 && z >= 0 && x < SIZE && z < SIZE && low[x + z * SIZE] == VOID;
    }

    /** Cells without weight get the mean of the closest ones that have it, coarser the farther they are. */
    private static void fill(float[] value, float[] weight, int size) {
        if (size == 1) {
            return;
        }
        int half = size / 2;
        float[] coarse = new float[half * half];
        float[] coarseWeight = new float[half * half];
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int from = x + z * size;
                int to = x / 2 + z / 2 * half;
                coarse[to] += value[from] * weight[from];
                coarseWeight[to] += weight[from];
            }
        }
        for (int i = 0; i < coarse.length; i++) {
            if (coarseWeight[i] > 0.0F) {
                coarse[i] /= coarseWeight[i];
                coarseWeight[i] = Math.min(coarseWeight[i], 1.0F);
            }
        }
        fill(coarse, coarseWeight, half);
        for (int z = 0; z < size; z++) {
            for (int x = 0; x < size; x++) {
                int i = x + z * size;
                if (weight[i] < 1.0F) {
                    value[i] = value[i] * weight[i] + between(coarse, half, x, z) * (1.0F - weight[i]);
                }
            }
        }
    }

    private static float between(float[] coarse, int half, int x, int z) {
        int x0 = x / 2;
        int z0 = z / 2;
        int x1 = Math.clamp(x0 + (x % 2 == 0 ? -1 : 1), 0, half - 1);
        int z1 = Math.clamp(z0 + (z % 2 == 0 ? -1 : 1), 0, half - 1);
        return coarse[x0 + z0 * half] * 0.5625F + (coarse[x1 + z0 * half] + coarse[x0 + z1 * half]) * 0.1875F
                + coarse[x1 + z1 * half] * 0.0625F;
    }

    /** Around a tall island the smoke stays close to its rim for a while instead of dropping to the mean at once. */
    private static void raise(float[] value, float[] low, int cell) {
        float near = cell * SLOPE;
        float across = near * 1.4142F;
        for (int turn = 0; turn < 2; turn++) {
            int way = turn == 0 ? 1 : -1;
            for (int n = 0; n < value.length; n++) {
                int i = turn == 0 ? n : value.length - 1 - n;
                if (low[i] != VOID) {
                    continue;
                }
                lift(value, i, -way, 0, near);
                lift(value, i, 0, -way, near);
                lift(value, i, -way, -way, across);
                lift(value, i, way, -way, across);
            }
        }
    }

    private static void lift(float[] value, int index, int dx, int dz, float drop) {
        int x = index % SIZE + dx;
        int z = index / SIZE + dz;
        if (x >= 0 && z >= 0 && x < SIZE && z < SIZE) {
            value[index] = Math.max(value[index], value[x + z * SIZE] - drop);
        }
    }

    /** Rounds the slopes over the void, with the land held in place. */
    private static void smooth(float[] value, float[] low) {
        float[] next = value.clone();
        for (int pass = 0; pass < SMOOTHING; pass++) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int i = x + z * SIZE;
                    if (low[i] == VOID) {
                        next[i] = (value[x > 0 ? i - 1 : i] + value[x < SIZE - 1 ? i + 1 : i]
                                + value[z > 0 ? i - SIZE : i] + value[z < SIZE - 1 ? i + SIZE : i]) * 0.25F;
                    }
                }
            }
            System.arraycopy(next, 0, value, 0, value.length);
        }
    }

    /** Blocks from each cell to the closest one with land, or without it. */
    private static float[] distance(float[] low, boolean land, int cell) {
        float[] blocks = new float[low.length];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = low[i] != VOID == land ? 0.0F : FAR;
        }
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                step(blocks, x, z, -1, 0, cell);
                step(blocks, x, z, 0, -1, cell);
                step(blocks, x, z, -1, -1, cell * 1.4142F);
                step(blocks, x, z, 1, -1, cell * 1.4142F);
            }
        }
        for (int z = SIZE - 1; z >= 0; z--) {
            for (int x = SIZE - 1; x >= 0; x--) {
                step(blocks, x, z, 1, 0, cell);
                step(blocks, x, z, 0, 1, cell);
                step(blocks, x, z, 1, 1, cell * 1.4142F);
                step(blocks, x, z, -1, 1, cell * 1.4142F);
            }
        }
        return blocks;
    }

    private static void step(float[] blocks, int x, int z, int dx, int dz, float length) {
        int fromX = x + dx;
        int fromZ = z + dz;
        if (fromX >= 0 && fromZ >= 0 && fromX < SIZE && fromZ < SIZE) {
            int i = x + z * SIZE;
            blocks[i] = Math.min(blocks[i], blocks[fromX + fromZ * SIZE] + length);
        }
    }
}
