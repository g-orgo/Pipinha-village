import com.pipinha.cityspacing.CityGrid;
import com.pipinha.cityspacing.IslandCities;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;

/**
 * Cities of the Ilhas Flutuantes for several seeds, without the game: the real terrain of the datapack and the
 * real choice of pipinha_cityspacing (compiled from its source). The height sampling (heightSampleSize 3), the
 * radius and the city circle repeat Lost Cities 8.4.6; buildings and streets are not simulated.
 * Args: pack dir, number of seeds, cells around 0,0, city min and max radius, threshold, min and max height,
 * config/pipinha_cityspacing.properties.
 */
public class CitiesCheck {
    static class World implements IslandCities.Terrain {
        final NoiseBasedChunkGenerator generator; final RandomState state;
        final LevelHeightAccessor box = LevelHeightAccessor.create(-64, 384);
        final Map<Long, Integer> heights = new ConcurrentHashMap<>();
        final java.util.concurrent.atomic.LongAdder samples = new java.util.concurrent.atomic.LongAdder();
        final int minR, maxR, minH, maxH;

        World(NoiseBasedChunkGenerator g, RandomState s, int minR, int maxR, int minH, int maxH) {
            generator = g; state = s; this.minR = minR; this.maxR = maxR; this.minH = minH; this.maxH = maxH;
        }

