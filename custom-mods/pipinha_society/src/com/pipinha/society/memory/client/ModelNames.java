package com.pipinha.society.memory.client;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;

// ModernFix lists the model name of every block state (2.8 million) for the model bake events. Blueprint keeps the
// event's map for the whole session and only calls get() on it, which held that list in memory.
public final class ModelNames {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ThreadLocal<List<Set<?>>> OPEN = ThreadLocal.withInitial(ArrayList::new);

    private ModelNames() {
    }

    public static void track(Set<?> names) {
        OPEN.get().add(names);
    }

    // Called when every mod has handled the event on this thread.
    public static void release() {
        for (Set<?> names : OPEN.get()) {
            int count = names.size();
            names.clear();
            if (names instanceof ObjectLinkedOpenHashSet<?> set) {
                set.trim();
            }
            LOGGER.info("[memFix] ModernFix: {} model names released", count);
        }
        OPEN.remove();
    }
}
