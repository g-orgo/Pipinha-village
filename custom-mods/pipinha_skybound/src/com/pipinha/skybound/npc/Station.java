package com.pipinha.skybound.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What an NPC standing at a block is doing with its hands. Decided on the server, where the goals live, and synced to
 * the clients that draw it by StationSync. The sizes are in pixels (16 to a block) from the feet of the NPC: where the hands go.
 */
public record Station(Motion motion, float halfWidth, float height, float forward) {
    /** The way the hands move. The order is part of the network format. */
    public enum Motion {
        /** Both hands on a helm. */
        STEER,
        /** The tool in the main hand hits the block, a few times and then a break. */
        STRIKE,
        /** Both hands busy on top of the block, with breaks. */
        TEND,
        /** Hands behind the back, looking at the water. */
        WATCH
    }

    private static final float BLOCK = 16.0F;
    // The rim of the steering wheel is 18 pixels wide. The hands hold it a little inside that and above the middle.
    private static final float WHEEL_HALF_WIDTH = 7.2F;
    private static final float WHEEL_GRIP_ABOVE_CENTER = 3.5F;
    private static final float WHEEL_FORWARD = 9.5F;
    private static final float WHEEL_HEIGHT_ON_FLOOR = 13.0F;
    private static final float WHEEL_HEIGHT_HANGING = 3.0F;
    // The two levers of the walker controls.
    private static final float LEVERS_HALF_WIDTH = 3.0F;
    private static final float LEVERS_FORWARD = 13.0F;
    private static final float LEVERS_HEIGHT = 12.0F;
    private static final float TEND_HALF_WIDTH = 3.5F;
    private static final float TEND_FORWARD = 8.5F;
    private static final float MIN_TEND_HEIGHT = 8.0F;
    private static final float MAX_TEND_HEIGHT = 20.0F;

    /** The feet height is in the same coordinates as the helm: those of the contraption. */
    static Station atHelm(BlockState helm, BlockPos pos, double feetY) {
        float base = (float) (pos.getY() - feetY) * BLOCK;
        if (BuiltInRegistries.BLOCK.getKey(helm.getBlock()).getPath().equals("steering_wheel")) {
            float center = isHanging(helm) ? WHEEL_HEIGHT_HANGING : WHEEL_HEIGHT_ON_FLOOR;
            return new Station(Motion.STEER, WHEEL_HALF_WIDTH, base + center + WHEEL_GRIP_ABOVE_CENTER, WHEEL_FORWARD);
        }
        return new Station(Motion.STEER, LEVERS_HALF_WIDTH, base + LEVERS_HEIGHT, LEVERS_FORWARD);
    }

    private static boolean isHanging(BlockState wheel) {
        for (Property<?> property : wheel.getProperties()) {
            if (property instanceof BooleanProperty onFloor && property.getName().equals("on_floor")) {
                return !wheel.getValue(onFloor);
            }
        }
        return false;
    }

    static Station atWork(PathfinderMob mob, BlockState block, BlockPos pos, double feetY) {
        if (block.is(Blocks.WATER)) {
            return new Station(Motion.WATCH, 0.0F, 0.0F, 0.0F);
        }
        VoxelShape shape = block.getShape(mob.level(), pos);
        double top = shape.isEmpty() ? 1.0 : shape.max(Direction.Axis.Y);
        float height = Mth.clamp((float) (pos.getY() + top - feetY) * BLOCK, MIN_TEND_HEIGHT, MAX_TEND_HEIGHT);
        boolean takesHits = block.is(BlockTags.ANVIL) || block.is(BlockTags.LOGS) || block.is(Blocks.SMITHING_TABLE);
        Motion motion = takesHits && !mob.getMainHandItem().isEmpty() ? Motion.STRIKE : Motion.TEND;
        return new Station(motion, TEND_HALF_WIDTH, height, TEND_FORWARD);
    }
}
