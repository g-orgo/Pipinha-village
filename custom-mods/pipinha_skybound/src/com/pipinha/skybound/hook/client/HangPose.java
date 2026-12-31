package com.pipinha.skybound.hook.client;

import com.pipinha.skybound.npc.client.Curve;
import com.pipinha.skybound.npc.client.Curve.Ease;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The whole body of a player hanging by one hand from the chain of a hook, as in docs/animacoes-personagens.md.
 * Angles in degrees; pixels of the model, with +x to the left of the player, y pointing down from the neck and -z
 * forward. The other hand is left to whatever the player does with it.
 */
final class HangPose {
    private static final float WAIST_Y = 6.0F;
    private static final float HIP_HALF_WIDTH = 1.9F;
    private static final float SHOULDER_X = 5.0F;
    private static final float SHOULDER_Y = 2.0F;
    private static final float PALM = 9.5F;
    private static final float HAND_OFFSET = 1.0F;
    private static final float SWAY = 0.075F;
    private static final float NOD = 0.052F;

    // One pull toward the hook: the arm winds down a little, reaches past the grip, holds it, and hauls the body.
    /** How far the arm has gone from the chain to the hip. */
    private static final Curve PULL_ARM = new Curve(1.0F, 0.42F)
            .to(0.12F, 0.5F).to(0.42F, 0.0F, Ease.OUT).to(0.6F, 0.0F).to(0.92F, 0.46F).to(1.0F, 0.42F);
    private static final Curve PULL_SHOULDER = new Curve(1.0F, 0.5F)
            .to(0.12F, 0.0F).to(0.42F, 4.5F, Ease.OUT).to(0.6F, 3.0F).to(0.92F, 0.5F).to(1.0F, 0.5F);
    private static final Curve PULL_TWIST = new Curve(1.0F, -10.0F)
            .to(0.12F, -13.0F).to(0.45F, 18.0F, Ease.BACK).to(0.6F, 16.0F).to(0.94F, -12.0F).to(1.0F, -10.0F);
    private static final Curve PULL_LEAN = new Curve(1.0F, 7.0F)
            .to(0.12F, 9.0F).to(0.45F, -5.0F).to(0.6F, -5.0F).to(0.94F, 9.0F, Ease.BACK).to(1.0F, 7.0F);
    private static final Curve PULL_LEGS = new Curve(1.0F, 16.0F)
            .to(0.12F, 18.0F).to(0.45F, -16.0F).to(0.6F, -14.0F).to(0.94F, 19.0F, Ease.BACK).to(1.0F, 16.0F);
    private static final Curve PULL_RISE = new Curve(1.0F, 1.2F)
            .to(0.12F, 0.9F).to(0.45F, -1.0F).to(0.6F, -1.0F).to(0.92F, 1.6F, Ease.OUT).to(1.0F, 1.2F);

    // One length of chain let out: a short grip closer to the body, and the weight takes the arm straight again.
    private static final Curve SLIP_ARM = new Curve(1.0F, 0.0F)
            .to(0.3F, 0.26F, Ease.OUT).to(0.42F, 0.26F).to(0.92F, 0.0F).to(1.0F, 0.0F);
    private static final Curve SLIP_TWIST = new Curve(1.0F, 12.0F)
            .to(0.3F, -3.0F).to(0.42F, -3.0F).to(0.92F, 14.0F, Ease.BACK).to(1.0F, 12.0F);
    private static final Curve SLIP_LEAN = new Curve(1.0F, 0.0F)
            .to(0.3F, 6.0F).to(0.42F, 6.0F).to(0.92F, -3.0F, Ease.BACK).to(1.0F, 0.0F);
    private static final Curve SLIP_LEGS = new Curve(1.0F, 0.0F)
            .to(0.3F, 11.0F).to(0.42F, 11.0F).to(0.92F, -7.0F, Ease.BACK).to(1.0F, 0.0F);
    /** The head and the second leg answer this much of a cycle later. */
    private static final float HEAD_LATE = 0.22F;
    private static final float LEG_LATE = 0.1F;

