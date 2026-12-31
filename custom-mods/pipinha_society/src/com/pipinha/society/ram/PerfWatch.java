package com.pipinha.society.ram;

import com.mojang.logging.LogUtils;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.DoubleAdder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;

// Tells who is making the game slow. Looks at what the render and the server threads are doing 20 times a second and,
// every 30 s, writes one report if a limit was passed: frames, ticks, garbage collection, our own systems and the
// heaviest mods. Nothing is written while the game is fine. Search the log for [perfWatch].
public final class PerfWatch extends Thread {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long SAMPLE_MS = 50, WINDOW_MS = 30_000;
    // Limits: any of them passed writes the report. A tick has 50 ms.
    private static final double MIN_FPS = 20, MAX_TICK_MS = 40, WORST_FRAME_MS = 1000, WORST_TICK_MS = 1000;
    // Share of a thread used by one of our systems, and milliseconds per tick of one of our scripts.
    private static final double OWN_PERCENT = 5, SCRIPT_MS = 2;
    // Shares are only trusted with this many looks at the thread.
    private static final int MIN_SAMPLES = 100;
    // handler$abc123$modid$method, as Mixin names what a mod adds to the class of another one.
    private static final Pattern MIXIN = Pattern.compile("^\\w+\\$\\w{6}\\$([a-z0-9_-]+)\\$(.+)$");
    private static final List<String> SHARED = List.of("java.", "jdk.", "sun.", "com.sun.", "org.lwjgl.", "org.joml.", "it.unimi.", "com.google.",
        "org.apache.", "io.netty.", "com.mojang.", "net.minecraft.", "net.neoforged.", "org.spongepowered.", "com.llamalad7.", "cpw.");

    // Set by the client: a paused world is not measured.
    public static volatile boolean paused;

    private static final Times FRAMES = new Times(), TICKS = new Times();
    private static final Map<String, DoubleAdder> SCRIPTS = new ConcurrentHashMap<>();

    // Durations of one kind since the last report.
    private static final class Times {
        private int count;
        private double sum, worst;

        synchronized void add(double ms) {
            count++;
            sum += ms;
            worst = Math.max(worst, ms);
        }

        synchronized Times take() {
            Times taken = new Times();
            taken.count = count;
            taken.sum = sum;
            taken.worst = worst;
            count = 0;
            sum = worst = 0;
            return taken;
        }

        double average() {
            return count == 0 ? 0 : sum / count;
        }
    }

    // What one thread was seen doing.
    private static final class Looks {
        private final RamWatch.Beat beat;
        private final Map<String, Integer> own = new HashMap<>(), mods = new HashMap<>(), methods = new HashMap<>();
        private int total, idle, gpu;

        private Looks(RamWatch.Beat beat) {
            this.beat = beat;
        }

        private void look() {
            Thread thread = beat.thread();
            StackTraceElement[] stack = thread == null ? new StackTraceElement[0] : thread.getStackTrace();
            if (stack.length == 0) {
                return;
            }
            total++;
            if (isWaiting(stack[0].getMethodName())) {
                idle++;
                return;
            }
            // The first frames of a native call do not say what was called.
            StackTraceElement top = stack[0];
            for (int i = 0; i < stack.length && (stack[i].isNativeMethod() || top.getClassName().equals("org.lwjgl.system.JNI")); i++) {
                top = stack[i];
            }
            if (top.getMethodName().contains("SwapBuffers")) {
                gpu++;
                return;
            }
            String system = null, mod = null;
            for (int i = 0; i < stack.length && (system == null || mod == null); i++) {
                String name = ownSystem(stack[i]), owner = ownerOf(stack[i]);
                if (system == null) {
                    system = name;
                }
                if (mod == null) {
                    mod = owner;
                }
            }
            if (system != null) {
                own.merge(system, 1, Integer::sum);
            }
            mod = mod == null ? "minecraft" : mod;
            mods.merge(mod, 1, Integer::sum);
            methods.merge(shortName(top) + " (" + mod + ")", 1, Integer::sum);
        }

        private double percent(int looks) {
            return looks * 100.0 / total;
        }

        private boolean ownIsHeavy() {
            return total >= MIN_SAMPLES && own.values().stream().anyMatch(looks -> percent(looks) >= OWN_PERCENT);
        }

        private String top(Map<String, Integer> looks, int limit) {
            return looks.isEmpty() ? "none" : looks.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(limit)
                .map(e -> String.format(Locale.ROOT, "%s %.0f%%", e.getKey(), percent(e.getValue()))).collect(Collectors.joining(", "));
        }

        private String describe(String name) {
            return total == 0 ? "" : String.format(Locale.ROOT, "%n  %s: idle %.0f%%, waiting for the graphics card %.0f%% | ours: %s | mods: %s | at: %s",
                name, percent(idle), percent(gpu), top(own, 5), top(mods, 6), top(methods, 5));
        }
    }

