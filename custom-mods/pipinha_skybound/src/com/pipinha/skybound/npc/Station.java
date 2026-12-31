package com.pipinha.skybound.npc;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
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
        /** The hands of the fisher busy on top of the block, with breaks. Only the arms move. */
        TEND,
        /** Hands behind the back, looking at the water. */
        WATCH,
        /** Both hands busy on top of the block, with the whole body behind them. */
        WORK,
        /** One hand strokes an animal: the height is the one of its back, or as far up it as the hand gets. */
        PET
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
    // How high a hand gets on tiptoe, and how low bending down.
    private static final float MAX_PET_HEIGHT = 25.0F;
    private static final float MIN_PET_HEIGHT = 4.0F;
    private static final float MAX_PET_GAP = 16.0F;
    // An animal lower than this gets the hand on top of its back, and a taller one on its near side.
    private static final float LOW_BACK = 16.0F;
    // The back is lower than the box of the animal, which includes the head.
    private static final float BACK_OF_BOX = 0.88F;
    private static final float TALL = 24.0F;
    // The box of an animal is square. The body in it is longer and narrower.
    private static final float BODY_HALF_LENGTH = 0.6F;
    private static final float BODY_HALF_WIDTH = 0.3F;
    // Smaller changes than this do not move the hand to another place.
    private static final float STEADY = 1.5F;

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

    static Station atWork(PathfinderMob mob, String villager, BlockState block, BlockPos pos, double feetY) {
        if (block.is(Blocks.WATER)) {
            return new Station(Motion.WATCH, 0.0F, 0.0F, 0.0F);
        }
        VoxelShape shape = block.getShape(mob.level(), pos);
        double top = shape.isEmpty() ? 1.0 : shape.max(Direction.Axis.Y);
        float height = Mth.clamp((float) (pos.getY() + top - feetY) * BLOCK, MIN_TEND_HEIGHT, MAX_TEND_HEIGHT);
        boolean takesHits = block.is(BlockTags.ANVIL) || block.is(BlockTags.LOGS) || block.is(Blocks.SMITHING_TABLE);
        Motion busy = villager.equals("fisher") ? Motion.TEND : Motion.WORK;
        Motion motion = takesHits && !mob.getMainHandItem().isEmpty() ? Motion.STRIKE : busy;
        return new Station(motion, TEND_HALF_WIDTH, height, TEND_FORWARD);
    }

    /** From the feet of the NPC to the animal, in blocks. Null when no hand gets there. */
    @Nullable
    static Station atAnimal(LivingEntity animal, Vec3 offset, @Nullable Station before) {
        float distance = (float) offset.horizontalDistance() * BLOCK;
        float side = halfBody(animal, offset) * BLOCK;
        float box = animal.getBbHeight() * BLOCK;
        // On one as tall as a horse the hand goes for the neck.
        float back = (float) offset.y * BLOCK + (box < TALL ? box * BACK_OF_BOX : box);
        float forward = back < LOW_BACK ? distance - side * 0.3F : distance - side + 1.0F;
        if (forward > MAX_PET_GAP || back < MIN_PET_HEIGHT || offset.y * BLOCK > MAX_PET_HEIGHT) {
            return null;
        }
        Station now = new Station(Motion.PET, animal.getBbWidth() * BLOCK * BODY_HALF_WIDTH,
                Math.min(back, MAX_PET_HEIGHT), Math.max(forward, 5.0F));
        return before != null && before.motion == Motion.PET && Math.abs(before.height - now.height) < STEADY
                && Math.abs(before.forward - now.forward) < STEADY
                && Math.abs(before.halfWidth - now.halfWidth) < STEADY ? before : now;
    }

    /** From the middle of an animal to its skin on the side of the NPC, in blocks. */
    static float halfBody(LivingEntity animal, Vec3 offset) {
        float length = animal.getBbWidth() * BODY_HALF_LENGTH;
        float width = animal.getBbWidth() * BODY_HALF_WIDTH;
        float yaw = (float) Mth.atan2(-offset.x, offset.z) - animal.yBodyRot * Mth.DEG_TO_RAD;
        float along = Mth.cos(yaw) * width;
        float across = Mth.sin(yaw) * length;
        return length * width / Mth.sqrt(along * along + across * across);
    }

    /** The same animal, a step closer to where the hand has to go now. */
    public Station follow(Station wanted, float step) {
        return new Station(this.motion, Mth.lerp(step, this.halfWidth, wanted.halfWidth),
                Mth.lerp(step, this.height, wanted.height), Mth.lerp(step, this.forward, wanted.forward));
    }
}
