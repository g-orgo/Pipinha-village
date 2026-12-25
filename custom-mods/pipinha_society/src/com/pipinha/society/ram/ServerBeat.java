package com.pipinha.society.ram;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

// Tells RamWatch that the server thread is alive.
public final class ServerBeat {

    private ServerBeat() {}

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        RamWatch.SERVER.mark();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        RamWatch.SERVER.stop();
    }
}
