package com.pipinha.skybound.lod;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import org.slf4j.Logger;

/**
 * Finds where a floating island ends below its surface, for one Distant Horizons rough section.
 * Distant Horizons samples the surface on even columns only; the same columns are used here.
 */
public final class FloatingColumns {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();
    private static final int STEP = 8;
    /** Smaller gaps are caves inside the island, larger ones separate two islands. */
    private static final int ISLAND_GAP = 32;
    private static final int[] VOID = new int[0];

    private final DensityFunction density;
    private final boolean flat;
    private final int minY;
    private final int minX;
    private final int minZ;
    private final int scale;
    private final int width;
    private final LongArrayList heights;
    private final int[][] samples;

    public FloatingColumns(ServerLevel level, int minX, int minZ, int detailLevel, int width, LongArrayList heights) {
        this.density = level.getChunkSource().randomState().router().finalDensity();
        this.flat = level.dimensionType().hasCeiling() || level.getChunkSource().getGenerator() instanceof FlatLevelSource;
        this.minY = level.getMinBuildHeight();
        this.minX = minX;
        this.minZ = minZ;
        this.scale = 1 << detailLevel;
        this.width = width;
        this.heights = heights;
        this.samples = new int[width * width][];
    }

    /** Solid spans, top first, as {top, bottom, top, bottom, ...} above the world bottom; null when the ground reaches it. */
    public int[] spans(int x, int z) {
        if (flat) {
            return null;
        }
        int x0 = x & ~1;
        int z0 = z & ~1;
        int[] near = sample(x0, z0);
        if (near == null || (x == x0 && z == z0)) {
            return near;
        }
        int x1 = Math.min(x0 + 2, width - 2);
        int z1 = Math.min(z0 + 2, width - 2);
        int[] b = sample(x1, z0);
        int[] c = sample(x0, z1);
        int[] d = sample(x1, z1);
        // Blending an island with the void would draw ramps that do not exist, so the rim copies its sample.
        if (near.length != 2 || !single(b) || !single(c) || !single(d)) {
            return near;
        }
        double fx = x1 == x0 ? 0 : (x - x0) / 2.0;
        double fz = z1 == z0 ? 0 : (z - z0) / 2.0;
        int top = blend(near[0], b[0], c[0], d[0], fx, fz);
        int bottom = blend(near[1], b[1], c[1], d[1], fx, fz);
        return top > bottom ? new int[] {top, bottom} : near;
    }

    private static boolean single(int[] spans) {
        return spans != null && spans.length == 2;
    }

    private static int blend(int a, int b, int c, int d, double fx, double fz) {
        double near = a + (b - a) * fx;
        double far = c + (d - c) * fx;
        return (int) Math.round(near + (far - near) * fz);
    }

    private int[] sample(int x, int z) {
        int index = x + width * z;
        if (samples[index] == null) {
            samples[index] = compute(minX + x * scale, minZ + z * scale, (int) heights.getLong(index));
        }
        return samples[index].length == 1 ? null : samples[index];
    }

    /** A one element array marks a grounded column. */
    private int[] compute(int x, int z, int surface) {
        if (solid(x, 0, z) || solid(x, 4, z)) {
            return new int[1];
        }
        if (surface <= 0 || !solid(x, surface - 1, z)) {
            return VOID;
        }
        if (LOGGED.compareAndSet(false, true)) {
            LOGGER.info("[islandlod] rough LODs follow the underside of floating islands");
        }
        int[] spans = {surface, 0};
        int last = surface - 1;
        for (int y = last - STEP; y > -STEP; y -= STEP) {
            int at = Math.max(y, 0);
            if (!solid(x, at, z)) {
                continue;
            }
            if (last - at > ISLAND_GAP) {
                spans[spans.length - 1] = edge(x, z, last, Math.max(last - STEP, 0));
                spans = java.util.Arrays.copyOf(spans, spans.length + 2);
                spans[spans.length - 2] = edge(x, z, at, at + STEP) + 1;
            }
            last = at;
        }
        spans[spans.length - 1] = edge(x, z, last, Math.max(last - STEP, 0));
        return spans;
    }

    /** Last solid height going from a solid height to an empty one. */
    private int edge(int x, int z, int solid, int empty) {
        while (Math.abs(solid - empty) > 1) {
            int mid = (solid + empty) / 2;
            if (solid(x, mid, z)) {
                solid = mid;
            } else {
                empty = mid;
            }
        }
        return solid;
    }

    private boolean solid(int x, int y, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, y + minY, z)) > 0.0;
    }
}
