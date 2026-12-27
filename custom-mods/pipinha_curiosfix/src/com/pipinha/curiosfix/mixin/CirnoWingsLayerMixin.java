package com.pipinha.curiosfix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.WornPose;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Youkai's Homecoming draws Cirno's wings on a torso that never moves. They now follow the wearer's. */
@Pseudo
@Mixin(targets = "dev.xkmc.youkaishomecoming.content.client.model.CirnoWingsLayer")
public abstract class CirnoWingsLayerMixin {

    private static final String RENDER =
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void pipinha$pushBody(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch, CallbackInfo ci) {
        EntityModel<?> wearer = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        WornPose.pushBody(poseStack, wearer, "CirnoWingsLayer");
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void pipinha$popBody(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch, CallbackInfo ci) {
        poseStack.popPose();
    }
}
