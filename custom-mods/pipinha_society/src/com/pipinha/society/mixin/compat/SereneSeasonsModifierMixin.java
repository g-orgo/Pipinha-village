package com.pipinha.society.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.society.season.SeasonPlan;
import com.pipinha.society.season.SeasonPlans;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import sfiomn.legendarysurvivaloverhaul.common.integration.sereneseasons.SereneSeasonsModifier;

/**
 * LSO blends the temperature inside each third of a phase, expecting the thirds of Serene Seasons, which start one sub
 * season earlier than ours. The second read of the cycle is the one of its tropical branch.
 */
@Mixin(value = SereneSeasonsModifier.class, remap = false)
public abstract class SereneSeasonsModifierMixin {

    @ModifyExpressionValue(method = "getUncaughtWorldInfluence", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lsereneseasons/api/season/ISeasonState;getSeasonCycleTicks()I"))
    private int society$alignPhase(int ticks) {
        SeasonPlan plan = SeasonPlans.current();
        return plan.region().tropical ? ticks + plan.subSeasonTicks() * 11 : ticks;
    }
}
