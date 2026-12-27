package com.pipinha.society.mixin.compat;

import net.minecraft.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pigcart.particlerain.VersionUtil;

/**
 * Every weather particle asks for the FOV on every tick, and each answer fires ComputeFovModifierEvent
 * with all its listeners (one is a KubeJS script). One answer per 50 ms serves every particle.
 */
@Mixin(value = VersionUtil.class, remap = false)
public abstract class ParticleRainFovMixin {
    @Unique
    private static float society$fov;
    @Unique
    private static long society$fovUntil;

    @Inject(method = "getFOV", at = @At("HEAD"), cancellable = true)
    private static void society$reuseFov(CallbackInfoReturnable<Float> cir) {
        if (Util.getMillis() < society$fovUntil) {
            cir.setReturnValue(society$fov);
        }
    }

    @Inject(method = "getFOV", at = @At("RETURN"))
    private static void society$keepFov(CallbackInfoReturnable<Float> cir) {
        long now = Util.getMillis();
        if (now >= society$fovUntil) {
            society$fov = cir.getReturnValue();
            society$fovUntil = now + 50;
        }
    }
}
