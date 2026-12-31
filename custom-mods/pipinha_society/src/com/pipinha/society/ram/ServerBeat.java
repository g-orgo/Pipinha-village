package com.pipinha.society.ram;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Tells RamWatch that the server thread is alive, and PerfWatch how long each tick took.
public final class ServerBeat {

    private static double started;

    private ServerBeat() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(ServerTickEvent.Pre event) {
        started = PerfWatch.now();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(ServerTickEvent.Post event) {
        RamWatch.SERVER.mark();
        PerfWatch.tick(PerfWatch.now() - started);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RamWatch.SERVER.stop();
    }
}
