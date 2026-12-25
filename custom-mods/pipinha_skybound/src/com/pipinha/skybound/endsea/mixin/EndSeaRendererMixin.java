package com.pipinha.skybound.endsea.mixin;

import com.pipinha.skybound.endsea.EndSeaGlow;
import dev.simulated_team.simulated.content.end_sea.EndSeaRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The sea of the void is only drawn by EndSeaGlow, over the finished image. */
@Mixin(value = EndSeaRenderer.class, remap = false)
public abstract class EndSeaRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void skybound$onlyOverFinishedImage(Camera camera, GameRenderer renderer, CallbackInfo info) {
        if (!EndSeaGlow.isDrawing()) {
            info.cancel();
        }
    }
}
