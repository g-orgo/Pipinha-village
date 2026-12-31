package com.pipinha.skybound.hook;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** Implemented by the ReHooked hook entity. */
public interface ShipHook {
    /** The Sable contraption the hook is on, directly or through a Create one mounted on it, or null. */
    @Nullable
    SubLevel pipinha$ship();

    /** The Create contraption the hook is holding, or null. */
    @Nullable
    AbstractContraptionEntity pipinha$contraption();

    /** The held point in the Create contraption or, without one, in the plot; null when the hook is on neither. */
    @Nullable
    Vec3 pipinha$grip();

    /** Puts the hook where the contraption it holds is now. */
    void pipinha$follow();
}
