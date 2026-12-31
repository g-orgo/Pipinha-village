package com.pipinha.skybound.biomemap.client;

import com.pipinha.skybound.biomemap.BiomeForecast;
import com.pipinha.skybound.biomemap.BiomeMapNetwork;
import com.pipinha.skybound.biomemap.BiomeMapNetwork.Reply;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Tiles received from the server, and a number for each biome seen. Client thread only. */
public final class ForecastCache {
    /** Number of the void, where there is nothing to name. */
    static final int NOTHING = 0;
    private static final ResourceLocation VACUUM = ResourceLocation.fromNamespaceAndPath("pipinha", "vacuo");
    private static final int CAPACITY = 1024;

    private static final List<ResourceLocation> BIOMES = new ArrayList<>();
    private static final Map<ResourceLocation, Integer> NUMBERS = new HashMap<>();
    private static final Map<Key, short[]> TILES = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, short[]> eldest) {
            return size() > CAPACITY;
        }
    };
    private static int changes;

    private ForecastCache() {
    }

    private record Key(ResourceKey<Level> dimension, int step, long tile) {
    }

    public static void accept(Reply reply) {
        byte[] cells = reply.cells();
        if (cells.length != BiomeForecast.CELLS * BiomeForecast.CELLS) {
            return;
        }
        short[] numbers = new short[cells.length];
        for (int i = 0; i < cells.length; i++) {
            int index = cells[i] & 255;
            if (index > 0 && index <= reply.palette().size()) {
                numbers[i] = (short) number(reply.palette().get(index - 1));
            }
        }
        TILES.put(new Key(reply.dimension(), reply.step(), reply.tile()), numbers);
        changes++;
    }

    /** The cells of a tile, x first, or null if it was not received. */
    static short[] tile(ResourceKey<Level> dimension, int step, int x, int z) {
        return TILES.get(new Key(dimension, step, BiomeMapNetwork.tileKey(x, z)));
    }

    static int number(ResourceLocation biome) {
        if (biome.equals(VACUUM)) {
            return NOTHING;
        }
        return NUMBERS.computeIfAbsent(biome, id -> {
            BIOMES.add(id);
            return BIOMES.size();
        });
    }

    static ResourceLocation biome(int number) {
        return BIOMES.get(number - 1);
    }

    /** Grows every time a tile arrives. */
    static int changes() {
        return changes;
    }

    static void clear() {
        TILES.clear();
        changes++;
    }
}
