package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.WornPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Beachparty's rubber ring models push the ring to the waist before turning it with the torso, so it swings
 * away from the body when worn in the chest slot. The torso's pose is applied first now. The crouch offset
 * goes too: it looked at the local player, whoever was wearing the ring, and the torso already carries it.
 */
@Pseudo
@Mixin(targets = {
        "net.satisfy.beachparty.client.model.RubberRingColoredModel",
        "net.satisfy.beachparty.client.model.RubberRingAxolotlModel",
        "net.satisfy.beachparty.client.model.RubberRingPelicanModel"
})
public abstract class RubberRingModelMixin {

    @Shadow(remap = false)
    @Final
    private ModelPart rubber_ring;

    /** The torso's pose in the chest slot; null in the Curios renderers, which bring their own frame. */
    @Unique
    private ModelPart pipinha$body;

    @Inject(method = "copyBody", at = @At("TAIL"))
    private void pipinha$rememberBody(ModelPart body, ModelPart leftArm, ModelPart rightArm, CallbackInfo ci) {
        if (pipinha$body == null) {
            pipinha$body = WornPose.emptyPart();
        }
        pipinha$body.copyFrom(body);
        rubber_ring.copyFrom(WornPose.emptyPart());
        WornPose.logOnce("RubberRing (chest slot)");
    }

    @ModifyExpressionValue(method = "renderToBuffer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getPose()Lnet/minecraft/world/entity/Pose;"))
    private Pose pipinha$crouchComesFromBody(Pose pose) {
        return Pose.STANDING;
    }

    @WrapOperation(method = "renderToBuffer", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void pipinha$bodyFirst(PoseStack poseStack, float x, float y, float z, Operation<Void> original) {
        if (pipinha$body != null) {
            pipinha$body.translateAndRotate(poseStack);
        }
        original.call(poseStack, x, y, z);
    }
}
