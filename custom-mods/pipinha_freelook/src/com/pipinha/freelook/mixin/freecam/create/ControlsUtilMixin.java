package com.pipinha.freelook.mixin.freecam.create;

import com.pipinha.freelook.compat.FreecamCompat;
import com.simibubi.create.foundation.utility.ControlsUtil;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create's train controls and linked controller read the keyboard directly and then release the movement keys.
 * Without keys to watch, the player stops steering and the keys are left for the free camera.
 */
@Mixin(value = ControlsUtil.class, remap = false)
public abstract class ControlsUtilMixin {

    @Inject(method = "getControls", at = @At("HEAD"), cancellable = true)
    private static void pipinha$noControlsInFreecam(CallbackInfoReturnable<List<KeyMapping>> cir) {
        // Screens list these keys by position and need them all.
        if (Minecraft.getInstance().screen == null && FreecamCompat.isSpectating()) {
            cir.setReturnValue(List.of());
        }
    }

    @Inject(method = "isActuallyPressed", at = @At("HEAD"), cancellable = true)
    private static void pipinha$nothingPressedInFreecam(KeyMapping key, CallbackInfoReturnable<Boolean> cir) {
        if (FreecamCompat.isSpectating()) {
            cir.setReturnValue(false);
        }
    }
}
