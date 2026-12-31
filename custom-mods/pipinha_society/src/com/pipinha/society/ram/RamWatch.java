package com.pipinha.society.ram;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.function.Supplier;
import org.slf4j.Logger;

// Watches the memory of the whole computer (not only the Java heap) from its own thread and writes to the
// log while it is critical: who holds the RAM, what grew, what the player was doing and where the game is stuck.
// Reads /proc, so it only works on Linux. Search the log for [ramWatch].
public final class RamWatch extends Thread {

    private static final Logger LOGGER = LogUtils.getLogger();
    // The kill-ram-98 script of the owner's PC closes the game at 95%.
    private static final int ENTER_PERCENT = 90, LEAVE_PERCENT = 87;
    // Share of the last 10 s in which every task was stopped waiting for memory (swap), from the kernel.
    private static final double ENTER_WAIT = 10, LEAVE_WAIT = 2;
    private static final long REPEAT_MS = 30_000, TREND_MS = 60_000, STUCK_MS = 2_000, MIN_GAP_MS = 2_000;
    private static final long DROP_MB = 300;

    public static final Beat RENDER = new Beat("render thread");
    public static final Beat SERVER = new Beat("server thread");
    public static volatile Supplier<String> activity = () -> "loading";

    // Last sign of life of a game thread.
    public static final class Beat {
        private final String name;
        private volatile Thread thread;
        private volatile long at;
        private boolean reported;

        private Beat(String name) {
            this.name = name;
        }

        public void mark() {
            thread = Thread.currentThread();
            touch();
        }

        public void touch() {
            at = now();
        }

        public void stop() {
            thread = null;
        }

        Thread thread() {
            return thread;
        }

        private long stuckMs() {
            Thread t = thread;
            return t == null || !t.isAlive() ? 0 : now() - at;
        }
    }

    private record Reading(long at, long total, long free, long swapTotal, long swap, long game, long gameSwap, double stopped) {
        long used() {
            return total - free;
        }

        int percent() {
            return (int) (used() * 100 / total);
        }
    }

    private final Path proc;
    private final ArrayDeque<Reading> recent = new ArrayDeque<>();
    private boolean critical;
    private long since, lastLine, lastFree, lowest;

    public RamWatch(Path proc) {
        super("ramWatch");
        this.proc = proc;
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            Reading r = read();
            LOGGER.info("[ramWatch] on: {}% of {} RAM in use, reports from {}%", r.percent(), gb(r.total), ENTER_PERCENT);
        } catch (IOException | RuntimeException e) {
            LOGGER.info("[ramWatch] off: cannot read the memory of this system ({})", e.toString());
            return;
        }
        long last = now(), lastGc = gcMs();
        while (true) {
            try {
                Thread.sleep(1000);
                long gap = now() - last - 1000, gc = gcMs();
                check(read(), gap, gc - lastGc);
                last = now();
                lastGc = gc;
            } catch (InterruptedException e) {
                return;
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                LOGGER.warn("[ramWatch] reading skipped: {}", e.toString());
            }
        }
    }

    private void check(Reading r, long gap, long gc) {
        recent.add(r);
        while (r.at - recent.peek().at > TREND_MS) {
            recent.poll();
        }
        boolean entered = !critical && (r.percent() >= ENTER_PERCENT || r.stopped >= ENTER_WAIT);
        if (entered) {
            critical = true;
            since = r.at;
            lowest = r.free;
        } else if (critical && r.percent() < LEAVE_PERCENT && r.stopped < LEAVE_WAIT) {
            critical = false;
            LOGGER.warn("[ramWatch] back to normal after {} s: {}% in use, lowest free RAM was {}", (r.at - since) / 1000, r.percent(), gb(lowest));
        }
        if (!critical) {
            return;
        }
        lowest = Math.min(lowest, r.free);
        boolean frozeNow = isNew(RENDER) | isNew(SERVER);
        boolean worse = lastFree - r.free >= DROP_MB && r.at - lastLine >= MIN_GAP_MS;
        if (entered || frozeNow || worse || gap >= STUCK_MS || r.at - lastLine >= REPEAT_MS) {
            lastLine = r.at;
            lastFree = r.free;
            Reading old = recent.peek();
            Runtime java = Runtime.getRuntime();
            String frozen = gap < STUCK_MS ? "" : " | the whole game stopped for " + gap / 1000 + " s (" + gc / 1000.0 + " s of it Java garbage collection)";
            LOGGER.warn("[ramWatch] CRITICAL {}% RAM in use, {} free of {}, swap {} of {}, stopped waiting for memory {}% of the last 10 s"
                    + " | game {} + {} in swap (Java heap {} of {}), other programs and system {} | last {} s: game {}, others {}, swap {} | {}{}",
                r.percent(), gb(r.free), gb(r.total), gb(r.swap), gb(r.swapTotal), r.stopped,
                gb(r.game), gb(r.gameSwap), gb((java.totalMemory() - java.freeMemory()) >> 20), gb(java.maxMemory() >> 20), gb(r.used() - r.game),
                (r.at - old.at) / 1000, change(r.game - old.game), change(r.used() - r.game - old.used() + old.game), change(r.swap - old.swap),
                activity.get(), frozen + stuck(RENDER) + stuck(SERVER));
        }
    }

    private static boolean isNew(Beat beat) {
        boolean stuck = beat.stuckMs() >= STUCK_MS, fresh = stuck && !beat.reported;
        beat.reported = stuck;
        return fresh;
    }

    private static String stuck(Beat beat) {
        long ms = beat.stuckMs();
        Thread thread = beat.thread;
        if (ms < STUCK_MS || thread == null) {
            return "";
        }
        StringBuilder out = new StringBuilder("\n  " + beat.name + " stuck for " + ms / 1000 + " s at:");
        StackTraceElement[] stack = thread.getStackTrace();
        for (int i = 0; i < Math.min(stack.length, 15); i++) {
            out.append("\n    ").append(stack[i]);
        }
        return out.toString();
    }

    private Reading read() throws IOException {
        String mem = Files.readString(proc.resolve("meminfo")), self = Files.readString(proc.resolve("self/status"));
        long swapTotal = mb(mem, "SwapTotal:");
        return new Reading(now(), mb(mem, "MemTotal:"), mb(mem, "MemAvailable:"), swapTotal, swapTotal - mb(mem, "SwapFree:"),
            mb(self, "RssAnon:") + mb(self, "RssShmem:"), mb(self, "VmSwap:"), waiting());
    }

    // 0 on kernels without pressure information.
    private double waiting() {
        try {
            String text = Files.readString(proc.resolve("pressure/memory"));
            int at = text.indexOf("avg10=", text.indexOf("full")) + 6;
            return Double.parseDouble(text.substring(at, text.indexOf(' ', at)));
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private static long mb(String text, String key) {
        int at = text.indexOf(key);
        if (at < 0) {
            throw new IllegalStateException("no " + key);
        }
        return Long.parseLong(text.substring(at + key.length(), text.indexOf("kB", at)).trim()) / 1024;
    }

    private static long gcMs() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(GarbageCollectorMXBean::getCollectionTime).sum();
    }

    private static String gb(long mb) {
        return String.format(Locale.ROOT, "%.1f GB", mb / 1024.0);
    }

    private static String change(long mb) {
        return String.format(Locale.ROOT, "%+d MB", mb);
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }
}
