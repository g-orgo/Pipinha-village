package com.pipinha.deerfix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;

/** The world around a path node, as {@link StairRide} reads it. */
public record StairCells(NodeEvaluator evaluator, PathfindingContext context, Mob mob, int x, int y, int z)
    implements StairRide.Cells {
    @Override
    public boolean isFree(int dx, int dy, int dz) {
        PathType type = evaluator.getPathType(context, x + dx, y + dy, z + dz);
        return type != PathType.BLOCKED
            && (type != PathType.DOOR_OPEN || evaluator.canPassDoors())
            && mob.getPathfindingMalus(type) >= 0.0F;
    }

    @Override
    public int rise(int dx, int dy, int dz) {
        BlockState state = context.getBlockState(new BlockPos(x + dx, y + dy, z + dz));
        if (!(state.getBlock() instanceof StairBlock) || state.getValue(StairBlock.HALF) != Half.BOTTOM) {
            return 0;
        }
        Direction facing = state.getValue(StairBlock.FACING);
        StairsShape shape = state.getValue(StairBlock.SHAPE);
        int rise = axis(facing);
        if (shape == StairsShape.INNER_LEFT || shape == StairsShape.OUTER_LEFT) {
            rise |= axis(facing.getCounterClockWise());
        } else if (shape != StairsShape.STRAIGHT) {
            rise |= axis(facing.getClockWise());
        }
        return rise;
    }

    private static int axis(Direction side) {
        return side == Direction.EAST ? StairRide.ALONG_X : side == Direction.SOUTH ? StairRide.ALONG_Z : 0;
    }
}
