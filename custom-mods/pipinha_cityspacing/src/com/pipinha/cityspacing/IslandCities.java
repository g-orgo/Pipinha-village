package com.pipinha.cityspacing;

/**
 * City center of a grid cell in the Ilhas Flutuantes worlds: most points of the cell are void, so the points of
 * the jitter window are tried in a random order until one holds a whole city on land. Free of game classes so
 * tools/pack_tools/ilhas_check can run the same code outside the game.
 */
public final class IslandCities {
    /** Share of the city circle that must be on land to take a point right away. */
    private static final double GOOD_SHARE = 0.8;
    /** When no point is good enough, the best one of the window is taken if it has at least this many city chunks. */
    private static final int MIN_CITY_CHUNKS = 12;
    /** Distance in chunks between two height samples of Lost Cities (heightSampleSize in config/lostcities/common.toml). */
    private static final int SAMPLE_STEP = 3;

    /** What the choice needs to know about the world, in chunk coordinates. */
    public interface Terrain {
        /** Lost Cities would accept a city in this chunk (its own height sample is inside the profile limits). */
        boolean buildable(int chunkX, int chunkZ);

        /** The corners of the chunk are on land: Lost Cities drops a city chunk with a corner over the void. */
        boolean onLand(int chunkX, int chunkZ);

        /** Radius in blocks Lost Cities gives to a city centered here. */
        float radius(int chunkX, int chunkZ);
    }

    /** Chosen center and its number of city chunks, out of the total of the circle. */
    public record Site(int chunkX, int chunkZ, int cityChunks, int circleChunks, int tried) {
    }

    private IslandCities() {
    }

    /** Best center in the square of (size x size) chunks that starts at minX, minZ; null when no city fits there. */
    public static Site choose(Terrain terrain, long hash, int minX, int minZ, int size, float threshold) {
        int points = size * size;
        int start = (int) Math.floorMod(hash, (long) points);
        int step = (int) Math.floorMod(hash >>> 20, (long) points);
        while (gcd(step, points) != 1) {
            step++;
        }
        Site best = null;
        for (int i = 0; i < points; i++) {
            int point = (int) ((start + (long) i * step) % points);
            int x = minX + point % size;
            int z = minZ + point / size;
            if (!terrain.buildable(x, z)) {
                continue;
            }
            Site site = measure(terrain, x, z, threshold, best == null ? MIN_CITY_CHUNKS : best.cityChunks() + 1, i + 1);
            if (site == null) {
                continue;
            }
            best = site;
            if (site.cityChunks() >= GOOD_SHARE * site.circleChunks()) {
                return site;
            }
        }
        return best;
    }

    /** City chunks of a center; null when there are fewer than the minimum. The cheap check runs first. */
    private static Site measure(Terrain terrain, int centerX, int centerZ, float threshold, int minimum, int tried) {
        float radius = terrain.radius(centerX, centerZ);
        int reach = (int) Math.ceil(radius / 16);
        int circle = 0;
        int chunks = 0;
        for (int pass = 0; pass < 2; pass++) {
            circle = 0;
            chunks = 0;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    // Same formula as Lost Cities' City.getCityFactor.
                    if ((radius - 16 * Math.sqrt(dx * dx + dz * dz)) / radius <= threshold) {
                        continue;
                    }
                    circle++;
                    if (terrain.buildable(centerX + dx, centerZ + dz) && (pass == 0 || isLand(terrain, centerX + dx, centerZ + dz))) {
                        chunks++;
                    }
                }
            }
            if (chunks < minimum) {
                return null;
            }
        }
        return new Site(centerX, centerZ, chunks, circle, tried);
    }

    /** Away from the coast (every height sample around is land) the corners are not looked at: they cost 4 samples. */
    private static boolean isLand(Terrain terrain, int chunkX, int chunkZ) {
        for (int dx = -SAMPLE_STEP; dx <= SAMPLE_STEP; dx += SAMPLE_STEP) {
            for (int dz = -SAMPLE_STEP; dz <= SAMPLE_STEP; dz += SAMPLE_STEP) {
                if (!terrain.buildable(chunkX + dx, chunkZ + dz)) {
                    return terrain.onLand(chunkX, chunkZ);
                }
            }
        }
        return true;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
