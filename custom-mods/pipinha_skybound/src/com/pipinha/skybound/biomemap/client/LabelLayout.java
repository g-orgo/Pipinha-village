package com.pipinha.skybound.biomemap.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Chooses where the biome names go: one for each patch, in its widest part, the largest patches first. */
final class LabelLayout {
    /** Height of a name on the screen. */
    static final int LINE = 9;
    /** Free pixels around each name. */
    private static final int MARGIN = 2;
    /** A patch smaller than this many square pixels gets no name until the player zooms in. */
    private static final int SMALLEST = 192;
    /** Patches of one biome closer than this many pixels share a name. */
    private static final int SAME_NAME = 110;
    /** Other heights tried when the place is taken. */
    private static final int[] SHIFTS = {0, LINE + MARGIN, -LINE - MARGIN};

    private LabelLayout() {
    }

    /** The centre of a name, in pixels from the corner of the grid. */
    record Label(int biome, int x, int y) {
    }

    private record Patch(int biome, int size, int cell) {
    }

    /** @param cells biome numbers, x first; 0 has no name */
    static List<Label> place(int[] cells, int width, int height, int cellPixels, IntUnaryOperator textWidth) {
        List<Patch> patches = patches(cells, width, height);
        patches.removeIf(patch -> (long) patch.size * cellPixels * cellPixels < SMALLEST);
        patches.sort(Comparator.comparingInt(Patch::size).reversed());
        List<Label> labels = new ArrayList<>();
        for (Patch patch : patches) {
            int x = patch.cell % width * cellPixels + cellPixels / 2;
            int y = patch.cell / width * cellPixels + cellPixels / 2;
            if (labels.stream().anyMatch(label -> label.biome == patch.biome
                    && Math.hypot(label.x - x, label.y - y) < SAME_NAME)) {
                continue;
            }
            int text = textWidth.applyAsInt(patch.biome);
            for (int shift : SHIFTS) {
                if (labels.stream().noneMatch(label -> Math.abs(label.y - y - shift) < LINE + MARGIN
                        && Math.abs(label.x - x) < (textWidth.applyAsInt(label.biome) + text) / 2 + MARGIN)) {
                    labels.add(new Label(patch.biome, x, y + shift));
                    break;
                }
            }
        }
        return labels;
    }

    private static List<Patch> patches(int[] cells, int width, int height) {
        int[] inside = distanceToBorder(cells, width, height);
        boolean[] seen = new boolean[cells.length];
        int[] queue = new int[cells.length];
        List<Patch> patches = new ArrayList<>();
        for (int start = 0; start < cells.length; start++) {
            if (seen[start] || cells[start] == ForecastCache.NOTHING) {
                continue;
            }
            int biome = cells[start];
            int size = 0;
            long sumX = 0;
            long sumY = 0;
            seen[start] = true;
            queue[size++] = start;
            for (int i = 0; i < size; i++) {
                int cell = queue[i];
                int x = cell % width;
                int y = cell / width;
                sumX += x;
                sumY += y;
                size = visit(cells, seen, queue, size, biome, x > 0 ? cell - 1 : -1);
                size = visit(cells, seen, queue, size, biome, x < width - 1 ? cell + 1 : -1);
                size = visit(cells, seen, queue, size, biome, y > 0 ? cell - width : -1);
                size = visit(cells, seen, queue, size, biome, y < height - 1 ? cell + width : -1);
            }
            int best = start;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < size; i++) {
                int cell = queue[i];
                // Among places equally wide, the one closest to the middle of the patch.
                double away = Math.hypot(cell % width - (double) sumX / size, cell / width - (double) sumY / size);
                double score = inside[cell] - away / (width + height);
                if (score > bestScore) {
                    bestScore = score;
                    best = cell;
                }
            }
            patches.add(new Patch(biome, size, best));
        }
        return patches;
    }

    private static int visit(int[] cells, boolean[] seen, int[] queue, int size, int biome, int next) {
        if (next < 0 || seen[next] || cells[next] != biome) {
            return size;
        }
        seen[next] = true;
        queue[size] = next;
        return size + 1;
    }

    /** Steps from each cell to the nearest one of another biome or to the edge of the grid. */
    private static int[] distanceToBorder(int[] cells, int width, int height) {
        int[] distance = new int[cells.length];
        Arrays.fill(distance, 1);
        for (int i = 0; i < cells.length; i++) {
            if (i % width > 0 && i >= width && cells[i - 1] == cells[i] && cells[i - width] == cells[i]) {
                distance[i] = Math.min(distance[i - 1], distance[i - width]) + 1;
            }
        }
        for (int i = cells.length - 1; i >= 0; i--) {
            boolean border = i % width == width - 1 || i + width >= cells.length || cells[i + 1] != cells[i]
                    || cells[i + width] != cells[i];
            distance[i] = border ? 1
                    : Math.min(distance[i], Math.min(distance[i + 1], distance[i + width]) + 1);
        }
        return distance;
    }
}
