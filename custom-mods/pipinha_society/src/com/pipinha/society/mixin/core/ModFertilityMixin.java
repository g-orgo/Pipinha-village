package com.pipinha.society.mixin.core;

import com.pipinha.society.season.SeasonPlans;
import com.pipinha.society.season.SeasonState;
import glitchcore.event.client.ItemTooltipEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;
import sereneseasons.init.ModFertility;
import sereneseasons.init.ModTags;

import java.util.HashMap;
import java.util.Set;

/**
 * Serene Seasons grows only summer crops in tropical biomes. In a tropical region that would lock most crops out, so
 * rain grows the spring and summer ones and dry the autumn and winter ones. Biomes tropical on their own keep the rule.
 */
@Mixin(value = ModFertility.class, remap = false)
public abstract class ModFertilityMixin {

    @Shadow
    private static Set<String> springPlants;
    @Shadow
    private static Set<String> summerPlants;
    @Shadow
    private static Set<String> autumnPlants;
    @Shadow
    private static Set<String> winterPlants;
    @Shadow
    private static Set<String> allListedPlants;
    @Shadow
    private static HashMap<String, Integer> seedSeasons;

    @Inject(method = "isCropFertile", at = @At("HEAD"), cancellable = true)
    private static void society$tropicalRegion(String crop, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!SeasonState.tropicalRegion || !ModConfig.fertility.seasonalCrops
                || !ModConfig.seasons.isDimensionWhitelisted(level.dimension())
                || pos.getY() < ModConfig.fertility.undergroundFertilityLevel && !level.canSeeSky(pos)) {
            return;
        }
        Holder<Biome> biome = level.getBiome(pos);
        if (biome.is(ModTags.Biomes.INFERTILE_BIOMES) || !SeasonPlans.convertsToTropical(biome)
                || SeasonPlans.isNativeTropical(biome)) {
            return;
        }
        if (!biome.value().warmEnoughToRain(pos)) {
            // High mountains: always winter, as before.
            cir.setReturnValue(winterPlants.contains(crop));
        } else if (SeasonPlans.isWet(SeasonHelper.getSeasonState(level).getSeasonCycleTicks())) {
            cir.setReturnValue(springPlants.contains(crop) || summerPlants.contains(crop) || !allListedPlants.contains(crop));
        } else {
            cir.setReturnValue(autumnPlants.contains(crop) || winterPlants.contains(crop) || !allListedPlants.contains(crop));
        }
    }

    @Inject(method = "setupTooltips", at = @At("TAIL"))
    private static void society$tropicalTooltip(ItemTooltipEvent event, CallbackInfo ci) {
        if (!SeasonState.tropicalRegion || !ModConfig.fertility.cropTooltips || !ModConfig.fertility.seasonalCrops) {
            return;
        }
        Integer mask = seedSeasons.get(BuiltInRegistries.ITEM.getKey(event.getStack().getItem()).toString());
        if (mask == null || mask == 15) {
            return;
        }
        boolean wet = (mask & 3) != 0;
        boolean dry = (mask & 12) != 0;
        event.getTooltip().add(Component.translatable("pipinha.season.crop." + (wet && dry ? "both" : wet ? "wet" : "dry"))
                .withStyle(wet && dry ? ChatFormatting.LIGHT_PURPLE : wet ? ChatFormatting.AQUA : ChatFormatting.GOLD));
    }
}
