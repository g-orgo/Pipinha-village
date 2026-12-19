package com.pipinha.cityspacing;

import mcjty.lostcities.LostCities;
import mcjty.lostcities.api.ILostCityInformation;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.setup.Registration;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.City;
import net.minecraft.server.level.ServerLevel;

import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Finds the nearest Lost Cities city to a position without loading or generating chunks: the city center roll
 * (spaced grid or the old per-chunk chance, whichever the world uses), the city shape and the street level all
 * come from Lost Cities itself, which samples the terrain height from the noise generator.
 * Called by kubejs/server_scripts/playerEvents/startingKit.js.
 */
public final class CityLocator {
    /** Search limit around the player, in chunks (12800 blocks). */
    private static final int MAX_RADIUS = 800;
    /** Fewer city chunks than this is a leftover at the edge of an island or of the sea, not a city. */
    private static final int MIN_CITY_CHUNKS = 6;
    private static final int MAX_BUILDING_CHECKS = 64;

    private CityLocator() {
    }

    /** What the search needs to know about a chunk; separate from the game so it can be checked outside it. */
    public interface Probe {
        boolean isCenter(int chunkX, int chunkZ);

        boolean isCity(int chunkX, int chunkZ);

        boolean hasBuilding(int chunkX, int chunkZ);

        /** Y where a player stands on the street of a city chunk. */
        int streetY(int chunkX, int chunkZ);
    }

    /** Block position {x, y, z} of a street of the nearest city, or null when there is none in range. */
    public static int[] findNearest(ServerLevel level, int blockX, int blockZ) {
        long started = System.nanoTime();
        IDimensionInfo provider = Registration.LOSTCITY_FEATURE.get().getDimensionInfo(level);
        ILostCityInformation info = LostCities.lostCitiesImp.getLostInfo(level);
        if (provider == null || info == null) {
            CitySpacing.LOG.warn("[CityLocator] {} has no Lost Cities profile", level.dimension().location());
            return null;
        }
        LostCityProfile profile = provider.getProfile();
        if (profile.CITY_CHANCE < 0) {
            CitySpacing.LOG.warn("[CityLocator] profile {} has no city centers", profile.getName());
            return null;
        }
        Probe probe = new Probe() {
            private ChunkCoord coord(int chunkX, int chunkZ) {
                return new ChunkCoord(provider.getType(), chunkX, chunkZ);
            }

            @Override
            public boolean isCenter(int chunkX, int chunkZ) {
                return City.isCityCenter(coord(chunkX, chunkZ), provider);
            }

            @Override
            public boolean isCity(int chunkX, int chunkZ) {
                return BuildingInfo.isCityRaw(coord(chunkX, chunkZ), provider, profile);
            }

            @Override
            public boolean hasBuilding(int chunkX, int chunkZ) {
                return info.getChunkInfo(chunkX, chunkZ).getBuildingType() != null;
            }

            @Override
            public int streetY(int chunkX, int chunkZ) {
                return BuildingInfo.getBuildingInfo(coord(chunkX, chunkZ), provider).getCityGroundLevel() + 1;
            }
        };
        int[] found = search(probe, blockX, blockZ, cityReach(profile));
        CitySpacing.LOG.info("[CityLocator] nearest city from {},{}: {} ({} ms, profile {})", blockX, blockZ,
                found == null ? "none" : found[0] + "," + found[1] + "," + found[2],
                (System.nanoTime() - started) / 1_000_000, profile.getName());
        return found;
    }

    /** Farthest city chunk from its center, in chunks. */
    public static int cityReach(LostCityProfile profile) {
        return (int) Math.ceil((1.0 - Math.max(0f, profile.CITY_THRESHOLD)) * profile.CITY_MAXRADIUS / 16.0);
    }

    /** Walks square rings around the position and tests the centers from the nearest to the farthest. */
    public static int[] search(Probe probe, int blockX, int blockZ, int reach) {
        int originX = blockX >> 4;
        int originZ = blockZ >> 4;
        PriorityQueue<long[]> centers = new PriorityQueue<>(Comparator.comparingLong(c -> c[0]));
        for (int ring = 0; ring <= MAX_RADIUS; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                int step = Math.abs(dx) == ring ? 1 : 2 * ring;
                for (int dz = -ring; dz <= ring; dz += step) {
                    if (probe.isCenter(originX + dx, originZ + dz)) {
                        centers.add(new long[]{(long) dx * dx + (long) dz * dz, originX + dx, originZ + dz});
                    }
                }
            }
            // Every center at this distance or closer was already seen.
            while (!centers.isEmpty() && centers.peek()[0] <= (long) ring * ring) {
                long[] center = centers.poll();
                int[] street = findStreet(probe, (int) center[1], (int) center[2], reach);
                CitySpacing.LOG.info("[CityLocator] city center at {},{}: {}", center[1] * 16, center[2] * 16,
                        street == null ? "no city there (void, sea or too small)" : "ok");
                if (street != null) {
                    return street;
                }
            }
        }
        return null;
    }

    /** City chunk without a building closest to the center; null when the center did not become a real city. */
    private static int[] findStreet(Probe probe, int centerX, int centerZ, int reach) {
        PriorityQueue<int[]> chunks = new PriorityQueue<>(Comparator.comparingInt(c -> c[0]));
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int distance = dx * dx + dz * dz;
                if (distance <= reach * reach) {
                    chunks.add(new int[]{distance, centerX + dx, centerZ + dz});
                }
            }
        }
        int cityChunks = 0;
        int checked = 0;
        boolean building = false;
        int[] street = null;
        while (!chunks.isEmpty() && (cityChunks < MIN_CITY_CHUNKS || !building || street == null)) {
            int[] chunk = chunks.poll();
            if (!probe.isCity(chunk[1], chunk[2])) {
                continue;
            }
            cityChunks++;
            if (building && street != null) {
                continue;
            }
            if (++checked > MAX_BUILDING_CHECKS) {
                return null;
            }
            if (probe.hasBuilding(chunk[1], chunk[2])) {
                building = true;
            } else if (street == null) {
                street = chunk;
            }
        }
        if (cityChunks < MIN_CITY_CHUNKS || !building || street == null) {
            return null;
        }
        return new int[]{street[1] * 16 + 8, probe.streetY(street[1], street[2]), street[2] * 16 + 8};
    }
}
