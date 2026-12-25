package com.pipinha.skybound.lod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.skybound.lod.VoidGaps;
import com.pipinha.skybound.voidfog.VoidWorlds;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.dataObjects.transformers.FullDataToRenderDataTransformer;
import com.seibel.distanthorizons.core.util.RenderDataPointUtil;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IClientLevelWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cave culling stretches the block above over dark air. Under a floating island that air may be void, not a cave. */
@Mixin(value = FullDataToRenderDataTransformer.class, remap = false)
public abstract class CaveFillMixin {
    @WrapOperation(method = "setRenderColumnView", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/seibel/distanthorizons/core/util/RenderDataPointUtil;setYMin(JI)J"))
    private static long pipinha$keepUnderside(long data, int bottomY, Operation<Long> original,
            @Local(argsOnly = true) IClientLevelWrapper level, @Local(argsOnly = true) FullDataSourceV2 source,
            @Local(argsOnly = true) LongArrayList column) {
        boolean islands = level.getWrappedMcObject() instanceof Level world && VoidWorlds.isIslands(world.dimension());
        return VoidGaps.canFill(islands, source, column, RenderDataPointUtil.getYMin(data), bottomY)
                ? original.call(data, bottomY) : data;
    }
}
