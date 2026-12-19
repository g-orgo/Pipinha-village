package com.pipinha.cityspacing.mixin;

import com.pipinha.cityspacing.CitySpacing;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.City;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces the per-chunk city chance with the spaced grid; predefined cities keep their own center. */
@Mixin(value = City.class, remap = false)
public abstract class CityMixin {
    @Inject(method = "isCityCenter", at = @At("HEAD"), cancellable = true)
    private static void pipinha$spacedCityCenter(ChunkCoord coord, IDimensionInfo provider, CallbackInfoReturnable<Boolean> cir) {
        LostCityProfile profile = provider.getProfile();
        if (!CitySpacing.applies(profile)) {
            return;
        }
        if (provider.getWorld() != null && City.getPredefinedCity(provider.getWorld(), coord) != null) {
            return;
        }
        cir.setReturnValue(profile.isFloating() ? CitySpacing.isIslandCityCenter(coord, provider)
                : CitySpacing.isCityCenter(provider.getSeed(), coord.chunkX(), coord.chunkZ(), profile));
    }
}
