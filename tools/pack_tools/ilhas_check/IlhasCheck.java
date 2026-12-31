import com.google.gson.*;
import com.mojang.serialization.MapCodec;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.*;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.*;

/**
 * Loads the pipinha_ilhas density functions and noise settings with the real Minecraft registry
 * loader (vanilla classes plus the Lithostitched density functions, no game and no mod loader)
 * and samples the island layout on a grid. Args: pack dir, seed, half size, step, output csv.
 */
public class IlhasCheck {
    static DensityFunction.FunctionContext at(int x, int y, int z) {
        return new DensityFunction.SinglePointContext(x, y, z);
    }

    static boolean started;

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void start() throws Exception {
        if (started) return;
        started = true;
        SharedConstants.tryDetectVersion();
        String base = "dev.worldgen.lithostitched.impl.worldgen.densityfunction.";
        Bootstrap.bootStrap();
        MappedRegistry reg = (MappedRegistry) BuiltInRegistries.DENSITY_FUNCTION_TYPE;
        for (var f : MappedRegistry.class.getDeclaredFields())
            if (f.getType() == boolean.class) { f.setAccessible(true); f.setBoolean(reg, false); }
        for (String[] t : new String[][]{{"axis", "AxisDensityFunction"}, {"floor", "FloorDensityFunction"}, {"cellular", "CellularDensityFunction"}, {"shift", "ShiftDensityFunction"}}) {
            var f = Class.forName(base + t[1]).getDeclaredField("DATA_CODEC");
            f.setAccessible(true);
            reg.register(ResourceKey.create(Registries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath("lithostitched", t[0])),
                (MapCodec) f.get(null), RegistrationInfo.BUILT_IN);
        }
        reg.freeze();
    }

    /** Registries of the datapack for a world seed (Lithostitched keeps the seed in a static field). */
    static RegistryAccess load(String pack, long seed) throws Exception {
        start();
        Class.forName("dev.worldgen.lithostitched.impl.LithostitchedInternalHooks").getField("WORLD_SEED").setLong(null, seed);

        PackResources vanilla = ServerPacksSource.createVanillaPackSource();
        PackResources mine = new PathPackResources(new PackLocationInfo("ilhas", Component.literal("ilhas"), PackSource.DEFAULT, Optional.empty()), Path.of(pack));
        var rm = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(vanilla, mine));
        RegistryAccess builtin = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        return RegistryDataLoader.load(rm, builtin, List.of(
            new RegistryDataLoader.RegistryData<>(Registries.NOISE, NormalNoise(), false),
            new RegistryDataLoader.RegistryData<>(Registries.DENSITY_FUNCTION, DensityFunction.DIRECT_CODEC, false),
            new RegistryDataLoader.RegistryData<>(Registries.NOISE_SETTINGS, NoiseGeneratorSettings.DIRECT_CODEC, false)));
    }

    public static void main(String[] a) throws Exception {
        long seed = Long.parseLong(a[1]);
        RegistryAccess access = load(a[0], seed);
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).get(ResourceLocation.parse("pipinha:ilhas_flutuantes"));
        System.out.println("LOADED noise_settings pipinha:ilhas_flutuantes");
        RandomState rs = RandomState.create(settings, access.lookupOrThrow(Registries.NOISE), seed);
        var sampler = rs.sampler();
        var r = rs.router();
        BlockPos spawn = sampler.findSpawnPosition();
        int half = Integer.parseInt(a[2]), step = Integer.parseInt(a[3]);
        long t0 = System.nanoTime(); int n = 0;
        try (PrintWriter out = new PrintWriter(a[4])) {
            out.println("#spawn," + spawn.getX() + "," + spawn.getZ());
            var lines = new java.util.concurrent.ConcurrentSkipListMap<Integer, String>();
            var pool = new java.util.concurrent.ForkJoinPool(3);
            pool.submit(() -> java.util.stream.IntStream.range(0, 2 * half / step).parallel().forEach(i -> {
              int x = -half + i * step; var row = new StringBuilder();
              for (int z = -half; z < half; z += step) {
                int top = -999, bottom = -999;
                // Columns whose density never gets above 0 are void. Mask via the preliminary island density.
                for (int y = 200; y >= -56; y -= 4) if (Islands.solid(rs, settings, x, y, z)) { if (top == -999) top = y; bottom = y; }
                int prelim = -999;
                for (int y = 320; y >= -64; y -= 8) if (r.initialDensityWithoutJaggedness().compute(at(x, y, z)) > 0.390625) { prelim = y; break; }
                var c = at(x, 64, z);  // surface climate: below Y 8 the continentalness is the distance to the coast
                row.append(String.format(Locale.ROOT, "%d,%d,%d,%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f%n", x, z, top, bottom, prelim, r.temperature().compute(c),
                    r.vegetation().compute(c), r.continents().compute(c), r.erosion().compute(c), r.ridges().compute(c)));
              }
              lines.put(x, row.toString());
            })).get();
            for (String row : lines.values()) { out.print(row); n += (int) row.lines().count(); }
        }
        System.out.printf("sampled %d columns in %.1f s%n", n, (System.nanoTime() - t0) / 1e9);
        t0 = System.nanoTime();
        for (int i = 0; i < 20000; i++) sampler.sample(i * 7, 16, i * 3);
        System.out.printf("climate sample %.1f us%n", (System.nanoTime() - t0) / 2e7);
    }

    static com.mojang.serialization.Codec<net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters> NormalNoise() {
        return net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters.DIRECT_CODEC;
    }

    /** Solid test without the beardifier and interpolation (cell level markers evaluate directly). */
    static class Islands {
        static boolean solid(RandomState rs, NoiseGeneratorSettings s, int x, int y, int z) {
            return rs.router().finalDensity().compute(at(x, y, z)) > 0;
        }
    }
}
