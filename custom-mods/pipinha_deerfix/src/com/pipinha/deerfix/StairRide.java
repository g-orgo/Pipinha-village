package com.pipinha.deerfix;

/**
 * Whether a body wider than one block can stand on a path node while its front already rides the next
 * stairs. Vanilla asks for the whole footprint to be free at the height of the node, so animals one
 * block wide or more never find a path up stairs that rise to the east or to the south.
 *
 * Only +X and +Z matter: the footprint grows from the node to those sides, so stairs that rise to the
 * other two are always behind the node column and lower than it.
 */
public final class StairRide {
    public static final int ALONG_X = 1;
    public static final int ALONG_Z = 2;

    /** The blocks around the node, in offsets from it. */
    public interface Cells {
        boolean isFree(int dx, int dy, int dz);

        /** ALONG_X and ALONG_Z bits of the sides the stairs in this cell rise to, 0 when not stairs. */
        int rise(int dx, int dy, int dz);
    }

    private StairRide() {
    }

    public static boolean fits(int width, int height, int depth, Cells cells) {
        int[][] level = new int[width][depth];
        int[][] axis = new int[width][depth];
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < depth; dz++) {
                if (!ride(level, axis, cells, dx, dz, height, ALONG_X)
                    && !ride(level, axis, cells, dx, dz, height, ALONG_Z)
                    && !isColumnFree(cells, dx, 0, dz, height)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Climbs one step from the previous column, or stays at its level on a landing. */
    private static boolean ride(int[][] level, int[][] axis, Cells cells, int dx, int dz, int height, int along) {
        int px = along == ALONG_X ? dx - 1 : dx;
        int pz = along == ALONG_Z ? dz - 1 : dz;
        if (px < 0 || pz < 0) {
            return false;
        }
        int before = level[px][pz];
        if ((cells.rise(dx, before, dz) & along) != 0 && isColumnFree(cells, dx, before + 1, dz, height)) {
            level[dx][dz] = before + 1;
            axis[dx][dz] = along;
            return true;
        }
        if (before > 0 && axis[px][pz] == along && isColumnFree(cells, dx, before, dz, height)) {
            level[dx][dz] = before;
            axis[dx][dz] = along;
            return true;
        }
        return false;
    }

    private static boolean isColumnFree(Cells cells, int dx, int from, int dz, int height) {
        for (int dy = from; dy < from + height; dy++) {
            if (!cells.isFree(dx, dy, dz)) {
                return false;
            }
        }
        return true;
    }
}
