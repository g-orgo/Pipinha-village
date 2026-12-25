package com.pipinha.society.ram.client;

import com.pipinha.society.ram.RamWatch;
import java.util.concurrent.ConcurrentLinkedDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

// Keeps what the player is doing and the last few things they did, for the lines of RamWatch.
public final class PlayerActivity {

    private static final int KEEP = 6, TELEPORT_BLOCKS = 64;
    private static final ConcurrentLinkedDeque<Event> EVENTS = new ConcurrentLinkedDeque<>();
    private static volatile String current = "loading";
    private static Screen lastScreen;
    private static String screen = "", place = "";
    private static Vec3 lastTick, lastSecond;
    private static int ticks;

    private record Event(long at, String what) {}

    private PlayerActivity() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        RamWatch.RENDER.mark();
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            RamWatch.SERVER.touch(); // a paused world does not tick
        }
        if (mc.screen != lastScreen) {
            lastScreen = mc.screen;
            String nowScreen = name(lastScreen);
            add(nowScreen.isEmpty() ? "closed " + screen : "opened " + nowScreen);
            screen = nowScreen;
        }
        LocalPlayer player = mc.player;
        String nowPlace = player == null ? "no world" : player.level().dimension().location().toString();
        Vec3 pos = player == null ? null : player.position();
        if (!nowPlace.equals(place)) {
            add("entered " + nowPlace);
            place = nowPlace;
            lastSecond = null;
        } else if (pos != null && lastTick != null && pos.distanceTo(lastTick) > TELEPORT_BLOCKS) {
            add("teleported " + (int) pos.distanceTo(lastTick) + " blocks");
            lastSecond = null;
        }
        lastTick = pos;
        if (ticks++ % 20 == 0) {
            current = describe(mc, player, pos);
            lastSecond = pos;
        }
    }

    // Called from the RamWatch thread.
    public static String summary() {
        StringBuilder out = new StringBuilder("player: ").append(current).append(", before that:");
        long now = System.nanoTime();
        for (Event e : EVENTS) {
            out.append(' ').append(e.what).append(" (").append((now - e.at) / 1_000_000_000L).append(" s ago);");
        }
        return out.toString();
    }

    private static String describe(Minecraft mc, LocalPlayer player, Vec3 pos) {
        String open = screen.isEmpty() ? "no screen open" : "in " + screen;
        if (player == null) {
            return open;
        }
        String speed = lastSecond == null ? "" : ", " + Math.round(pos.distanceTo(lastSecond)) + " blocks/s";
        String riding = player.getVehicle() == null ? "" : ", riding " + player.getVehicle().getType().toShortString();
        return place + " " + player.blockPosition().toShortString() + speed + riding + ", " + open + ", " + mc.getFps() + " fps";
    }

    private static String name(Screen s) {
        return s == null ? "" : s.getClass().getSimpleName() + " \"" + s.getTitle().getString() + "\"";
    }

    private static void add(String what) {
        EVENTS.add(new Event(System.nanoTime(), what));
        if (EVENTS.size() > KEEP) {
            EVENTS.poll();
        }
    }
}
