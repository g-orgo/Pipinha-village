package com.pipinha.society.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import sfiomn.legendarysurvivaloverhaul.common.temperature.AltitudeModifier;

/**
 * LSO cools the player by the distance to sea level, so digging down got colder too. Only height above it counts here:
 * the higher, the colder. The strength is "Altitude Modifier" in the LSO common config.
 */
@Mixin(value = AltitudeModifier.class, remap = false)
public abstract class AltitudeModifierMixin {

    @ModifyArg(method = "getWorldInfluence", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(F)F"))
    private float society$onlyAboveSeaLevel(float altitude) {
        return Math.max(altitude, 0.0F);
    }
}
