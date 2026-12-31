package com.pipinha.cityspacing.mixin;

import com.finndog.moogs_structures.world.structures.GenericJigsawStructure;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.logging.LogUtils;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Houses, towers, ruins and stables (Moog's Voyager and society) only start on nearly flat ground: at most 3 blocks
 * of difference between the centers of up to 5x5 chunks, which no island of the Ilhas Flutuantes has. There the check
 * covers 3x3 chunks and accepts 10 blocks. The void still fails it, so the shore of an island stays free and a larger
 * island, with more interior, gets more of them. Other worlds keep the original rule.
 */
@Mixin(value = GenericJigsawStructure.class, remap = false)
public abstract class IslandStructureTerrainMixin {
    @Unique
    private static final ResourceLocation PIPINHA_ISLANDS =
            ResourceLocation.fromNamespaceAndPath("pipinha", "ilhas_flutuantes");
    @Unique
    private static final int PIPINHA_RADIUS = 1;
    @Unique
    private static final int PIPINHA_HEIGHT_RANGE = 10;

    @Unique
    private static volatile boolean pipinha$logged;

    @ModifyExpressionValue(method = "extraSpawningChecks", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lcom/finndog/moogs_structures/world/structures/GenericJigsawStructure;terrainHeightCheckRadius:Ljava/util/Optional;"))
    private Optional<Integer> pipinha$islandRadius(Optional<Integer> radius, Structure.GenerationContext context, BlockPos pos) {
        return pipinha$onIslands(context) ? radius.map(value -> Math.min(value, PIPINHA_RADIUS)) : radius;
    }

    @ModifyExpressionValue(method = "extraSpawningChecks", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lcom/finndog/moogs_structures/world/structures/GenericJigsawStructure;allowedTerrainHeightRange:Ljava/util/Optional;"))
    private Optional<Integer> pipinha$islandHeightRange(Optional<Integer> range, Structure.GenerationContext context, BlockPos pos) {
        return pipinha$onIslands(context) ? range.map(value -> Math.max(value, PIPINHA_HEIGHT_RANGE)) : range;
    }

    @Unique
    private static boolean pipinha$onIslands(Structure.GenerationContext context) {
        boolean islands = context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator
                && generator.generatorSettings().is(PIPINHA_ISLANDS);
        if (islands && !pipinha$logged) {
            pipinha$logged = true;
            LogUtils.getLogger().info("[islandstructures] terrain check relaxed: radius {}, height range {}",
                    PIPINHA_RADIUS, PIPINHA_HEIGHT_RANGE);
        }
        return islands;
    }
}
