package com.pipinha.skybound.npc.client;

import com.pipinha.skybound.npc.Station;
import com.pipinha.skybound.npc.client.Curve.Ease;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The choreography of the trades, as the emotes do it (docs/animacoes-personagens.md): the body gets ready, acts, goes
 * a little past and settles, and the torso moves before the hand. Times in ticks since the NPC got to the station.
 */
final class WorkPose {
    // Where a hand that hangs by the body is.
    private static final float HANG_X = 6.5F;
    private static final float HANG_Y = 12.0F;

    // Up to a tall animal she stretches instead of bending over.
    private static final float STRETCH_LEAN = 12.0F;

    // One round of petting. The server lets the hearts out at tick 20 of each (WorkplaceGoal.PET_INTERVAL_TICKS).
    private static final float PET = 80.0F;
    private static final Curve PET_LIFT = new Curve(PET, 4.0F).to(6, 5.5F).to(13, -0.5F, Ease.IN).to(17, 0, Ease.OUT)
            .to(25, 0).to(29, 2.2F).to(33, 0, Ease.IN).to(41, 0).to(45, 2.2F).to(49, 0, Ease.IN).to(56, 0)
            .to(59, 2.6F, Ease.OUT).to(61, 0, Ease.IN).to(64, 2.6F, Ease.OUT).to(66, 0, Ease.IN).to(69, 0).to(80, 4.0F);
    private static final Curve PET_STROKE = new Curve(PET, -0.6F).to(13, -1).to(25, 1).to(33, -1).to(41, 1).to(49, -1)
            .to(56, 0.6F).to(66, 0).to(80, -0.6F);
    // How much of the reach the torso does: it pulls back to look at the animal between rounds.
    private static final Curve PET_REACH = new Curve(PET, 0.72F).to(4, 0.66F).to(12, 1.06F, Ease.OUT).to(18, 1)
            .to(66, 1).to(80, 0.72F);
    private static final Curve PET_HEAD = new Curve(PET, 7.0F).to(12, 2).to(24, -8, Ease.BACK).to(44, -5)
            .to(58, 6, Ease.BACK).to(80, 7);

    // Work with both hands: the right one leads, then the left one, then a look at how it is going.
    private static final float WORK = 130.0F;
    private static final Curve WORK_REACH = new Curve(WORK, 0.0F).to(6, -0.15F).to(18, 1.08F).to(24, 1)
            .to(90, 1).to(104, -0.1F).to(120, -0.05F).to(130, 0);
    private static final Curve WORK_RIGHT = new Curve(WORK, 0.0F).to(18, 0).to(27, 1).to(44, 1).to(52, 0.15F)
            .to(80, 0.15F).to(92, 0);
    private static final Curve WORK_LEFT = new Curve(WORK, 0.0F).to(18, 0).to(27, 0.15F).to(46, 0.15F).to(56, 1)
            .to(80, 1).to(92, 0);
    private static final Curve WORK_HEAD = new Curve(WORK, 0.0F).to(24, 5).to(48, 4).to(60, -5).to(88, -4)
            .to(104, 9, Ease.BACK).to(118, 8).to(130, 0);

    // Four hits and a rest in which the free hand wipes the forehead.
    private static final float STRIKE = 26.0F;
    private static final int STRIKES = 4;
    private static final float ROUND = STRIKE * (STRIKES + 2);
    private static final Curve TOOL = new Curve(STRIKE, -20.0F).to(3, -14).to(14, -116, Ease.OUT).to(15.5F, -118)
            .to(19.5F, -26, Ease.IN).to(21.5F, -38, Ease.OUT).to(26, -20);
    private static final Curve CHEST = new Curve(STRIKE, 4.0F).to(3, 7).to(13, -7, Ease.OUT).to(15, -8)
            .to(19.5F, 17, Ease.IN).to(26, 4, Ease.BACK);
    private static final Curve WIPE = new Curve(STRIKE * 2, 0.0F).to(6, 0).to(16, 1, Ease.BACK).to(32, 1).to(44, 0);

    private WorkPose() {
    }

    /** Strokes an animal of any height: bends down to a chicken, stretches up on tiptoe to a horse. */
    static BodyPose pet(Station station, float time, boolean rightWorks) {
        float side = rightWorks ? -1.0F : 1.0F;
        float y = StationPose.FEET_Y - station.height() / StationPose.MODEL_SCALE;
        float z = -station.forward() / StationPose.MODEL_SCALE;
        // 0 for an animal at the knee, 1 for one as tall as the shoulders.
        float tall = StationPose.smooth((station.height() - 13.0F) / 8.0F);
        float reach = PET_REACH.at(time);
        float stroke = PET_STROKE.at(time) * Mth.clamp(station.halfWidth(), 1.5F, 3.5F);
        float lift = PET_LIFT.at(time);

        BodyPose pose = new BodyPose();
        pose.drop = Mth.lerp(tall, 3.0F, -0.6F) * reach;
        pose.ahead = Mth.lerp(tall, 1.5F, 0.6F) * reach;
        pose.lean = (3.0F + BodyPose.leanToReach(side, y + 2.0F * tall, z, pose.drop, pose.ahead,
                Mth.lerp(tall, BodyPose.MAX_LEAN, STRETCH_LEAN))) * reach;
        // The shoulder of the hand at work goes ahead, and the torso follows the stroke.
        pose.twist = side * 5.0F - stroke * 1.2F;
        pose.tilt = stroke * 0.8F - side * 7.0F * tall * reach;
        // A high back takes the shoulder up too.
        if (rightWorks) {
            pose.rightShrug = 1.6F * tall * reach;
        } else {
            pose.leftShrug = 1.6F * tall * reach;
        }
        pose.headTilt = PET_HEAD.at(time) * -side;
        pose.nod = lift * -0.8F;

        // The way of the fur goes a little to the front too, and the hand leaves in an arc.
        hand(pose, rightWorks).set(side + stroke, y - lift, z + 0.5F * stroke + 0.35F * Math.max(lift, 0.0F));
        // The other hand leans on the knee ahead, or on the side of an animal that is tall enough.
        float knee = 1.0F - tall;
        hand(pose, !rightWorks).set(-side * Mth.lerp(tall, 4.0F, 4.5F),
                Mth.lerp(knee, y + 4.5F - 0.4F * stroke, 17.0F),
                Mth.lerp(knee, z + 1.0F, -6.0F - pose.ahead));
        return pose;
    }

