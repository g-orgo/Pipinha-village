package com.pipinha.skybound.biomemap;

import com.pipinha.skybound.voidfog.VoidWorlds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * The surface biomes the world generator will put in a square of the map, asked from its noise. No chunk is
 * loaded or generated, and the level is only read, so it runs outside the server thread as the generator does.
 */
public final class BiomeForecast {
    /** Cells on each side of a tile. */
    public static final int CELLS = 32;
    public static final int MIN_STEP = 16;
    public static final int MAX_STEP = 2048;
    /**
     * Continentalness on the coast itself, in the islands world. It is the middle of CONT_PTS in
     * tools/pack_tools/gen_ilhas_flutuantes.py, read at Y 0 like VacuumBiome does.
     */
    private static final double SHORE = 0.45;
    /** Above Y 8 the islands have the climate of their surface. */
    private static final int SURFACE = QuartPos.fromBlock(64);
    private static final int MAX_PALETTE = 255;

    private BiomeForecast() {
    }

    /** Cells hold the position in the palette plus one, x first; 0 is the void between the islands. */
    public record Tile(List<ResourceLocation> palette, byte[] cells) {
    }

    public static Tile tile(ServerLevel level, int step, int tileX, int tileZ) {
        BiomeSource source = level.getChunkSource().getGenerator().getBiomeSource();
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        boolean islands = VoidWorlds.isIslands(level);
        return sample(source, source instanceof MultiNoiseBiomeSource ? onSurface(sampler) : sampler,
                islands ? sampler.continentalness() : null, step, tileX, tileZ);
    }

    /** @param coast continentalness that tells the land from the void, or null where there is no void */
    static Tile sample(BiomeSource source, Climate.Sampler sampler, DensityFunction coast, int step, int tileX,
            int tileZ) {
        List<ResourceLocation> palette = new ArrayList<>();
        byte[] cells = new byte[CELLS * CELLS];
        for (int z = 0; z < CELLS; z++) {
            for (int x = 0; x < CELLS; x++) {
                int blockX = (tileX * CELLS + x) * step + step / 2;
                int blockZ = (tileZ * CELLS + z) * step + step / 2;
                if (coast != null
                        && coast.compute(new DensityFunction.SinglePointContext(blockX, 0, blockZ)) < SHORE) {
                    continue;
                }
                Holder<Biome> biome = source.getNoiseBiome(QuartPos.fromBlock(blockX), SURFACE,
                        QuartPos.fromBlock(blockZ), sampler);
                ResourceLocation id = biome.unwrapKey().map(key -> key.location()).orElse(null);
                if (id == null) {
                    continue;
                }
                int index = palette.indexOf(id);
                if (index < 0) {
                    if (palette.size() == MAX_PALETTE) {
                        continue;
                    }
                    index = palette.size();
                    palette.add(id);
                }
                cells[x + z * CELLS] = (byte) (index + 1);
            }
        }
        return new Tile(palette, cells);
    }

    /** Depth 0 is the ground, wherever its height is: it leaves the cave biomes out. */
    static Climate.Sampler onSurface(Climate.Sampler sampler) {
        return new Climate.Sampler(sampler.temperature(), sampler.humidity(), sampler.continentalness(),
                sampler.erosion(), DensityFunctions.zero(), sampler.weirdness(), sampler.spawnTarget());
    }
}
