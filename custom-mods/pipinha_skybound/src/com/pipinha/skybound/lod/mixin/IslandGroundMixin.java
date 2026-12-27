package com.pipinha.skybound.lod.mixin;

import com.pipinha.skybound.lod.IslandGround;
import com.seibel.distanthorizons.core.dataObjects.fullData.sources.FullDataSourceV2;
import com.seibel.distanthorizons.core.dataObjects.render.ColumnRenderSource;
import com.seibel.distanthorizons.core.dataObjects.transformers.FullDataToRenderDataTransformer;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IClientLevelWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In every world: the first sections load before the server tells which ones have islands. */
@Mixin(value = FullDataToRenderDataTransformer.class, remap = false)
public abstract class IslandGroundMixin {
    @Inject(method = "transformFullDataToRenderSource", at = @At("HEAD"))
    private static void pipinha$readGround(FullDataSourceV2 source, IClientLevelWrapper level,
            CallbackInfoReturnable<ColumnRenderSource> info) {
        if (source != null && level != null && level.getWrappedMcObject() instanceof Level world
                && world == Minecraft.getInstance().level) {
            IslandGround.read(source, world);
        }
    }
}
