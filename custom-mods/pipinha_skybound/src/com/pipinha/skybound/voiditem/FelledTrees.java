package com.pipinha.skybound.voiditem;

import com.pipinha.skybound.PipinhaSkybound;
import dev.pandasystems.fallingtrees.entity.TreeEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Who cut the tree that is dropping its items. Falling Trees turns the tree into an entity that knows its cutter and
 * drops everything seconds later, inside its own last tick, so an item that shows up during that tick is from the tree.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class FelledTrees {
    /** Without the mod, TreeEntity must never be touched. */
    private static final boolean PRESENT = ModList.get().isLoaded("fallingtrees");

    /** The tree in the middle of its tick on the server, if any. */
    private static Entity ticking;

    private FelledTrees() {
    }

    @SubscribeEvent
    public static void onTreeTick(EntityTickEvent.Pre event) {
        if (PRESENT && event.getEntity() instanceof TreeEntity tree && tree.level() instanceof ServerLevel) {
            ticking = tree;
        }
    }

    @SubscribeEvent
    public static void onTreeTicked(EntityTickEvent.Post event) {
        if (event.getEntity() == ticking) {
            ticking = null;
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ticking = null;
    }

    /** Null when no tree is dropping its items in this level. */
    static Entity cutter(ServerLevel level) {
        // The field, not getOwner(): that one throws when a tree has no owner (it is not saved with the world).
        return ticking != null && ticking.level() == level && !ticking.isRemoved() ? ((TreeEntity) ticking).owner : null;
    }
}
