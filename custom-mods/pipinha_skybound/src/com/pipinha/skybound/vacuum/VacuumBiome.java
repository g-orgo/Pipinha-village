package com.pipinha.skybound.vacuum;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.PipinhaSkybound;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.slf4j.Logger;

/**
 * Gives the void between the floating islands its own biome, pipinha:vacuo (datapack pipinha_ilhas).
 * It is applied when a chunk loads and not by the biome source, so chunks generated before it get it too.
 * A chunk with any block keeps its own biome: a regen may keep an old island where the current layout has only void.
 */
@EventBusSubscriber(modid = PipinhaSkybound.ID)
public final class VacuumBiome {
    public static final ResourceKey<Biome> KEY =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("pipinha", "vacuo"));

    private static final ResourceKey<NoiseGeneratorSettings> ISLANDS = ResourceKey.create(
            Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("pipinha", "ilhas_flutuantes"));
    /**
     * Continentalness 40 blocks away from the coast. In the islands world it only depends on the distance to the
     * coast (CONT_PTS in tools/pack_tools/gen_ilhas_flutuantes.py), so change both together.
     */
    private static final double COAST = 0.33937;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private VacuumBiome() {
    }

    public static boolean isVacuum(Level level, BlockPos pos) {
        return level.getBiome(pos).is(KEY);
    }

    public static boolean isVacuum(Holder<?> biome) {
        return biome.unwrapKey().filter(KEY::equals).isPresent();
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)
                || !(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(ISLANDS)) {
            return;
        }
        ChunkPos pos = chunk.getPos();
        // Ships are stored in far away chunks; Sable gives them the biome of the place they fly over.
        SubLevelContainer ships = SubLevelContainer.getContainer(level);
        if (ships != null && ships.inBounds(pos)) {
            return;
        }
        Holder<Biome> vacuum = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(KEY).orElse(null);
        if (vacuum == null || hasBlocks(chunk)) {
            return;
        }
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        int columns = voidColumns(sampler.continentalness(), pos);
        if (columns == 0) {
            return;
        }
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection section = chunk.getSection(i);
            section.fillBiomesFromNoise(
                    (x, y, z, unused) -> (columns & bit(x & 3, z & 3)) != 0 ? vacuum : section.getNoiseBiome(x & 3, y & 3, z & 3),
                    sampler, QuartPos.fromSection(pos.x), QuartPos.fromSection(chunk.getSectionYFromSectionIndex(i)),
                    QuartPos.fromSection(pos.z));
        }
        if (LOGGED.compareAndSet(false, true)) {
            LOGGER.info("[vacuo] void biome applied, first chunk {} (block {}, {})", pos,
                    SectionPos.sectionToBlockCoord(pos.x), SectionPos.sectionToBlockCoord(pos.z));
        }
    }

    private static boolean hasBlocks(LevelChunk chunk) {
        for (LevelChunkSection section : chunk.getSections()) {
            if (!section.hasOnlyAir()) {
                return true;
            }
        }
        return false;
    }

    /** One bit for each 4x4 block column of the chunk that is far from every island. */
    private static int voidColumns(DensityFunction coast, ChunkPos pos) {
        int columns = 0;
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                var at = new DensityFunction.SinglePointContext(pos.getMinBlockX() + x * 4, 0, pos.getMinBlockZ() + z * 4);
                if (coast.compute(at) < COAST) {
                    columns |= bit(x, z);
                }
            }
        }
        return columns;
    }

    private static int bit(int x, int z) {
        return 1 << (x * 4 + z);
    }
}
