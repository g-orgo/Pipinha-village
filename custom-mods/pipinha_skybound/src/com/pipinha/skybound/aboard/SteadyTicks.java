package com.pipinha.skybound.aboard;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;

/**
 * Sable moves an entity along with the contraption inside the entity's own tick, by one tick of travel. ServerCore
 * skips some ticks of the entities to save time, and each skipped one leaves the entity behind for good.
 */
public final class SteadyTicks {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;

    private SteadyTicks() {
    }

    public static boolean needed(Entity entity) {
        if (Sable.HELPER.getTrackingSubLevel(entity) == null) {
            return false;
        }
        if (!logged) {
            logged = true;
            LOGGER.info("[aboardTicks] {} is on a contraption, no tick skipped while aboard", entity.getName().getString());
        }
        return true;
    }
}