    /** 1 when the left hand holds the chain, -1 for the right one. */
    float side = 1.0F;
    float time;
    /** Where the chain is from the shoulder. Unit length. */
    final Vector3f grip = new Vector3f(0.0F, -1.0F, 0.0F);
    /** 1 moving to where the player looks, -1 moving away from it, 0 hanging still. */
    float move;
    /** Pulls or slips done so far, in cycles. */
    float phase;
    /** 1 while the hook reels the player in, too fast for the hand to do anything but hold on. */
    float reel;
    /** Where the reeling goes. Unit length. */
    final Vector3f way = new Vector3f(0.0F, -1.0F, 0.0F);
    /** 1 while the free hand attacks, uses or aims, and keeps the pose the game gave it. */
    float busy;
    boolean holdsItem;
    float attack;

    /** Where the palm on the chain ended up. */
    Vector3f apply(PlayerModel<?> model, float weight, float headYaw, float headPitch) {
        float walking = 1.0F - this.reel;
        float forward = Math.max(this.move, 0.0F) * walking;
        float back = Math.max(-this.move, 0.0F) * walking;
        float still = (1.0F - Math.abs(this.move)) * walking;
        float sway = Mth.sin(this.time * SWAY);
        float nod = Mth.sin(this.time * NOD);

        float lean = still * (2.5F * nod - 4.0F)
                + forward * (12.0F + PULL_LEAN.at(this.phase))
                + back * (SLIP_LEAN.at(this.phase) - 14.0F)
                + this.reel * -this.way.z * (this.way.z < 0.0F ? 52.0F : 28.0F);
        // The shoulder of the hand on the chain is the high one, and the hip hangs under it.
        float tilt = -this.side * (8.0F - 4.0F * this.reel) + sway * (1.5F + 2.0F * still)
                + this.reel * 30.0F * this.way.x;
        float twist = this.side * (6.0F * still + forward * PULL_TWIST.at(this.phase)
                + back * SLIP_TWIST.at(this.phase) + 8.0F * this.reel)
                + this.side * 12.0F * Mth.sin(Mth.sqrt(this.attack) * Mth.TWO_PI);
        Quaternionf torso = new Quaternionf().rotationZYX(tilt * Mth.DEG_TO_RAD, twist * Mth.DEG_TO_RAD,
                lean * Mth.DEG_TO_RAD);
        Vector3f waist = new Vector3f(this.side * 0.5F * sway, WAIST_Y + 0.4F * nod * still
                - forward * PULL_RISE.at(this.phase), 0.0F);

        Vector3f neck = at(torso, waist, 0.0F, 0.0F);
        place(model.body, neck, torso, weight);
        float late = -0.4F * forward * PULL_LEAN.at(this.phase - HEAD_LATE)
                - 0.4F * back * SLIP_LEAN.at(this.phase - HEAD_LATE)
                + still * 1.8F * Mth.sin(this.time * NOD - 0.6F);
        place(model.head, neck, turn(headPitch + late, headYaw, 0.3F * tilt), weight);

        float slide = forward * PULL_ARM.at(this.phase) + back * SLIP_ARM.at(this.phase);
        float stretch = 1.6F * still + 1.6F * back + 3.5F * this.reel + forward * PULL_SHOULDER.at(this.phase);
        Vector3f hold = this.arm(slide);
        ModelPart holding = this.side > 0.0F ? model.leftArm : model.rightArm;
        place(holding, at(torso, waist, this.side * SHOULDER_X, SHOULDER_Y).add(new Vector3f(hold).mul(stretch)),
                this.aim(hold), weight);

        this.freeArm(this.side > 0.0F ? model.rightArm : model.leftArm, torso, waist, lean, forward, back, still,
                weight);

        float trail = lean * (0.35F + 0.7F * this.reel)
                - 14.0F * this.reel * Math.max(this.way.y, 0.0F);
        this.leg(model.rightLeg, -1.0F, torso, waist, trail, tilt, forward, back, still, weight);
        this.leg(model.leftLeg, 1.0F, torso, waist, trail, tilt, forward, back, still, weight);

        return new Quaternionf().rotationZYX(holding.zRot, holding.yRot, holding.xRot)
                .transform(new Vector3f(this.side * HAND_OFFSET, PALM, 0.0F))
                .add(holding.x, holding.y, holding.z);
    }

