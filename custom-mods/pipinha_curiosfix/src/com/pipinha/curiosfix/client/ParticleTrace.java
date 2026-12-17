package com.pipinha.curiosfix.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Temporary diagnostics: the owner sees a fire particle on the character while carrying a lantern, and
 * no mod or resource pack in the pack shows that behaviour in a static scan. Logs, once per distinct
 * particle class and spawner, the particles created on the local player's body (within 1 block
 * horizontally, feet to a bit above the head) with the code that created them.
 * Remove after the owner's test session.
 */
public final class ParticleTrace {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PREFIX = "[CuriosFix/Particles] ";
    private static final int MAX_ENTRIES = 40;
    private static final Set<String> SEEN = new HashSet<>();
    private static final Set<String> PLUMBING = Set.of(
            ParticleTrace.class.getName(),
            "net.minecraft.client.particle.ParticleEngine",
            "net.minecraft.client.renderer.LevelRenderer",
            "net.minecraft.client.multiplayer.ClientLevel",
            "net.minecraft.world.level.Level");

    private ParticleTrace() {
    }

    public static void onAdd(Particle particle) {
        if (SEEN.size() >= MAX_ENTRIES) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Vec3 center = particle.getBoundingBox().getCenter();
        double dx = center.x - player.getX();
        double dz = center.z - player.getZ();
        double dy = center.y - player.getY();
        if (dx * dx + dz * dz > 1.0 || dy < -0.3 || dy > player.getBbHeight() + 0.7) {
            return;
        }
        String spawner = StackWalker.getInstance().walk(frames -> frames
                .filter(f -> !PLUMBING.contains(f.getClassName()) || f.getMethodName().contains("$"))
                .limit(6)
                .map(f -> shortName(f.getClassName()) + "." + f.getMethodName())
                .collect(Collectors.joining(" < ")));
        String key = particle.getClass().getName() + "|" + spawner;
        if (!SEEN.add(key)) {
            return;
        }
        LOGGER.info(PREFIX + "#{} {} at ({}, {}, {}) from player; main={} off={} onFire={} effects={} by {}",
                SEEN.size(), particle.getClass().getName(), round(dx), round(dy), round(dz),
                BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()),
                BuiltInRegistries.ITEM.getKey(player.getOffhandItem().getItem()),
                player.isOnFire(), player.getActiveEffects().size(), spawner);
    }

    private static String round(double value) {
        return String.format("%.2f", value);
    }

    private static String shortName(String className) {
        return className.startsWith("net.minecraft.") ? className.substring(className.lastIndexOf('.') + 1) : className;
    }
}