    /** Both hands busy on top of a block. */
    static BodyPose work(Station station, float time) {
        float y = StationPose.FEET_Y - station.height() / StationPose.MODEL_SCALE;
        float z = -station.forward() / StationPose.MODEL_SCALE;
        float gap = station.halfWidth() / StationPose.MODEL_SCALE;
        float reach = WORK_REACH.at(time);
        float near = Mth.clamp(reach, 0.0F, 1.0F);
        float right = WORK_RIGHT.at(time);
        float left = WORK_LEFT.at(time);
        float turn = time * 0.42F;

        BodyPose pose = new BodyPose();
        pose.drop = StationPose.smooth((14.0F - station.height()) / 6.0F) * 2.0F * near;
        pose.ahead = 0.8F * reach;
        pose.lean = 6.0F * reach + BodyPose.leanToReach(gap, y, z, pose.drop, pose.ahead,
                BodyPose.MAX_LEAN) * reach
                + (right + left) * Mth.sin(turn - 0.6F) * 1.5F;
        pose.twist = (left - right) * 7.0F * near;
        pose.tilt = (left - right) * 2.5F * near + (1.0F - near) * 2.0F;
        pose.headTilt = WORK_HEAD.at(time);
        // Circles on the block with the hand that leads, while the other one holds.
        pose.rightHand.set(-gap + right * Mth.sin(turn) * 2.0F, y - right * 0.8F * (1.0F + Mth.sin(turn * 2.0F)),
                z + right * Mth.cos(turn) * 1.6F);
        pose.leftHand.set(gap - left * Mth.sin(turn) * 2.0F, y - left * 0.8F * (1.0F + Mth.sin(turn * 2.0F)),
                z + left * Mth.cos(turn) * 1.6F);
        // Between two tasks the arms hang by the body.
        pose.rightHand.lerp(new Vector3f(-HANG_X, HANG_Y, 0.5F), 1.0F - near);
        pose.leftHand.lerp(new Vector3f(HANG_X, HANG_Y, -1.5F), 1.0F - near);
        return pose;
    }

    /** The tool in the main hand hits the block with the weight of the torso behind it. */
    static BodyPose strike(float time, boolean leftHanded) {
        float side = leftHanded ? 1.0F : -1.0F;
        float round = Mth.positiveModulo(time, ROUND);
        boolean resting = round >= STRIKE * STRIKES;
        float wipe = resting ? WIPE.at(round - STRIKE * STRIKES) : 0.0F;
        float swing = resting ? 0.0F : round;
        float angle = TOOL.at(swing) * Mth.DEG_TO_RAD;
        float chest = CHEST.at(swing);

        BodyPose pose = new BodyPose();
        pose.lean = Mth.lerp(wipe, chest, -5.0F);
        pose.twist = side * (chest - 4.0F) * 0.8F;
        pose.drop = Math.max(0.0F, chest - 4.0F) * 0.13F;
        pose.ahead = (chest - 4.0F) * 0.08F;
        pose.nod = wipe * 10.0F;
        pose.headTilt = side * wipe * 8.0F;
        // The hands go around the shoulders, which the lean takes along.
        float lean = pose.lean * Mth.DEG_TO_RAD;
        float shoulderY = 12.0F + pose.drop - 10.0F * Mth.cos(lean);
        float shoulderZ = -pose.ahead - 10.0F * Mth.sin(lean);
        hand(pose, !leftHanded).set(side * 5.0F, shoulderY + 9.5F * Mth.cos(angle), shoulderZ + 9.5F * Mth.sin(angle));
        float counter = -8.0F - chest * 1.4F;
        float free = Mth.lerp(wipe, counter, -140.0F) * Mth.DEG_TO_RAD;
        hand(pose, leftHanded).set(-side * Mth.lerp(wipe, 6.5F, 1.0F), shoulderY + 9.5F * Mth.cos(free),
                shoulderZ + 9.5F * Mth.sin(free));
        return pose;
    }

    private static Vector3f hand(BodyPose pose, boolean right) {
        return right ? pose.rightHand : pose.leftHand;
    }
}
