package com.pipinha.society.morning;

import com.mojang.logging.LogUtils;
import net.aqualoco.sec.SeamlessSleepCommon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import org.slf4j.Logger;

/**
 * Seamless Sleep moves the clock through the night while the players lie in bed, but the game takes a player out of
 * bed as soon as it counts as day, around 5:30. That canceled the animation there, long before the 6:00 shipping bin
 * bell. While the animation runs nobody is taken out of bed by the time of day; it ends at 6:00 and wakes everyone.
 * Leaving the bed by choice does not go through this event.
 */
public final class SleepUntilMorning {

    private static final Logger LOGGER = LogUtils.getLogger();

    private SleepUntilMorning() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onContinueSleeping(CanContinueSleepingEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.OVERWORLD
                && SeamlessSleepCommon.OVERWORLD_SLEEP_ANIMATION.isActive()) {
            event.setContinueSleeping(true);
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LOGGER.info("[MorningReport] {} woke up at day tick {}", player.getScoreboardName(), player.level().getDayTime() % 24000L);
        }
    }
}
