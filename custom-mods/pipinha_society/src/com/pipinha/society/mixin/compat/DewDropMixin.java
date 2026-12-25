package com.pipinha.society.mixin.compat;

import com.pipinha.society.season.DewDropWeather;
import com.pipinha.society.season.SeasonState;
import cool.bot.dewdropdailyweather.TickEventHandler;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;

@Mixin(value = TickEventHandler.class, remap = false)
public abstract class DewDropMixin {

    @Inject(method = "updateSchedule", at = @At("HEAD"), cancellable = true)
    private static void society$tropicalRegion(ServerLevel level, CallbackInfoReturnable<ArrayList<TickEventHandler.WeatherEvent>> cir) {
        if (level != null && SeasonState.tropicalRegion) {
            cir.setReturnValue(DewDropWeather.tropicalDay(level));
        }
    }
}
