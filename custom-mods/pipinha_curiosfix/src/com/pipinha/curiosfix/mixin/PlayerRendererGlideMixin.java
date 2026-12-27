package com.pipinha.curiosfix.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.GlidePose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leans a gliding player, and everything worn, towards where it moves. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererGlideMixin {

    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("RETURN"))
    private void pipinha$leanGlide(AbstractClientPlayer player, PoseStack poseStack, float ageInTicks, float bodyYaw,
            float partialTick, float scale, CallbackInfo ci) {
        GlidePose.lean(player, poseStack, ageInTicks, bodyYaw);
    }
}
