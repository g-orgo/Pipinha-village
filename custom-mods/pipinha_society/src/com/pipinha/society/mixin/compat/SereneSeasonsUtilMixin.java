package com.pipinha.society.mixin.compat;

import com.pipinha.society.season.SeasonState;
import com.pipinha.society.season.SeasonText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.api.season.SeasonHelper;
import sfiomn.legendarysurvivaloverhaul.common.integration.sereneseasons.SereneSeasonsUtil;

/**
 * The pack keeps the LSO tropical seasons off, so the winter underneath would cool the player down in a region that is
 * warm all year. There, LSO uses its rainy and dry temperatures, except in fixed climates such as snow, left as they are.
 */
@Mixin(value = SereneSeasonsUtil.class, remap = false)
public abstract class SereneSeasonsUtilMixin {

    @Inject(method = "getSeasonType", at = @At("HEAD"), cancellable = true)
    private static void society$tropicalRegion(Holder<Biome> biome, CallbackInfoReturnable<SereneSeasonsUtil.SeasonType> cir) {
        if (SeasonState.tropicalRegion && SeasonHelper.usesTropicalSeasons(biome)) {
            cir.setReturnValue(SereneSeasonsUtil.SeasonType.TROPICAL_SEASON);
        }
    }

    @Inject(method = "seasonTooltip", at = @At("HEAD"), cancellable = true)
    private static void society$weeks(BlockPos pos, Level level, CallbackInfoReturnable<Component> cir) {
        Holder<Biome> biome = level.getBiome(pos);
        if (SereneSeasonsUtil.hasSeasons(level)
                && SereneSeasonsUtil.getSeasonType(biome) != SereneSeasonsUtil.SeasonType.NO_SEASON) {
            cir.setReturnValue(SeasonText.date(level, SeasonHelper.usesTropicalSeasons(biome)));
        }
    }
}
