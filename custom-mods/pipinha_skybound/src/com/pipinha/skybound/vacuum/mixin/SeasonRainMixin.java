package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In a tropical region Serene Seasons makes every warm biome rain in the wet season, whatever the biome says. */
@Pseudo
@Mixin(targets = "sereneseasons.season.SeasonHooks", remap = false)
public abstract class SeasonRainMixin {
    @Inject(method = "hasPrecipitationSeasonal", at = @At("HEAD"), cancellable = true)
    private static void skybound$dryVacuum(Level level, Holder<Biome> biome, CallbackInfoReturnable<Boolean> cir) {
        if (biome.is(VacuumBiome.KEY)) {
            cir.setReturnValue(false);
        }
    }
}
