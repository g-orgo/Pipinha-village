package com.pipinha.skybound.stature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.stature.client.Stature;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The name hangs from the hitbox, so without this Ace's head would go into it. */
@Mixin(EntityRenderer.class)
public abstract class NameTagHeightMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;renderNameTag("
                    + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/network/chat/Component;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V"))
    private void skybound$moveNameTag(EntityRenderer<?> self, Entity entity, Component name, PoseStack stack,
            MultiBufferSource buffers, int light, float partial, Operation<Void> original) {
        float offset = Stature.nameTagOffset(entity);
        if (offset == 0.0F) {
            original.call(self, entity, name, stack, buffers, light, partial);
            return;
        }
        stack.pushPose();
        stack.translate(0.0F, offset, 0.0F);
        original.call(self, entity, name, stack, buffers, light, partial);
        stack.popPose();
    }
}
