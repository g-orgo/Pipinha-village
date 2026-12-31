package com.pipinha.skybound.hook.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.skybound.hook.client.HangAnimator;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The yaw the body is drawn with, which Punchy Moves may have changed. Punchy Moves also skips the method of the player
 * renderer at times, but never this one.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class HangingRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"))
    private void pipinha$followHooks(LivingEntity entity, PoseStack stack, float age, float bodyYaw,
            float partial, float scale, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player) {
            HangAnimator.update(player, age, bodyYaw, partial);
        }
    }
}
