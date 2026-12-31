package com.pipinha.skybound.biomemap.client;

import com.pipinha.skybound.PipinhaSkybound;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import dev.ftb.mods.ftbchunks.client.map.MapManager;
import dev.ftb.mods.ftbchunks.client.map.MapRegion;
import dev.ftb.mods.ftbchunks.client.map.MapRegionData;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * Biomes of the ground already drawn on the map. They win over the forecast: land generated before a change in the
 * world generator keeps the biome it was born with.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID, value = Dist.CLIENT)
public final class ExploredBiomes {
    static final int UNKNOWN = -1;
    /** Blocks on each side of a map region, and of each cell kept from it. */
    private static final int REGION = 512;
    private static final int CELL = 16;
    private static final int CELLS = REGION / CELL;
    /** Height FTB Chunks gives to the columns it never drew. */
    private static final short NOT_DRAWN = -32767;
    private static final long REREAD_MILLIS = 2000L;

    private static final Map<Key, Region> REGIONS = new HashMap<>();
    private static int changes;

    private ExploredBiomes() {
    }

    private record Key(ResourceKey<Level> dimension, int x, int z) {
    }

    private static final class Region {
        short[] numbers;
        long read;
    }

    /** Reads the regions inside a square of blocks. A region is read once, and again only around the player. */
    static void read(ResourceKey<Level> dimension, long minX, long minZ, long maxX, long maxZ) {
        MapManager manager = MapManager.getInstance().orElse(null);
        MapDimension map = manager == null ? null : manager.getDimensions().get(dimension);
        if (map == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (MapRegion region : List.copyOf(map.getRegions().values())) {
            int x = region.pos.x();
            int z = region.pos.z();
            if ((x + 1L) * REGION <= minX || (long) x * REGION >= maxX || (z + 1L) * REGION <= minZ
                    || (long) z * REGION >= maxZ) {
                continue;
            }
            Region kept = REGIONS.computeIfAbsent(new Key(dimension, x, z), key -> new Region());
            if (kept.numbers != null && (now - kept.read < REREAD_MILLIS || !isNearPlayer(dimension, x, z))) {
                continue;
            }
            MapRegionData data = region.getData();
            if (data == null) {
                continue;
            }
            short[] numbers = numbers(manager, data);
            kept.read = now;
            if (!Arrays.equals(numbers, kept.numbers)) {
                kept.numbers = numbers;
                changes++;
            }
        }
    }

    private static boolean isNearPlayer(ResourceKey<Level> dimension, int x, int z) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.level().dimension() == dimension
                && Math.abs(Math.floorDiv(player.getBlockX(), REGION) - x) <= 1
                && Math.abs(Math.floorDiv(player.getBlockZ(), REGION) - z) <= 1;
    }

    private static short[] numbers(MapManager manager, MapRegionData data) {
        short[] numbers = new short[CELLS * CELLS];
        for (int z = 0; z < CELLS; z++) {
            for (int x = 0; x < CELLS; x++) {
                int column = x * CELL + CELL / 2 + (z * CELL + CELL / 2) * REGION;
                numbers[x + z * CELLS] = data.height[column] == NOT_DRAWN ? UNKNOWN
                        : (short) ForecastCache.number(manager.getBiomeKey(data.waterLightAndBiome[column]).location());
            }
        }
        return numbers;
    }

    /** Number of the biome of a column, or UNKNOWN if it was never drawn. */
    static int at(ResourceKey<Level> dimension, int blockX, int blockZ) {
        Region region = REGIONS.get(new Key(dimension, Math.floorDiv(blockX, REGION), Math.floorDiv(blockZ, REGION)));
        return region == null || region.numbers == null ? UNKNOWN
                : region.numbers[Math.floorMod(blockX, REGION) / CELL + Math.floorMod(blockZ, REGION) / CELL * CELLS];
    }

    /** Grows every time the biomes read change. */
    static int changes() {
        return changes;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        REGIONS.clear();
        ForecastCache.clear();
    }
}
