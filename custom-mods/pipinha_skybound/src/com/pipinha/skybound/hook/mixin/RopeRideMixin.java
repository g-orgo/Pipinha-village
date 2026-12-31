package com.pipinha.skybound.hook.mixin;

import com.pipinha.skybound.hook.client.RopeGrip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every ride of Climbable Ropes starts and ends here, and none of its controllers is public. */
@Pseudo
@Mixin(targets = "dev.matejhozlar.climbableropes.client.ride.RopeRide", remap = false)
public abstract class RopeRideMixin {
    @Inject(method = "notifyEmbark", at = @At("HEAD"))
    private static void pipinha$grabbed(CallbackInfo ci) {
        RopeGrip.setClimbing(true);
    }

    @Inject(method = "notifyDisembark", at = @At("HEAD"))
    private static void pipinha$letGo(CallbackInfo ci) {
        RopeGrip.setClimbing(false);
    }
}
