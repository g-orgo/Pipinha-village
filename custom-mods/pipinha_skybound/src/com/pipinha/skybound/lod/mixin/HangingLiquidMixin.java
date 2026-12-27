package com.pipinha.skybound.lod.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.skybound.lod.HangingLiquids;
import com.pipinha.skybound.voidfog.VoidWorlds;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.dataObjects.transformers.FullDataToRenderDataTransformer;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IClientLevelWrapper;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = FullDataToRenderDataTransformer.class, remap = false)
public abstract class HangingLiquidMixin {
    @ModifyVariable(method = "updateOrReplaceRenderDataViewColumnWithFullDataColumn", at = @At("HEAD"), argsOnly = true)
    private static LongArrayList pipinha$hideFalls(LongArrayList column, @Local(argsOnly = true) IClientLevelWrapper level,
            @Local(argsOnly = true) FullDataSourceV2 source) {
        return column != null && level.getWrappedMcObject() instanceof Level world
                && VoidWorlds.isIslands(world.dimension())
                ? HangingLiquids.without(source, column, world.getMinBuildHeight()) : column;
    }
}
