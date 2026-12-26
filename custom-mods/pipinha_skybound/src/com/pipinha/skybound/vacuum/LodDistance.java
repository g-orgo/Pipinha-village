package com.pipinha.skybound.vacuum;

import com.mojang.logging.LogUtils;
import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import org.slf4j.Logger;

/**
 * Render distance of Distant Horizons in the vacuum. It goes through its API, which keeps the player's own value in the
 * config untouched. Only load it with DH installed.
 */
final class LodDistance {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Radius in chunks, the unit of the DH option. */
    private static final int VACUUM = 500;
    private static boolean raised;

    private LodDistance() {
    }

    /** A player who already sees as far or farther keeps their own distance. */
    static void update(boolean far) {
        if (!far && !raised || DhApi.Delayed.configs == null) {
            return;
        }
        IDhApiConfigValue<Integer> distance = DhApi.Delayed.configs.graphics().chunkRenderDistance();
        int own = distance.getTrueValue();
        boolean raise = far && own < VACUUM;
        if (raise == raised) {
            return;
        }
        if (raise ? distance.setValue(VACUUM, "Pipinha's Village") : distance.clearValue()) {
            raised = raise;
            LOGGER.info("[vacuo] Distant Horizons distance {} (the player's is {})", raise ? VACUUM : own, own);
        }
    }
}
