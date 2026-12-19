package com.pipinha.emifix;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.copycatsplus.copycats.CCCreativeTabs;
import com.copycatsplus.copycats.config.FeatureToggle;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import net.minecraft.resources.ResourceLocation;

/**
 * Snapshot of the Copycats item ids that are hidden from EMI because their feature toggle is off.
 * Written on the thread that registers EMI and on the render thread (config sync), so it is volatile
 * and always replaced with an immutable set.
 */
public final class DisabledCopycats {
    private static final String NAMESPACE = "copycats";
    private static volatile Set<ResourceLocation> snapshot = Set.of();

    private DisabledCopycats() {
    }

    /** The disabled ids seen at the last refresh. */
    public static Set<ResourceLocation> snapshot() {
        return snapshot;
    }

    /** True when the id is a Copycats item whose feature is disabled in the last snapshot. */
    public static boolean isHidden(ResourceLocation id) {
        return id != null && NAMESPACE.equals(id.getNamespace()) && snapshot.contains(id);
    }

    /** Recomputes the disabled ids and stores them. Returns true when they differ from the previous snapshot. */
    public static boolean refresh() {
        Set<ResourceLocation> current = new HashSet<>();
        collect(CCCreativeTabs.DECORATIVE, current);
        collect(CCCreativeTabs.FUNCTIONAL, current);
        Set<ResourceLocation> next = Set.copyOf(current);
        if (next.equals(snapshot)) {
            return false;
        }
        snapshot = next;
        return true;
    }

    private static void collect(List<? extends ItemProviderEntry<?, ?>> entries, Set<ResourceLocation> out) {
        for (ItemProviderEntry<?, ?> entry : entries) {
            ResourceLocation id = entry.getId();
            if (NAMESPACE.equals(id.getNamespace()) && !FeatureToggle.isEnabled(id)) {
                out.add(id);
            }
        }
    }
}
