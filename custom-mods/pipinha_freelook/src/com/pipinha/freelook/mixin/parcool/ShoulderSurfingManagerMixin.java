package com.pipinha.freelook.mixin.parcool;

import com.alrex.parcool.extern.shouldersurfing.ShoulderSurfingManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** ParCool takes the sine of an angle in degrees, so with the body sideways left and right came out at random. */
@Mixin(value = ShoulderSurfingManager.class, remap = false)
public abstract class ShoulderSurfingManagerMixin {

    @ModifyArg(method = "getLogicalKey", at = @At(value = "INVOKE", target = "Ljava/lang/Math;sin(D)D"))
    private double pipinha$degreesToRadians(double degrees) {
        return Math.toRadians(degrees);
    }
}
