package com.pipinha.skybound.lod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seibel.distanthorizons.core.dataObjects.render.bufferBuilding.ColumnBox;
import com.seibel.distanthorizons.core.util.RenderDataPointUtil;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With LOD transparency off, the air under an island counts as opaque and hides the island's lower faces. */
@Mixin(value = ColumnBox.class, remap = false)
public abstract class UndersideFacesMixin {
    @WrapOperation(method = "addBoxQuadsToBuilder", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/util/RenderDataPointUtil;getYMax(J)S"))
    private static short pipinha$drawBottom(long below, Operation<Short> original) {
        return RenderDataPointUtil.getAlpha(below) == 0 ? -1 : original.call(below);
    }

    @WrapOperation(method = "makeAdjVerticalQuad", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/seibel/distanthorizons/core/dataObjects/render/bufferBuilding/ColumnBox;applyLightToRangeAndPopulateNewSgements(Lit/unimi/dsi/fastutil/longs/LongArrayList;Lit/unimi/dsi/fastutil/longs/LongArrayList;SSB)V"))
    private static void pipinha$drawSides(LongArrayList segments, LongArrayList result, short start, short end, byte light,
            Operation<Void> original, @Local(ordinal = 0) long adjacent) {
        boolean hiddenByAir = light < 0 && RenderDataPointUtil.getAlpha(adjacent) == 0;
        original.call(segments, result, start, end, hiddenByAir ? (byte) RenderDataPointUtil.getLightSky(adjacent) : light);
    }
}
