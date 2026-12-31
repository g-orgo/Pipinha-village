package com.pipinha.skybound.biomemap.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** What the names need to know about the open map. RegionMapPanel implements it. */
public interface MapView {
    ResourceKey<Level> pipinha$dimension();

    /** Pixels on each side of a region of 512 blocks. */
    int pipinha$regionPixels();

    /** Region at the corner of the scrolled area. */
    int pipinha$minRegionX();

    int pipinha$minRegionZ();
}
