package com.pipinha.curiosfix.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.satisfy.beachparty.client.model.TrunksModel;

/** Beachparty's trunks work out their own walking legs; while gliding they take the wearer's. */
public final class GlideTrunks {

    private static final ModelPart REST_BODY = WornPose.emptyPart();
    private static final ModelPart REST_LEFT_LEG = leg(1.9F);
    private static final ModelPart REST_RIGHT_LEG = leg(-1.9F);

    private GlideTrunks() {
    }

    public static void follow(TrunksModel<?> trunks, EntityModel<?> wearer, LivingEntity entity, float time) {
        if (wearer instanceof HumanoidModel<?> humanoid && GlidePose.isPosed(entity, time)) {
            trunks.copyBody(humanoid.body, humanoid.leftLeg, humanoid.rightLeg);
            WornPose.logOnce("Trunks (paraglider)");
        }
    }

    /** Back to the mod's own pose, which only sets part of the leg rotation. */
    public static void rest(TrunksModel<?> trunks) {
        trunks.copyBody(REST_BODY, REST_LEFT_LEG, REST_RIGHT_LEG);
    }

    private static ModelPart leg(float x) {
        ModelPart part = WornPose.emptyPart();
        part.setPos(x, 12.0F, 0.0F);
        return part;
    }
}
