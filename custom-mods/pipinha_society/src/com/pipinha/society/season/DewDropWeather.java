package com.pipinha.society.season;

import com.pipinha.society.mixin.compat.DewDropInvoker;
import cool.bot.dewdropdailyweather.TickEventHandler;
import cool.bot.dewdropdailyweather.TickEventHandler.WeatherEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import sereneseasons.api.season.SeasonHelper;

import java.util.ArrayList;

/** Dew Drop decides the weather of each day from its own config; tropical regions use these days instead. */
public final class DewDropWeather {

    private static final int MORNING = 20;
    private static final int NOON = 6000;

    private DewDropWeather() {
    }

    static void refresh(ServerLevel level) {
        TickEventHandler.schedule = DewDropInvoker.society$updateSchedule(level);
    }

    /** Dry days are always clear. Rainy days can start with rain or get it at noon. */
    public static ArrayList<WeatherEvent> tropicalDay(ServerLevel level) {
        ArrayList<WeatherEvent> day = new ArrayList<>();
        if (!SeasonPlans.isWet(SeasonHelper.getSeasonState(level).getSeasonCycleTicks())) {
            day.add(new WeatherEvent(MORNING, "clear"));
            return day;
        }
        SeasonRegion region = SeasonPlans.current().region();
        RandomSource random = level.getRandom();
        int roll = random.nextInt(region.clear + region.rain + region.storm);
        day.add(new WeatherEvent(MORNING, roll < region.clear ? "clear" : roll < region.clear + region.rain ? "rain" : "storm"));
        int noon = random.nextInt(10);
        day.add(new WeatherEvent(NOON + 100 + random.nextInt(101), noon < 5 ? "ignore" : noon < 8 ? "rain" : noon < 9 ? "storm" : "clear"));
        return day;
    }
}
