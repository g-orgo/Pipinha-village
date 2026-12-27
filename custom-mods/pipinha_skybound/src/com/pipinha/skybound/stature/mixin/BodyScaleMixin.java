package com.pipinha.skybound.stature.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.stature.client.Stature;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the body, with all it wears and holds, at the height of its owner. */
@Mixin(LivingEntityRenderer.class)
public abstract class BodyScaleMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale("
                            + "Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V"))
    private void skybound$scaleBody(LivingEntity entity, float yaw, float partial, PoseStack stack,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        Stature.scaleBody(entity, stack);
    }
}