    private Looks render = new Looks(RamWatch.RENDER), server = new Looks(RamWatch.SERVER);

    public PerfWatch() {
        super("perfWatch");
        setDaemon(true);
    }

    public static void frame(double ms) {
        FRAMES.add(ms);
    }

    public static void tick(double ms) {
        TICKS.add(ms);
    }

    // Time spent by one of the pack's scripts, which a stack does not tell apart (kubejs/startup_scripts/000_perf_timer.js).
    public static void script(String name, double ms) {
        SCRIPTS.computeIfAbsent(name, key -> new DoubleAdder()).add(ms);
    }

    public static double now() {
        return System.nanoTime() / 1_000_000.0;
    }

    @Override
    public void run() {
        double start = now();
        long gc = gcMs();
        while (true) {
            try {
                Thread.sleep(SAMPLE_MS);
                // Neither are loading screens and the main menu.
                if (!paused && RamWatch.SERVER.thread() != null) {
                    render.look();
                    server.look();
                }
                if (now() - start >= WINDOW_MS) {
                    long nowGc = gcMs();
                    report(now() - start, nowGc - gc);
                    start = now();
                    gc = nowGc;
                }
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException | OutOfMemoryError e) {
                LOGGER.warn("[perfWatch] window skipped: {}", e.toString());
            }
        }
    }

    private void report(double window, long gc) {
        Times frames = FRAMES.take(), ticks = TICKS.take();
        Looks seenRender = render, seenServer = server;
        render = new Looks(RamWatch.RENDER);
        server = new Looks(RamWatch.SERVER);
        Map<String, Double> scripts = new HashMap<>();
        SCRIPTS.forEach((name, time) -> scripts.put(name, time.sumThenReset() / Math.max(1, ticks.count)));
        if (ticks.count == 0) {
            return;
        }
        // Not over the window, which may have a pause in it.
        double fps = frames.count == 0 ? 0 : 1000 / frames.average();
        boolean slow = frames.count > 0 && (fps < MIN_FPS || frames.worst >= WORST_FRAME_MS) || ticks.average() > MAX_TICK_MS || ticks.worst >= WORST_TICK_MS;
        boolean ours = seenRender.ownIsHeavy() || seenServer.ownIsHeavy() || scripts.values().stream().anyMatch(ms -> ms >= SCRIPT_MS);
        if (!slow && !ours) {
            return;
        }
        String scriptTimes = scripts.entrySet().stream().filter(e -> e.getValue() >= 0.05).sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .limit(6).map(e -> String.format(Locale.ROOT, "%s %.2f", e.getKey(), e.getValue())).collect(Collectors.joining(", "));
        LOGGER.warn("[perfWatch] {} s: {} fps, worst frame {} ms | tick {} ms, worst {} ms, {} ticks | garbage collection {}% | scripts, ms per tick: {} | {}{}{}",
            Math.round(window / 1000), Math.round(fps), Math.round(frames.worst), String.format(Locale.ROOT, "%.1f", ticks.average()), Math.round(ticks.worst),
            ticks.count, String.format(Locale.ROOT, "%.1f", gc * 100 / window), scriptTimes.isEmpty() ? "none" : scriptTimes, RamWatch.activity.get(),
            seenRender.describe("render"), seenServer.describe("server"));
    }

    private static boolean isWaiting(String method) {
        return method.startsWith("park") || method.startsWith("sleep") || method.startsWith("wait") || method.startsWith("yield");
    }

    // skybound.biomemap for a class of ours, or the method we added to a class of another mod. Null when it is not ours.
    static String ownSystem(StackTraceElement frame) {
        String type = frame.getClassName();
        if (type.startsWith("com.pipinha.")) {
            String[] parts = type.split("\\.");
            return parts.length > 4 ? parts[2] + "." + parts[3] : parts[2] + "." + parts[parts.length - 1];
        }
        String method = frame.getMethodName();
        int at = method.lastIndexOf("pipinha");
        return at < 0 ? null : method.substring(at);
    }

    // The mod a frame belongs to, or null for the game and the libraries that everyone uses.
    static String ownerOf(StackTraceElement frame) {
        Matcher mixin = MIXIN.matcher(frame.getMethodName());
        if (mixin.matches()) {
            return mixin.group(1);
        }
        String type = frame.getClassName();
        if (SHARED.stream().anyMatch(type::startsWith)) {
            return null;
        }
        String module = frame.getModuleName();
        return module != null ? module : type.substring(0, Math.max(0, type.lastIndexOf('.')));
    }

    private static String shortName(StackTraceElement frame) {
        String type = frame.getClassName();
        return type.substring(type.lastIndexOf('.') + 1) + "." + frame.getMethodName();
    }

    private static long gcMs() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(GarbageCollectorMXBean::getCollectionTime).sum();
    }
}
