package com.pipinha.skybound.hook;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.utils.VectorHelper;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Which hook makes room for a new shot when all of them are in use: the closest to the new target. */
public final class HookSwap {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Aiming at the block halfway between two hooks still leaves up to a block of difference between them. */
    private static final double TIE = 1.0;

    private HookSwap() {
    }

    /** Index of the hook to release. The list goes from the oldest shot to the newest. */
    public static int pick(Player player, List<HookEntity> hooks, float xRot, float yRot, double range) {
        // A hook on its way back holds nothing, so it goes before any hook in use.
        for (int i = 0; i < hooks.size(); i++) {
            if (hooks.get(i).getState() == HookEntity.State.RETRACTING) {
                return i;
            }
        }
        Vec3 target = VectorHelper.getFromEntityAndAngle(player, Vec3.directionFromRotation(xRot, yRot), range)
                .getLocation();
        double[] distances = new double[hooks.size()];
        for (int i = 0; i < distances.length; i++) {
            distances[i] = heldPoint(hooks.get(i), range).distanceTo(target);
        }
        int picked = oldestAmongClosest(distances);
        LOGGER.info("[hookSwap] target {}, distances {}, released #{}", target, distances, picked);
        return picked;
    }

    /** The oldest of the hooks tied for the closest. */
    static int oldestAmongClosest(double[] distances) {
        double closest = Double.MAX_VALUE;
        for (double distance : distances) {
            closest = Math.min(closest, distance);
        }
        for (int i = 0; i < distances.length; i++) {
            if (distances[i] <= closest + TIE) {
                return i;
            }
        }
        return 0;
    }

    /** Where the hook is, or where it is going to land while it is still flying. */
    private static Vec3 heldPoint(HookEntity hook, double range) {
        if (hook.getState() != HookEntity.State.SHOT) {
            return hook.position();
        }
        return VectorHelper.getFromEntityAndAngle(hook, new Vec3(hook.getShotDirection()), range).getLocation();
    }
}
