package com.pipinha.skybound.parcool;

import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** ParCool actions tied to one block, whose synchronized point tells which contraption it is on. */
public interface PlotAnchored {
    @Nullable
    Vec3 pipinha$getAnchorPoint();
}
