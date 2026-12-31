package com.pipinha.skybound.npc.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A pose of the whole body: the torso bends at the hip, the head and shoulders go with it, the hands reach a point and
 * the feet stay on the floor. Angles in degrees; pixels of the model, with y pointing down from the neck and -z forward.
 */
final class BodyPose {
    private static final float HIP_Y = 12.0F;
    private static final float LEG = 12.0F;
    private static final float HIP_HALF_WIDTH = 1.9F;
    private static final float SHOULDER_X = 5.0F;
    private static final float SHOULDER_UP = 10.0F;
    // From the shoulder joint to the palm. The hand is a pixel to the outside of the joint.
    private static final float PALM = 9.5F;
    private static final float HAND_OFFSET = 1.0F;
    static final float MAX_LEAN = 62.0F;
    private static final int LEAN_STEPS = 10;

    /** Bends forward, turns to the right of the NPC and leans to its left side. */
    float lean;
    float twist;
    float tilt;
    /** How far the hip goes down (up on tiptoe when negative) and forward. */
    float drop;
    float ahead;
    /** Added to where the head already looks. */
    float nod;
    float headTilt;
    /** How far each shoulder goes up, for a hand that has to get higher. */
    float rightShrug;
    float leftShrug;
    final Vector3f rightHand = new Vector3f();
    final Vector3f leftHand = new Vector3f();

    /** The lean that brings a hand to a point in front of the body: 0 when it is close enough already, or the most. */
    static float leanToReach(float x, float y, float z, float drop, float ahead, float most) {
        float low = 0.0F;
        float high = most;
        for (int i = 0; i < LEAN_STEPS; i++) {
            float middle = (low + high) / 2.0F;
            float angle = middle * Mth.DEG_TO_RAD;
            float up = y - (HIP_Y + drop - SHOULDER_UP * Mth.cos(angle));
            float forward = z + ahead + SHOULDER_UP * Mth.sin(angle);
            float side = Math.abs(x) - SHOULDER_X;
            if (side * side + up * up + forward * forward > PALM * PALM) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    void apply(PlayerModel<?> model, float weight) {
        Quaternionf torso = new Quaternionf().rotationZYX(this.tilt * Mth.DEG_TO_RAD, this.twist * Mth.DEG_TO_RAD,
                this.lean * Mth.DEG_TO_RAD);
        Vector3f neck = this.fromHip(torso, 0.0F, HIP_Y);
        StationPose.place(model.body, neck, this.lean * Mth.DEG_TO_RAD, this.twist * Mth.DEG_TO_RAD,
                this.tilt * Mth.DEG_TO_RAD, weight);
        // The head keeps looking where the game says, from where the torso takes it.
        StationPose.place(model.head, neck, model.head.xRot + this.nod * Mth.DEG_TO_RAD, model.head.yRot,
                this.headTilt * Mth.DEG_TO_RAD, weight);
        aim(model.rightArm, this.fromHip(torso, -SHOULDER_X, SHOULDER_UP + this.rightShrug), this.rightHand, -1.0F, weight);
        aim(model.leftArm, this.fromHip(torso, SHOULDER_X, SHOULDER_UP + this.leftShrug), this.leftHand, 1.0F, weight);
        this.stand(model.rightLeg, -HIP_HALF_WIDTH, 1.0F, weight);
        this.stand(model.leftLeg, HIP_HALF_WIDTH, -1.0F, weight);
    }

    private Vector3f fromHip(Quaternionf torso, float x, float up) {
        return torso.transform(new Vector3f(x, -up, 0.0F)).add(0.0F, HIP_Y + this.drop, -this.ahead);
    }

    /** Legs have no knees: the hip only goes down with one foot ahead and the other behind, both on the floor. */
    private void stand(ModelPart leg, float x, float back, float weight) {
        float open = (float) Math.acos(Mth.clamp(1.0F - Math.max(this.drop, 0.0F) / LEG, 0.0F, 1.0F));
        StationPose.place(leg, new Vector3f(x, HIP_Y + this.drop, -this.ahead), open * back, 0.0F, 0.0F, weight);
    }

    /** The shortest swing from the hanging arm to the point, so the arm never flips around itself on the way. */
    private static void aim(ModelPart arm, Vector3f shoulder, Vector3f hand, float side, float weight) {
        Vector3f way = hand.sub(shoulder, new Vector3f());
        Vector3f turn = new Quaternionf().rotationTo(new Vector3f(side * HAND_OFFSET, PALM, 0.0F), way)
                .getEulerAnglesZYX(new Vector3f());
        StationPose.place(arm, shoulder, turn.x, turn.y, turn.z, weight);
    }
}
