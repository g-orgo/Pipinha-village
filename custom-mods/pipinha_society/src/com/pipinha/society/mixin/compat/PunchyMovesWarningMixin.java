package com.pipinha.society.mixin.compat;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchymoves.client.ui.ConflictingAnimationsWarning;

/**
 * Punchy! Moves looks for a conflicting resource pack on every client tick, running regexes over the name
 * and description of every active pack (12% of the render thread, measured 2026-12-27). Once every 10 s is enough.
 */
@Mixin(value = ConflictingAnimationsWarning.class, remap = false)
public abstract class PunchyMovesWarningMixin {
    @Unique
    private static final int SOCIETY$PERIOD = 200;
    @Unique
    private static int society$ticks;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void society$checkRarely(Minecraft minecraft, CallbackInfo ci) {
        if (society$ticks++ % SOCIETY$PERIOD != 0) {
            ci.cancel();
        }
    }
}
