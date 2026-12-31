package com.pipinha.skybound.hook;

import com.oe.rehooked.entities.hook.HookEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Moving the hanging point toward or away from a hook with W and S while hanging from several hooks. */
public final class HookMove {
    /** Blocks the hanging point slides per tick while W or S is held. */
    public static final double SPEED = 0.15;
    /** Largest step accepted from a client in one packet. */
    public static final double MAX_STEP = 0.5;
    /** How far, in blocks, the crosshair may pass from a hook and still aim at it. */
    public static final double AIM_TOLERANCE = 1.5;

    private HookMove() {
    }

    /** Hooks the native pull center counts: pulling and attached to a block. */
    public static List<HookEntity> pulling(Collection<HookEntity> hooks) {
        List<HookEntity> pulling = new ArrayList<>();
        for (HookEntity hook : hooks) {
            if (hook.getState() == HookEntity.State.PULLING && hook.getHitPos().isPresent()) {
                pulling.add(hook);
            }
        }
        return pulling;
    }

    public static Vec3 baseCenter(List<HookEntity> pulling) {
        if (pulling.isEmpty()) {
            return Vec3.ZERO;
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (HookEntity hook : pulling) {
            Vec3 point = hook.position();
            x += point.x;
            y += point.y;
            z += point.z;
        }
        double count = pulling.size();
        return new Vec3(x / count, y / count, z / count);
    }

    /** The midpoint plus the W/S offset, never farther from the midpoint than a hook itself. */
    public static Vec3 target(Vec3 base, Vec3 bias, List<HookEntity> pulling) {
        double length = bias.length();
        if (pulling.size() < 2 || length < 1e-6) {
            return base;
        }
        double max = radius(base, pulling);
        if (max <= 0.0) {
            return base;
        }
        Vec3 offset = length > max ? bias.scale(max / length) : bias;
        return base.add(offset);
    }

    /** Moves the hang point toward the aimed hook for a positive step, away for a negative one. */
    public static Vec3 adjust(Vec3 bias, List<HookEntity> pulling, HookEntity aimed, double amount) {
        if (pulling.size() < 2) {
            return Vec3.ZERO;
        }
        double step = Math.max(-MAX_STEP, Math.min(MAX_STEP, amount));
        if (step == 0.0) {
            return bias;
        }
        Vec3 base = baseCenter(pulling);
        Vec3 toAim = aimed.position().subtract(base);
        double distance = toAim.length();
        if (distance < 1e-6) {
            return bias;
        }
        Vec3 direction = toAim.scale(1.0 / distance);
        Vec3 next = bias.add(direction.scale(step));
        double along = next.dot(direction);
        if (along > distance) {
            // Sliding toward a hook stops on the hook instead of crossing it.
            next = next.subtract(direction.scale(along - distance));
        }
        double max = radius(base, pulling);
        if (max <= 0.0) {
            return Vec3.ZERO;
        }
        double length = next.length();
        if (length > max) {
            next = next.scale(max / length);
        }
        return next;
    }

    private static double radius(Vec3 base, List<HookEntity> pulling) {
        double max = 0.0;
        for (HookEntity hook : pulling) {
            max = Math.max(max, hook.position().distanceTo(base));
        }
        return max;
    }

    /** The pulling hook nearest to the look ray, or null when the crosshair is not on one. */
    public static HookEntity aimed(Player player, List<HookEntity> pulling) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        HookEntity best = null;
        double bestOffset = AIM_TOLERANCE;
        for (HookEntity hook : pulling) {
            Vec3 toHook = hook.position().subtract(eye);
            double along = toHook.dot(look);
            if (along <= 0.0) {
                continue;
            }
            double offset = toHook.subtract(look.scale(along)).length();
            if (offset <= bestOffset) {
                best = hook;
                bestOffset = offset;
            }
        }
        return best;
    }
}
