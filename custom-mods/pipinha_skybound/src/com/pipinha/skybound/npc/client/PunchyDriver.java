package com.pipinha.skybound.npc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import punchymoves.client.PlayerAnimationEngine;
import punchymoves.client.PlayerPoseState;
import punchymoves.client.animation.LocomotionController;
import punchymoves.client.render.AvatarRenderStateTracker;
import punchymoves.client.render.HeldItemAnimation;
import punchymoves.client.render.PlayerModelRoot;

/** Every call to Punchy Moves. Only loaded when the mod is present. */
final class PunchyDriver {
    private PunchyDriver() {
    }

    /** The turn in place of a player: the body waits for the head and then follows it with steps. */
    static float bodyYaw(AbstractClientPlayer player, PlayerModel<?> model, float partial) {
        AvatarRenderStateTracker.captureTime(player, partial);
        PlayerPoseState state = AvatarRenderStateTracker.stateFor(player, model, partial);
        state.bodyRot = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        PlayerAnimationEngine.prepareStationaryTurning(player, state, partial);
        return state.bodyRot;
    }

    static void pose(AbstractClientPlayer player, PlayerModel<?> model, float partial, float headYaw, float pitch) {
        AvatarRenderStateTracker.captureTime(player, partial);
        PlayerAnimationEngine.apply(player, model, partial, headYaw, pitch);
    }

    static void straighten(PlayerModel<?> model, float weight) {
        ModelPart root = PlayerModelRoot.root(model);
        float kept = 1.0F - weight;
        root.setPos(root.x * kept, root.y * kept, root.z * kept);
        root.setRotation(root.xRot * kept, root.yRot * kept, root.zRot * kept);
    }

    static void moveItem(AbstractClientPlayer player, PoseStack stack, boolean leftHand, float weight) {
        LocomotionController.ItemPose pose =
                PlayerAnimationEngine.avatarItemPose(player, leftHand ? "left_item" : "right_item");
        HeldItemAnimation.apply(stack, new LocomotionController.ItemPose(
                new Vector3f(pose.position()).mul(weight),
                new Vector3f(pose.rotation()).mul(weight),
                new Vector3f(1.0F).lerp(pose.scale(), weight)));
    }
}
