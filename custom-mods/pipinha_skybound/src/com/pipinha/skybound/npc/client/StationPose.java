package com.pipinha.skybound.npc.client;

import com.pipinha.skybound.npc.Station;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Puts an NPC to work at the block or animal it stands at. The poses here only move the arms, and leave the head alone:
 * it already looks where it should. The ones that use the whole body are in WorkPose.
 */
final class StationPose {
    // The player model is drawn at 15/16 of its size and its feet are at y 24, with y pointing down and -z forward.
    static final float MODEL_SCALE = 0.9375F;
    static final float FEET_Y = 24.0F;
    // The hand is not right under the shoulder joint, but a pixel to the outside.
    private static final float HAND_OFFSET = 1.0F;
    private static final float SHOULDER_REACH = 1.0F;

    private static final float STEER_SPEED = 0.05F;
    private static final float STEER_TURN = 0.8F;

    private static final float TEND_TICKS = 170.0F;
    private static final float TEND_BUSY = 0.7F;
    private static final float TEND_FADE = 0.06F;
    private static final float TEND_SPEED = 0.3F;
    private static final float TEND_MOVE = 1.2F;

    private StationPose() {
    }

    /** Blends the pose the model already has into the one of the station, where the NPC has been for atStation ticks. */
    static void apply(PlayerModel<?> model, Station station, float time, float atStation, float weight,
            boolean leftHanded, boolean toolInHand) {
        switch (station.motion()) {
            case STRIKE -> WorkPose.strike(atStation, leftHanded).apply(model, weight);
            case WORK -> WorkPose.work(station, atStation).apply(model, weight);
            // The animal gets the hand without the tool.
            case PET -> WorkPose.pet(station, atStation, leftHanded == toolInHand).apply(model, weight);
            case STEER, TEND, WATCH -> {
                // Straight torso and legs, so the shoulders are where the arms expect them.
                toRest(model.body, weight);
                toRest(model.leftLeg, weight);
                toRest(model.rightLeg, weight);
                switch (station.motion()) {
                    case STEER -> steer(model, station, time, weight);
                    case TEND -> tend(model, station, time, weight);
                    default -> watch(model, time, weight);
                }
            }
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    /** Small corrections of the course: one hand goes up the wheel while the other goes down. */
    private static void steer(PlayerModel<?> model, Station station, float time, float weight) {
        float turn = Mth.sin(time * STEER_SPEED) * Mth.sin(time * STEER_SPEED * 0.37F) * STEER_TURN;
        reach(model.rightArm, -1.0F, station, turn, 0.0F, weight);
        reach(model.leftArm, 1.0F, station, -turn, 0.0F, weight);
    }

    private static void tend(PlayerModel<?> model, Station station, float time, float weight) {
        float phase = Mth.frac(time / TEND_TICKS);
        float busy = smooth(phase / TEND_FADE) * smooth((TEND_BUSY - phase) / TEND_FADE);
        float move = Mth.sin(time * TEND_SPEED) * TEND_MOVE;
        // At rest the arms hang by the body, as they do between two tasks.
        toPose(model.rightArm, 0.0F, 0.0F, 0.05F, 0.0F, weight);
        toPose(model.leftArm, 0.0F, 0.0F, -0.05F, 0.0F, weight);
        reach(model.rightArm, -1.0F, station, move, -move * 0.5F, weight * busy);
        reach(model.leftArm, 1.0F, station, -move, move * 0.5F, weight * busy);
    }

    private static void watch(PlayerModel<?> model, float time, float weight) {
        float breath = Mth.sin(time * 0.07F) * 0.02F;
        toPose(model.rightArm, 0.45F + breath, 0.0F, -0.35F, 0.0F, weight);
        toPose(model.leftArm, 0.45F + breath, 0.0F, 0.35F, 0.0F, weight);
    }

    /** Points an arm at its side of the station. The side is -1 for the right arm and 1 for the left one. */
    private static void reach(ModelPart arm, float side, Station station, float up, float out, float weight) {
        PartPose rest = arm.getInitialPose();
        float x = side * ((station.halfWidth() + out) / MODEL_SCALE - HAND_OFFSET) - rest.x;
        float y = FEET_Y - (station.height() + up) / MODEL_SCALE - rest.y;
        float z = -station.forward() / MODEL_SCALE + SHOULDER_REACH;
        float length = Mth.sqrt(x * x + y * y + z * z);
        float xRot = (float) -Math.acos(y / length);
        float yRot = (float) Mth.atan2(-x, -z);
        toPose(arm, xRot, yRot, 0.0F, -SHOULDER_REACH, weight);
    }

    private static void toRest(ModelPart part, float weight) {
        PartPose rest = part.getInitialPose();
        blend(part, rest, rest.xRot, rest.yRot, rest.zRot, 0.0F, weight);
    }

    private static void toPose(ModelPart part, float xRot, float yRot, float zRot, float zShift, float weight) {
        blend(part, part.getInitialPose(), xRot, yRot, zRot, zShift, weight);
    }

    private static void blend(ModelPart part, PartPose rest, float xRot, float yRot, float zRot, float zShift,
            float weight) {
        place(part, new Vector3f(rest.x, rest.y, rest.z + zShift), xRot, yRot, zRot, weight);
    }

    static void place(ModelPart part, Vector3f joint, float xRot, float yRot, float zRot, float weight) {
        part.x = Mth.lerp(weight, part.x, joint.x);
        part.y = Mth.lerp(weight, part.y, joint.y);
        part.z = Mth.lerp(weight, part.z, joint.z);
        part.xRot = angle(weight, part.xRot, xRot);
        part.yRot = angle(weight, part.yRot, yRot);
        part.zRot = angle(weight, part.zRot, zRot);
        part.xScale = Mth.lerp(weight, part.xScale, 1.0F);
        part.yScale = Mth.lerp(weight, part.yScale, 1.0F);
        part.zScale = Mth.lerp(weight, part.zScale, 1.0F);
    }

    private static float angle(float weight, float from, float to) {
        return from + weight * (float) Math.IEEEremainder(to - from, Mth.TWO_PI);
    }

    static float smooth(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
