package com.pipinha.skybound.hook.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The whole body of a player hanging by one hand from the chain of a hook, as in docs/animacoes-personagens.md. Hanging
 * still is posed here; moving along the chain is the pose of the ropes, taken from {@link #ride}.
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

    /** 1 when the left hand holds the chain, -1 for the right one. */
    float side = 1.0F;
    float time;
    /** Where the chain is from the shoulder. Unit length. */
    final Vector3f grip = new Vector3f(0.0F, -1.0F, 0.0F);
    /** 1 moving along the chain, 0 hanging still. */
    float moving;
    /** 1 while the free hand attacks, uses or aims, and keeps the pose the game gave it. */
    float busy;
    boolean holdsItem;
    float attack;

    private final Limb head = new Limb();
    private final Limb body = new Limb();
    private final Limb rightArm = new Limb();
    private final Limb leftArm = new Limb();
    private final Limb rightLeg = new Limb();
    private final Limb leftLeg = new Limb();

    /** Where the ropes put a part of the body. */
    private static final class Limb {
        final Vector3f position = new Vector3f();
        final Quaternionf rotation = new Quaternionf();

        void take(ModelPart part) {
            this.position.set(part.x, part.y, part.z);
            this.rotation.rotationZYX(part.zRot, part.yRot, part.xRot);
        }
    }

    /** Takes the pose of the ropes from a model that has just been given it. */
    void ride(PlayerModel<?> model) {
        this.head.take(model.head);
        this.body.take(model.body);
        this.rightArm.take(model.rightArm);
        this.leftArm.take(model.leftArm);
        this.rightLeg.take(model.rightLeg);
        this.leftLeg.take(model.leftLeg);
    }

    /** Where the palm on the chain ended up. */
    Vector3f apply(PlayerModel<?> model, float weight, float headYaw, float headPitch) {
        float sway = Mth.sin(this.time * SWAY);
        float nod = Mth.sin(this.time * NOD);

        float lean = 2.5F * nod - 4.0F;
        // The shoulder of the hand on the chain is the high one, and the hip hangs under it.
        float tilt = -this.side * 8.0F + sway * 3.5F;
        float twist = this.side * 6.0F + this.side * 12.0F * Mth.sin(Mth.sqrt(this.attack) * Mth.TWO_PI);
        Quaternionf torso = new Quaternionf().rotationZYX(tilt * Mth.DEG_TO_RAD, twist * Mth.DEG_TO_RAD,
                lean * Mth.DEG_TO_RAD);
        Vector3f waist = new Vector3f(this.side * 0.5F * sway, WAIST_Y + 0.4F * nod, 0.0F);

        Vector3f neck = at(torso, waist, 0.0F, 0.0F);
        this.place(model.body, this.body, new Vector3f(neck), new Quaternionf(torso), weight);
        float late = 1.8F * Mth.sin(this.time * NOD - 0.6F);
        this.place(model.head, this.head, neck, turn(headPitch + late, headYaw, 0.3F * tilt), weight);

        boolean left = this.side > 0.0F;
        ModelPart holding = left ? model.leftArm : model.rightArm;
        this.place(holding, left ? this.leftArm : this.rightArm,
                at(torso, waist, this.side * SHOULDER_X, SHOULDER_Y).add(new Vector3f(this.grip).mul(1.6F)),
                this.aim(this.grip), weight);

        this.freeArm(left ? model.rightArm : model.leftArm, left ? this.rightArm : this.leftArm, torso, waist, lean,
                weight);

        this.leg(model.rightLeg, this.rightLeg, -1.0F, torso, waist, lean, tilt, weight);
        this.leg(model.leftLeg, this.leftLeg, 1.0F, torso, waist, lean, tilt, weight);

        return new Quaternionf().rotationZYX(holding.zRot, holding.yRot, holding.xRot)
                .transform(new Vector3f(this.side * HAND_OFFSET, PALM, 0.0F))
                .add(holding.x, holding.y, holding.z);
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

    private void freeArm(ModelPart arm, Limb riding, Quaternionf torso, Vector3f waist, float lean, float weight) {
        Vector3f shoulder = at(torso, waist, -this.side * SHOULDER_X, SHOULDER_Y);
        float swing = lean * 0.5F + 5.0F * Mth.sin(this.time * SWAY - 0.8F) - (this.holdsItem ? 18.0F : 0.0F);
        float out = 8.0F + 2.0F * Mth.sin(this.time * NOD);
        Quaternionf relaxed = turn(swing, 0.0F, this.side * out);
        this.towardRide(riding, shoulder, relaxed);
        if (this.busy > 0.0F) {
            relaxed.slerp(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot), this.busy);
            Vector3f moved = new Vector3f(arm.x + this.side * SHOULDER_X, arm.y - SHOULDER_Y, arm.z);
            shoulder.add(moved.mul(this.busy));
        }
        place(arm, shoulder, relaxed, weight);
    }

    private void leg(ModelPart leg, Limb riding, float legSide, Quaternionf torso, Vector3f waist, float lean,
            float tilt, float weight) {
        boolean first = legSide != this.side;
        float swing = lean * 0.35F + (first ? 8.0F : -9.0F)
                + 5.0F * Mth.sin(this.time * SWAY - (first ? 1.0F : 1.6F));
        this.place(leg, riding, at(torso, waist, legSide * HIP_HALF_WIDTH, 12.0F),
                turn(swing, 0.0F, 0.45F * tilt - legSide * 3.0F), weight);
    }

    private void place(ModelPart part, Limb riding, Vector3f position, Quaternionf rotation, float weight) {
        this.towardRide(riding, position, rotation);
        place(part, position, rotation, weight);
    }

    private void towardRide(Limb riding, Vector3f position, Quaternionf rotation) {
        if (this.moving > 0.0F) {
            position.lerp(riding.position, this.moving);
            rotation.slerp(riding.rotation, this.moving);
        }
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
