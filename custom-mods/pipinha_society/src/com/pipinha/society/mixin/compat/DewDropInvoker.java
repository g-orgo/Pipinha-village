package com.pipinha.society.mixin.compat;

import cool.bot.dewdropdailyweather.TickEventHandler;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.ArrayList;

@Mixin(value = TickEventHandler.class, remap = false)
public interface DewDropInvoker {

    @Invoker("updateSchedule")
    static ArrayList<TickEventHandler.WeatherEvent> society$updateSchedule(ServerLevel level) {
        throw new AssertionError();
    }
}
