package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.api.season.Season;

/** The season does not reach the vacuum. In a tropical region Serene Seasons makes every warm biome rain in the wet season, whatever the biome says. */
@Pseudo
@Mixin(targets = "sereneseasons.season.SeasonHooks", remap = false)
public abstract class SeasonRainMixin {
    @Inject(method = "hasPrecipitationSeasonal", at = @At("HEAD"), cancellable = true)
    private static void skybound$dryVacuum(Level level, Holder<Biome> biome, CallbackInfoReturnable<Boolean> cir) {
        if (biome.is(VacuumBiome.KEY)) {
            cir.setReturnValue(false);
        }
    }

    /** Winter does not freeze the water or keep the snow on a ship out there. */
    @Inject(method = "getBiomeTemperatureInSeason", at = @At("HEAD"), cancellable = true)
    private static void skybound$steadyVacuum(Season.SubSeason season, Holder<Biome> biome, BlockPos pos,
                                              CallbackInfoReturnable<Float> cir) {
        if (biome.is(VacuumBiome.KEY)) {
            cir.setReturnValue(biome.value().getBaseTemperature());
        }
    }
}
