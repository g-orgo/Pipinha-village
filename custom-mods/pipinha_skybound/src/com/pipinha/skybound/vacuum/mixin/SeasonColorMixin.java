package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.api.season.ISeasonColorProvider;

/** Grass and leaves keep their own color in the vacuum. */
@Pseudo
@Mixin(targets = "sereneseasons.util.SeasonColorUtil", remap = false)
public abstract class SeasonColorMixin {
    @Inject(method = {"applySeasonalGrassColouring", "applySeasonalFoliageColouring"}, at = @At("HEAD"), cancellable = true)
    private static void skybound$noSeason(ISeasonColorProvider season, Holder<Biome> biome, int color,
                                          CallbackInfoReturnable<Integer> cir) {
        if (biome.is(VacuumBiome.KEY)) {
            cir.setReturnValue(color);
        }
    }
}
