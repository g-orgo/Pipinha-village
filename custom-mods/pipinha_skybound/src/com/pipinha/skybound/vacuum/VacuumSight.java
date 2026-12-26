package com.pipinha.skybound.vacuum;

import com.pipinha.skybound.PipinhaSkybound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Decides when the player sees farther: out in the vacuum, until an island is close. Distant Horizons rebuilds every
 * LOD when its distance changes, so it starts deeper in the vacuum than where it ends and a ship on the edge does not
 * keep switching.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class VacuumSight {
    private static final int INTERVAL = 20;
    /** Vacuum needed on every side to start, in blocks. The vacuum itself begins about 40 blocks from the coast. */
    private static final int MARGIN = 48;

    private static final boolean DISTANT_HORIZONS = ModList.get().isLoaded("distanthorizons");
    private static int ticks;
    private static boolean far;

    private VacuumSight() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!DISTANT_HORIZONS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Entity camera = minecraft.getCameraEntity();
        if (level == null || camera == null) {
            far = false;
            ticks = 0;
            LodDistance.update(false);
            return;
        }
        if (++ticks < INTERVAL) {
            return;
        }
        ticks = 0;
        BlockPos eye = BlockPos.containing(camera.getEyePosition());
        // Without the chunk the game answers plains, which would look like an island.
        if (level.hasChunk(SectionPos.blockToSectionCoord(eye.getX()), SectionPos.blockToSectionCoord(eye.getZ()))) {
            far = VacuumBiome.isVacuum(level, eye) && (far || isSurrounded(level, eye));
        }
        LodDistance.update(far);
    }

    private static boolean isSurrounded(ClientLevel level, BlockPos eye) {
        return VacuumBiome.isVacuum(level, eye.east(MARGIN)) && VacuumBiome.isVacuum(level, eye.west(MARGIN))
                && VacuumBiome.isVacuum(level, eye.north(MARGIN)) && VacuumBiome.isVacuum(level, eye.south(MARGIN));
    }
}
