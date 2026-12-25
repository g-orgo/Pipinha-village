package com.pipinha.skybound.vacuum;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

/**
 * How much of the weather reaches the player's view: 1 over the islands, 0 in the vacuum. Rain is one value for the
 * whole world, so without this the sky, the clouds, the fog and the rain sounds would still follow it in the void.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class VacuumSky {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Two seconds from full weather to none. */
    private static final float STEP = 1.0F / 40.0F;

    private static ClientLevel lastLevel;
    private static float previous = 1.0F;
    private static float current = 1.0F;
    private static boolean logged;

    private VacuumSky() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Entity camera = minecraft.getCameraEntity();
        if (level == null || camera == null) {
            lastLevel = null;
            previous = current = 1.0F;
            return;
        }
        boolean vacuum = level.getBiome(BlockPos.containing(camera.getEyePosition())).is(VacuumBiome.KEY);
        float target = vacuum ? 0.0F : 1.0F;
        previous = current;
        current = Mth.approach(current, target, STEP);
        if (level != lastLevel) {
            lastLevel = level;
            previous = current = target;
        }
        if (vacuum && !logged) {
            logged = true;
            LOGGER.info("[vacuo] player in the void, weather hidden");
        }
    }

    public static float weather(float partialTick) {
        return Mth.lerp(partialTick, previous, current);
    }
}
