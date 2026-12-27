package com.pipinha.curiosfix.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

/**
 * Keeps worn pieces on the wearer's real pose. Punchy! Moves and the emotes only pose the player model, so
 * a piece that works out its own vanilla pose (or none) stays still while the body moves.
 */
public final class WornPose {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> LOGGED = new HashSet<>();

    private WornPose() {
    }

    /** Pushes a frame that follows the wearer's torso. Always pair with a popPose. */
    public static void pushBody(PoseStack poseStack, EntityModel<?> wearer, String piece) {
        poseStack.pushPose();
        if (wearer instanceof HumanoidModel<?> humanoid) {
            humanoid.body.translateAndRotate(poseStack);
            logOnce(piece);
        }
    }

    /** Places a part at an offset given in the torso's own frame, in model pixels. */
    public static void placeOnBody(ModelPart part, ModelPart body, float x, float y, float z) {
        Vector3f offset = new Quaternionf().rotationZYX(body.zRot, body.yRot, body.xRot)
                .transform(new Vector3f(x, y, z));
        part.setPos(body.x + offset.x, body.y + offset.y, body.z + offset.z);
    }

    /** A part with no cubes and the identity pose. */
    public static ModelPart emptyPart() {
        return new ModelPart(List.of(), Map.of());
    }

    public static void logOnce(String piece) {
        if (LOGGED.add(piece)) {
            LOGGER.info("[CuriosFix/Pose] {} follows the wearer's pose (first time)", piece);
        }
    }
}
