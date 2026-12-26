package com.pipinha.curiosfix.mixin.wheel;

import com.mojang.blaze3d.platform.InputConstants;
import com.pipinha.curiosfix.client.wheel.CurioWheel;
import com.pipinha.curiosfix.client.wheel.PetWheel;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the Curios or the pet wheel is open only the movement keys react. Key releases always go through. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Inject(method = "setDown", at = @At("HEAD"), cancellable = true)
    private void pipinha$lockForWheel(boolean down, CallbackInfo ci) {
        if (down && (CurioWheel.blocks((KeyMapping) (Object) this) || PetWheel.blocks((KeyMapping) (Object) this))) {
            ci.cancel();
        }
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void pipinha$dropClickForWheel(InputConstants.Key key, CallbackInfo ci) {
        if (CurioWheel.isActive() || PetWheel.isOpen()) {
            ci.cancel();
        }
    }
}
