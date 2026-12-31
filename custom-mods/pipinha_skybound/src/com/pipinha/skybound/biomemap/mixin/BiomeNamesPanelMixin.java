package com.pipinha.skybound.biomemap.mixin;

import com.pipinha.skybound.biomemap.client.BiomeNames;
import com.pipinha.skybound.biomemap.client.MapView;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftblibrary.ui.Panel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts the biome names on the large map, after the map tiles and before the icons. */
@Mixin(value = RegionMapPanel.class, remap = false)
public abstract class BiomeNamesPanelMixin extends Panel implements MapView {
    @Shadow
    @Final
    LargeMapScreen largeMap;
    @Shadow
    int regionMinX;
    @Shadow
    int regionMinZ;
    /** Kept when the panel rebuilds its widgets, with the names already placed. */
    @Unique
    private BiomeNames pipinha$names;

    private BiomeNamesPanelMixin(Panel panel) {
        super(panel);
    }

    @Inject(method = "addWidgets", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"))
    private void pipinha$addNames(CallbackInfo ci) {
        if (pipinha$names == null) {
            pipinha$names = new BiomeNames(this);
        }
        add(pipinha$names);
    }

    @Override
    public ResourceKey<Level> pipinha$dimension() {
        return largeMap.currentDimension();
    }

    @Override
    public int pipinha$regionPixels() {
        return largeMap.getRegionTileSize();
    }

    @Override
    public int pipinha$minRegionX() {
        return regionMinX;
    }

    @Override
    public int pipinha$minRegionZ() {
        return regionMinZ;
    }
}
