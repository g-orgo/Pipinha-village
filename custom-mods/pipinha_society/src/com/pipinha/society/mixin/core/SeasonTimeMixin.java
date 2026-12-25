package com.pipinha.society.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.society.season.SeasonMath;
import com.pipinha.society.season.SeasonPlans;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import sereneseasons.api.season.Season;
import sereneseasons.season.SeasonTime;

/** Every season length and date of Serene Seasons is derived from these two methods. */
@Mixin(value = SeasonTime.class, remap = false)
public abstract class SeasonTimeMixin {

    @Shadow
    @Final
    public int time;

    @ModifyReturnValue(method = "getSubSeasonDuration", at = @At("RETURN"))
    private int society$planLength(int original) {
        return SeasonPlans.current().subSeasonTicks();
    }

    @ModifyReturnValue(method = "getTropicalSeason", at = @At("RETURN"))
    private Season.TropicalSeason society$planPhase(Season.TropicalSeason original) {
        int phase = SeasonPlans.current().phaseTicks();
        // Declared as early, mid and late dry, then early, mid and late wet.
        return Season.TropicalSeason.VALUES[(SeasonMath.isWet(time, phase) ? 3 : 0) + SeasonMath.phaseThird(time, phase)];
    }
}
