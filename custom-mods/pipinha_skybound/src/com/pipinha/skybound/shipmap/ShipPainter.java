package com.pipinha.skybound.shipmap;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import javax.annotation.Nullable;

/** Makes the picture of one side out of the blocks of a contraption. Give it the blocks twice: bounds, then paint. */
final class ShipPainter {
    /** Glass, bars, levers and the like only show where there is nothing else in the column. */
    private static final int SEE_THROUGH = Short.MIN_VALUE / 2;

    /** Goes through every block that is not air. */
    interface Blocks {
        void forEach(Visitor visitor);
    }

    interface Visitor {
        void visit(int x, int y, int z, BlockState state);
    }

    private ShipPainter() {
    }

    /** Null when there are no blocks, or too many for one packet. */
    @Nullable
    static ShipPicture paint(Blocks blocks, Direction side) {
        int[] min = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] max = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        blocks.forEach((x, y, z, state) -> {
            min[0] = Math.min(min[0], x);
            min[1] = Math.min(min[1], y);
            min[2] = Math.min(min[2], z);
            max[0] = Math.max(max[0], x);
            max[1] = Math.max(max[1], y);
            max[2] = Math.max(max[2], z);
        });
        if (max[0] < min[0]) {
            return null;
        }
        int axis = side.getAxis().ordinal();
        int u = axis == 0 ? 1 : 0;
        int v = axis == 2 ? 1 : 2;
        int width = max[u] - min[u] + 1;
        int height = max[v] - min[v] + 1;
        int out = side.getAxisDirection().getStep();
        int nearest = out > 0 ? min[axis] : -max[axis];

        short[] numbers = new short[width * height];
        short[] depths = new short[width * height];
        int[] best = new int[width * height];
        Arrays.fill(best, Integer.MIN_VALUE);
        List<Block> palette = new ArrayList<>();
        Object2IntOpenHashMap<Block> known = new Object2IntOpenHashMap<>();
        int[] at = new int[3];
        blocks.forEach((x, y, z, state) -> {
            at[0] = x;
            at[1] = y;
            at[2] = z;
            int depth = at[axis] * out - nearest;
            Block block = state.getBlock();
            int rank = block.defaultMapColor() == MapColor.NONE ? depth + SEE_THROUGH : depth;
            int cell = at[u] - min[u] + (at[v] - min[v]) * width;
            if (rank > best[cell]) {
                best[cell] = rank;
                int number = known.getInt(block);
                if (number == 0) {
                    palette.add(block);
                    number = palette.size();
                    known.put(block, number);
                }
                numbers[cell] = (short) number;
                depths[cell] = (short) depth;
            }
        });
        byte[] cells = ShipPicture.pack(numbers, depths);
        double middle = (min[axis] + max[axis] + 1) / 2.0;
        return cells.length > ShipPicture.MAX_BYTES ? null
                : new ShipPicture(side, min[u], min[v], width, height, middle, List.copyOf(palette), cells);
    }
}
