package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.CuriosArmorLayer;
import com.pipinha.curiosfix.client.ExtraHats;
import fonnymunkey.simplehats.client.hat.HatLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Simple Hats draws only the first visible Curios hat, so a second one was invisible. Draws them all. */
@Mixin(value = HatLayer.class, remap = false)
public abstract class SimpleHatsHatLayerMixin {

    @WrapOperation(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE",
                    target = "Lfonnymunkey/simplehats/client/hat/HatLayer;render(Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"))
    @SuppressWarnings("rawtypes")
    private void pipinha$drawEveryHat(HatLayer layer, ItemStack hat, PoseStack poseStack, MultiBufferSource buffer,
            int light, LivingEntity entity, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch, Operation<Void> original) {
        original.call(layer, hat, poseStack, buffer, light, entity, limbSwing, limbSwingAmount, partialTick,
                ageInTicks, netHeadYaw, headPitch);
        int index = 1;
        for (ItemStack extra : ExtraHats.after(entity, hat)) {
            float scale = CuriosArmorLayer.headScale(index++);
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            original.call(layer, extra, poseStack, buffer, light, entity, limbSwing, limbSwingAmount, partialTick,
                    ageInTicks, netHeadYaw, headPitch);
            poseStack.popPose();
        }
    }
}
