package com.pipinha.society.mixin.core;

import com.pipinha.society.season.SeasonState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sereneseasons.api.season.Season;
import sereneseasons.season.RandomUpdateHandler;

/** Rain comes from the daily weather in a tropical region; the season underneath must not add or stop any. */
@Mixin(value = RandomUpdateHandler.class, remap = false)
public abstract class RandomUpdateHandlerMixin {

    @Inject(method = "adjustWeatherFrequency", at = @At("HEAD"), cancellable = true)
    private static void society$tropicalRegion(Level level, Season.SubSeason subSeason, CallbackInfo ci) {
        if (SeasonState.tropicalRegion) {
            ci.cancel();
        }
    }
}
