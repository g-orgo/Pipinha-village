package com.pipinha.freelook.mixin.freecam;

import com.pipinha.freelook.compat.FreecamCompat;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While the keys move the free camera, everything else sees the player's keys as released. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Shadow
    private int clickCount;

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void pipinha$releasedForThePlayer(CallbackInfoReturnable<Boolean> cir) {
        if (FreecamCompat.mutesKey((KeyMapping) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    /** The clicks are dropped too, or they would all go off when leaving the free camera. */
    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void pipinha$noClicksForThePlayer(CallbackInfoReturnable<Boolean> cir) {
        if (this.clickCount > 0 && FreecamCompat.mutesKey((KeyMapping) (Object) this)) {
            this.clickCount = 0;
            cir.setReturnValue(false);
        }
    }
}
