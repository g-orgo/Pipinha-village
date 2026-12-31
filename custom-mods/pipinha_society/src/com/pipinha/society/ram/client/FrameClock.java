package com.pipinha.society.ram.client;

import com.pipinha.society.ram.PerfWatch;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

// Measures the time between frames for PerfWatch. A paused world does not count.
public final class FrameClock {

    private static double last;

    private FrameClock() {}

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        double now = PerfWatch.now();
        Minecraft mc = Minecraft.getInstance();
        PerfWatch.paused = mc.isPaused();
        boolean playing = mc.level != null && !mc.isPaused();
        if (playing && last > 0) {
            PerfWatch.frame(now - last);
        }
        last = playing ? now : 0;
    }
}
