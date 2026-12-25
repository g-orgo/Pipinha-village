package com.pipinha.skybound.lod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.pipinha.skybound.lod.FloatingColumns;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiWorldGenerationStep;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import com.seibel.distanthorizons.api.objects.data.IDhApiFullDataSource;
import com.seibel.distanthorizons.common.wrappers.block.BlockStateWrapper_neoforge;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.DhRoughSurfaceGenerator_neoforge;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IBiomeWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IServerLevelWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The rough generator fills every column from the surface to the world bottom, so islands became pillars. */
@Mixin(value = DhRoughSurfaceGenerator_neoforge.class, remap = false)
public abstract class RoughSurfaceMixin {
    @Shadow @Final private IServerLevelWrapper serverLevelWrapper;
    @Shadow @Final private IBlockStateWrapper snowBlock;

    @WrapOperation(method = "generateSurface", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/DhRoughSurfaceGenerator_neoforge;populateApiDataPoints(Lcom/seibel/distanthorizons/api/objects/data/IDhApiFullDataSource;Ljava/util/ArrayList;IIZLcom/seibel/distanthorizons/core/wrapperInterfaces/block/IBlockStateWrapper;Lcom/seibel/distanthorizons/core/wrapperInterfaces/world/IBiomeWrapper;III)V"))
    private void pipinha$islandColumn(DhRoughSurfaceGenerator_neoforge self, IDhApiFullDataSource source,
            ArrayList<DhApiTerrainDataPoint> points, int waterHeight, int surfaceHeight, boolean cold,
            IBlockStateWrapper block, IBiomeWrapper biome, int maxHeight, int x, int z, Operation<Void> original,
            @Local(argsOnly = true, ordinal = 0) int chunkX, @Local(argsOnly = true, ordinal = 1) int chunkZ,
            @Local(argsOnly = true) byte detailLevel, @Local(ordinal = 0) LongArrayList heights,
            @Share("columns") LocalRef<FloatingColumns> shared) {
        FloatingColumns columns = shared.get();
        if (columns == null) {
            columns = new FloatingColumns((ServerLevel) serverLevelWrapper.getWrappedMcObject(), chunkX * 16, chunkZ * 16,
                    detailLevel, source.getWidthInDataColumns(), heights);
            shared.set(columns);
        }
        int[] spans = waterHeight == Integer.MIN_VALUE ? columns.spans(x, z) : null;
        if (spans == null) {
            original.call(self, source, points, waterHeight, surfaceHeight, cold, block, biome, maxHeight, x, z);
            return;
        }
        IBlockStateWrapper ground = cold ? snowBlock : block;
        points.clear();
        int ceiling = maxHeight;
        for (int i = 0; i < spans.length; i += 2) {
            if (ceiling > spans[i]) {
                points.add(DhApiTerrainDataPoint.create((byte) 0, 0, 15, spans[i], ceiling, BlockStateWrapper_neoforge.AIR, biome));
            }
            points.add(DhApiTerrainDataPoint.create((byte) 0, ground.getLightEmission(), 15, spans[i + 1], spans[i], ground, biome));
            ceiling = spans[i + 1];
        }
        if (ceiling > 0) {
            points.add(DhApiTerrainDataPoint.create((byte) 0, 0, 15, 0, ceiling, BlockStateWrapper_neoforge.AIR, biome));
        }
        source.setApiDataPointColumn(x, z, EDhApiWorldGenerationStep.SURFACE, points);
    }
}
