package com.pipinha.cityspacing.mixin;

import com.pipinha.cityspacing.CitySpacing;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.worldgen.highway.ApproximateCityPotential;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The highway planner keeps its own copy of the city center roll: it follows the same spaced grid. */
@Mixin(value = ApproximateCityPotential.class, remap = false)
public abstract class ApproximateCityPotentialMixin {
    @Unique
    private LostCityProfile pipinha$profile;
    @Unique
    private long pipinha$seed;

    @Inject(method = "<init>(JLmcjty/lostcities/config/LostCityProfile;Lmcjty/lostcities/worldgen/highway/ApproximateCityPotential$Modifier;F)V",
            at = @At("RETURN"))
    private void pipinha$captureProfile(long seed, LostCityProfile profile, ApproximateCityPotential.Modifier modifier,
                                        float maximumBiomeMultiplier, CallbackInfo ci) {
        this.pipinha$profile = profile;
        this.pipinha$seed = seed;
    }

    @Inject(method = "isCityCenter(II)Z", at = @At("HEAD"), cancellable = true)
    private void pipinha$spacedCityCenter(int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (CitySpacing.applies(this.pipinha$profile)) {
            cir.setReturnValue(CitySpacing.isCityCenter(this.pipinha$seed, chunkX, chunkZ, this.pipinha$profile));
        }
    }
}
