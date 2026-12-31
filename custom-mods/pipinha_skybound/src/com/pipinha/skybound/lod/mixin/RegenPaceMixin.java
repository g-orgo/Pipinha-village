package com.pipinha.skybound.lod.mixin;

import com.seibel.distanthorizons.core.file.fullDatafile.V2.FullDataUpdatePropagatorV2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While every nearest section is already being generated, the regen loop repeats the same database query without a
 * pause and keeps a whole core busy. This runs on the loop's own thread, so waiting here holds nothing else up.
 */
@Mixin(value = FullDataUpdatePropagatorV2.class, remap = false)
public abstract class RegenPaceMixin {
    private static final long PAUSE_MS = 2000L;

    @Inject(method = "queueRegeneration", at = @At("RETURN"))
    private void pipinha$pauseBetweenQueries(CallbackInfoReturnable<Boolean> cir) throws InterruptedException {
        Thread.sleep(PAUSE_MS);
    }
}
