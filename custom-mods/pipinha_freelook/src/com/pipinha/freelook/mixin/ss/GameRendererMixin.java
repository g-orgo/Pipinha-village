package com.pipinha.freelook.mixin.ss;

import com.pipinha.freelook.shoulder.ShoulderRide;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sable turns the player with the deck at the start of renderLevel: measured around it, for the camera. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void pipinha$beginFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        ShoulderRide.beginFrame();
    }

    @Inject(
            method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V"))
    private void pipinha$followDeck(DeltaTracker deltaTracker, CallbackInfo ci) {
        ShoulderRide.followDeck();
    }
}