    /** From the chain down in front of the body to the hip, which is the way a rope is hauled. */
    private Vector3f arm(float slide) {
        float left = 1.0F - slide;
        Vector3f hip = new Vector3f(this.side * 0.3F, 0.85F, -0.45F);
        Vector3f front = new Vector3f(this.side * 0.2F, 0.0F, -1.0F);
        return new Vector3f(this.grip).mul(left * left)
                .add(front.mul(2.2F * left * slide))
                .add(hip.mul(slide * slide)).normalize();
    }

    /**
     * Two turns, down to up-forward and from there to the chain: a single one has no fixed way to an arm straight up,
     * and would spin the arm around itself.
     */
    private Quaternionf aim(Vector3f hold) {
        Vector3f hanging = new Vector3f(this.side * HAND_OFFSET, PALM, 0.0F);
        Vector3f raised = new Vector3f(this.side * 0.3F, -0.6F, -0.75F);
        return new Quaternionf().rotationTo(raised, hold).mul(new Quaternionf().rotationTo(hanging, raised));
    }

    private void freeArm(ModelPart arm, Quaternionf torso, Vector3f waist, float lean, float forward, float back,
            float still, float weight) {
        Vector3f shoulder = at(torso, waist, -this.side * SHOULDER_X, SHOULDER_Y);
        float swing = lean * 0.5F + still * 5.0F * Mth.sin(this.time * SWAY - 0.8F)
                - forward * 0.9F * PULL_LEGS.at(this.phase - LEG_LATE)
                - back * 12.0F + this.reel * 16.0F - (this.holdsItem ? 18.0F : 0.0F);
        float out = 8.0F + 18.0F * back + 6.0F * forward + 6.0F * this.reel + 2.0F * Mth.sin(this.time * NOD);
        Quaternionf relaxed = turn(swing, 0.0F, this.side * out);
        if (this.busy > 0.0F) {
            relaxed.slerp(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot), this.busy);
            Vector3f moved = new Vector3f(arm.x + this.side * SHOULDER_X, arm.y - SHOULDER_Y, arm.z);
            shoulder.add(moved.mul(this.busy));
        }
        place(arm, shoulder, relaxed, weight);
    }

    private void leg(ModelPart leg, float legSide, Quaternionf torso, Vector3f waist, float trail, float tilt,
            float forward, float back, float still, float weight) {
        boolean first = legSide != this.side;
        float cycle = first ? this.phase : this.phase - LEG_LATE;
        float amount = first ? 1.0F : 0.75F;
        float swing = trail
                + still * ((first ? 8.0F : -9.0F) + 5.0F * Mth.sin(this.time * SWAY - (first ? 1.0F : 1.6F)))
                + forward * amount * PULL_LEGS.at(cycle)
                + back * ((first ? -14.0F : -22.0F) + amount * SLIP_LEGS.at(cycle))
                + this.reel * legSide * 5.0F * Mth.sin(this.time * 0.45F);
        place(leg, at(torso, waist, legSide * HIP_HALF_WIDTH, 12.0F),
                turn(swing, 0.0F, 0.45F * tilt - legSide * 3.0F), weight);
    }

    private static Vector3f at(Quaternionf torso, Vector3f waist, float x, float y) {
        return torso.transform(new Vector3f(x, y - WAIST_Y, 0.0F)).add(waist);
    }

    private static Quaternionf turn(float x, float y, float z) {
        return new Quaternionf().rotationZYX(z * Mth.DEG_TO_RAD, y * Mth.DEG_TO_RAD, x * Mth.DEG_TO_RAD);
    }

    private static void place(ModelPart part, Vector3f position, Quaternionf rotation, float weight) {
        // Through the matrix: the angles JOML reads from a quaternion are wrong for an arm far out to the side.
        Matrix3f turned = new Matrix3f().rotation(
                new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).slerp(rotation, weight));
        part.setPos(Mth.lerp(weight, part.x, position.x), Mth.lerp(weight, part.y, position.y),
                Mth.lerp(weight, part.z, position.z));
        part.setRotation((float) Mth.atan2(turned.m12, turned.m22), (float) Math.asin(Mth.clamp(-turned.m02, -1.0F, 1.0F)),
                (float) Mth.atan2(turned.m01, turned.m00));
    }
}