        int height(int x, int z) {
            return heights.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL), k -> {
                samples.increment();
                return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, box, state);
            });
        }

        // LostCityTerrainFeature.getHeightmap with heightSampleSize 3.
        static int sample(int c) { return c / 3 * 3 + (c < 0 ? -1 : 1); }

        public boolean buildable(int cx, int cz) {
            int h = height(sample(cx) * 16 + 8, sample(cz) * 16 + 8);
            return h > 0 && h >= minH && h <= maxH;
        }

        public boolean onLand(int cx, int cz) {
            for (int i : new int[]{2, 14}) for (int j : new int[]{2, 14}) if (height(cx * 16 + i, cz * 16 + j) <= -64) return false;
            return true;
        }

        public float radius(int cx, int cz) {
            return minR + new Random(cz * 100001653L + cx * 295075153L).nextInt(Math.max(1, maxR - minR));
        }
    }

    public static void main(String[] a) throws Exception {
        int seeds = Integer.parseInt(a[1]), around = Integer.parseInt(a[2]);
        int minR = Integer.parseInt(a[3]), maxR = Integer.parseInt(a[4]);
        float threshold = Float.parseFloat(a[5]);
        int minH = Integer.parseInt(a[6]), maxH = Integer.parseInt(a[7]);
        Properties config = new Properties();
        try (var in = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of(a[8]))) { config.load(in); }
        CityGrid grid = CityGrid.of(Integer.parseInt(config.getProperty("minGapBlocks")), Integer.parseInt(config.getProperty("jitterBlocks")),
            Integer.parseInt(config.getProperty("islandCellBlocks")), maxR, threshold);
        double chance = Double.parseDouble(config.getProperty("cellCityChance"));
        System.out.printf("cell %d blocks, window %d blocks, min center distance %d blocks%n", grid.cell() * 16, (grid.jitter() + 1) * 16, grid.minCenter() * 16);
        int rolled = 0, cells = 0, homeless = 0, partial = 0; long worst = 0, worstSamples = 0;
        double minGap = 1e9, maxFirst = 0, maxSpawn = 0; int boatOver = 0, wrong = 0; double minEdge = 1e9;
        List<Integer> sizes = new ArrayList<>(); List<Double> first = new ArrayList<>(), nearest = new ArrayList<>(); List<Long> times = new ArrayList<>();
        for (long n = 1; n <= seeds; n++) {
            long seed = new Random(n).nextLong();
            RegistryAccess access = IlhasCheck.load(a[0], seed);
            var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.parse("pipinha:ilhas_flutuantes")));
            RandomState rs = RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), seed);
            var generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(net.minecraft.core.Holder.direct(null)), settings);
            List<double[]> cities = Collections.synchronizedList(new ArrayList<>());
            double[] home = null; World world = new World(generator, rs, minR, maxR, minH, maxH);
            for (int cx = -around; cx <= around; cx++) for (int cz = -around; cz <= around; cz++) {
                cells++;
                long hash = CityGrid.hash(seed, cx, cz);
                if (!CityGrid.hasCity(hash, cx, cz, chance)) continue;
                rolled++;
                long t0 = System.nanoTime(), s0 = world.samples.sum();
                var site = IslandCities.choose(world, hash, grid.windowStart(cx), grid.windowStart(cz), grid.jitter() + 1, threshold);
                long ms = (System.nanoTime() - t0) / 1_000_000; times.add(ms); worst = Math.max(worst, ms); worstSamples = Math.max(worstSamples, world.samples.sum() - s0);
                if (site == null) { homeless++; if (cx == 0 && cz == 0) System.out.println("seed " + seed + ": NO CITY IN THE CELL 0,0"); continue; }
                if (site.cityChunks() < 0.8 * site.circleChunks()) partial++;
                int real = chunks(world, site, threshold).size(); sizes.add(real); wrong = Math.max(wrong, Math.abs(real - site.cityChunks()));
                double[] city = {site.chunkX() * 16 + 8, site.chunkZ() * 16 + 8, 0, site.cityChunks()};
                for (int[] c : chunks(world, site, threshold)) city[2] = Math.max(city[2], Math.hypot(c[0] * 16 + 8 - city[0], c[1] * 16 + 8 - city[1]) + 8);
                cities.add(city);
                if (cx == 0 && cz == 0) {
                    home = city;
                    double[] spawn = spawn(world); int[] boat = boat(world, spawn);
                    double d = Math.hypot(city[0] - boat[0], city[1] - boat[1]); first.add(d); maxFirst = Math.max(maxFirst, d);
                    double edge = 1e9;
                    for (int[] c : chunks(world, site, threshold)) {
                        double dx = Math.max(0, Math.abs(c[0] * 16 + 8 - boat[0]) - 8 - 8.5), dz = Math.max(0, Math.abs(c[1] * 16 + 8 - boat[1]) - 8 - 14);
                        edge = Math.min(edge, Math.hypot(dx, dz));
                    }
                    minEdge = Math.min(minEdge, edge); if (edge <= 0) boatOver++;
                    System.out.printf(Locale.ROOT, "seed %d: first city %.0f,%.0f with %d/%d chunks (%d tries, %d ms); boat %d,%d: %.0f to the center, %.0f to the nearest city chunk%n",
                        seed, city[0], city[1], site.cityChunks(), site.circleChunks(), site.tried(), ms, boat[0], boat[1], d, edge);
                }
            }
            for (int i = 0; i < cities.size(); i++) {
                double near = 1e9;
                for (int j = 0; j < cities.size(); j++) if (i != j) {
                    double[] p = cities.get(i), q = cities.get(j); double d = Math.hypot(p[0] - q[0], p[1] - q[1]);
                    near = Math.min(near, d); minGap = Math.min(minGap, d - p[2] - q[2]);
                }
                nearest.add(near);
            }
        }
        Collections.sort(sizes); Collections.sort(first); Collections.sort(nearest); Collections.sort(times);
        System.out.printf(Locale.ROOT, "%d seeds, %d cells: %d with a city rolled, %d without room (%.1f%%), %d smaller than 80%% of the circle%n", seeds, cells, rolled, homeless, 100.0 * homeless / rolled, partial);
        System.out.printf(Locale.ROOT, "city chunks: min %d, median %d, max %d (the mod counted at most %d off)%n", sizes.get(0), sizes.get(sizes.size() / 2), sizes.get(sizes.size() - 1), wrong);
        System.out.printf(Locale.ROOT, "nearest city center: min %.0f, median %.0f, max %.0f; smallest gap between edges %.0f%n", nearest.get(0), nearest.get(nearest.size() / 2), nearest.get(nearest.size() - 1), minGap);
        System.out.printf(Locale.ROOT, "boat to the first city: median %.0f, max %.0f; boats under a city: %d, closest city chunk to a boat %.0f%n", first.get(first.size() / 2), maxFirst, boatOver, minEdge);
        System.out.printf("time to choose a center: median %d ms, p95 %d ms, max %d ms, max %d height samples%n", times.get(times.size() / 2), times.get(times.size() * 95 / 100), worst, worstSamples);
    }

    static List<int[]> chunks(World w, IslandCities.Site s, float threshold) {
        List<int[]> out = new ArrayList<>(); float r = w.radius(s.chunkX(), s.chunkZ());
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++)
            if ((r - 16 * Math.hypot(dx, dz)) / r > threshold && w.buildable(s.chunkX() + dx, s.chunkZ() + dz) && w.onLand(s.chunkX() + dx, s.chunkZ() + dz))
                out.add(new int[]{s.chunkX() + dx, s.chunkZ() + dz});
        return out;
    }

    /** First chunk with land around 0,0, in square rings like the Lost Cities spawn search. */
    static double[] spawn(World w) {
        for (int ring = 0; ; ring++) for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++)
            if (Math.max(Math.abs(x), Math.abs(z)) == ring && w.height(x * 16 + 8, z * 16 + 8) > -48) return new double[]{x * 16 + 8, z * 16 + 8};
    }

    /** Center of the boat: the void search of islandStartBoat.js (noise part). */
    static int[] boat(World w, double[] spawn) {
        for (int dist = 16; dist <= 1200; dist += 16) for (int dir = 0; dir < 16; dir++) {
            int x = (int) Math.floor(spawn[0] + dist * Math.cos(dir * Math.PI / 8)), z = (int) Math.floor(spawn[1] + dist * Math.sin(dir * Math.PI / 8));
            boolean empty = w.height(x, z) <= -48;
            for (int i = -2; i <= 2 && empty; i++) for (int j = -2; j <= 2 && empty; j++)
                empty = w.height((int) Math.floor(x + i * 20.5 / 2), (int) Math.floor(z + j * 26.0 / 2)) <= -48;
            if (empty) return new int[]{x, z};
        }
        throw new IllegalStateException("no void around the spawn");
    }
}
