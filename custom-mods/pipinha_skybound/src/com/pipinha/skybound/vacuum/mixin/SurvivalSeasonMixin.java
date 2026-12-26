package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sfiomn.legendarysurvivaloverhaul.common.integration.sereneseasons.SereneSeasonsUtil;

/**
 * No season warms or cools the player in the vacuum, nor shows its card or its date on the calendar. The priority puts
 * it before pipinha_society, which makes every biome of a tropical region tropical.
 */
@Pseudo
@Mixin(targets = "sfiomn.legendarysurvivaloverhaul.common.integration.sereneseasons.SereneSeasonsUtil", remap = false,
        priority = 500)
public abstract class SurvivalSeasonMixin {
    @Inject(method = "getSeasonType", at = @At("HEAD"), cancellable = true)
    private static void skybound$noSeason(Holder<Biome> biome, CallbackInfoReturnable<SereneSeasonsUtil.SeasonType> cir) {
        if (biome.is(VacuumBiome.KEY)) {
            cir.setReturnValue(SereneSeasonsUtil.SeasonType.NO_SEASON);
        }
    }

    @Inject(method = "seasonTooltip", at = @At("HEAD"), cancellable = true)
    private static void skybound$noDate(BlockPos pos, Level level, CallbackInfoReturnable<Component> cir) {
        if (VacuumBiome.isVacuum(level, pos)) {
            cir.setReturnValue(Component.translatable("pipinha.season.vacuum"));
        }
    }
}
