package com.pipinha.skybound.hook;

import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** Implemented by the ReHooked hook entity. */
public interface ShipHook {
    /** The contraption the hook is holding, or null. */
    @Nullable
    SubLevel pipinha$ship();

    /** The held point in plot coordinates, or null when the hook is not on a contraption. */
    @Nullable
    Vec3 pipinha$grip();
}
