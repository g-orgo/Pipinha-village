package com.pipinha.cinematictoms.mixin.ship;

import com.pipinha.cinematictoms.ship.ShipScene;
import dev.dyslexic.cinematic.client.SceneRenderer;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SceneRenderer.class, remap = false)
public abstract class SceneRendererShipMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void pipinha$aboard(RenderLevelStageEvent event, CallbackInfo ci) {
        if (ShipScene.render(event)) ci.cancel();
    }
}
