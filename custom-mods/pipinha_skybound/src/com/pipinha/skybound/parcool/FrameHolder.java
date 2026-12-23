package com.pipinha.skybound.parcool;

import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;

/** Added to every ParCool action: the contraption it is (or was last) being done on. */
public interface FrameHolder {
    @Nullable
    SubLevel pipinha$getContraption();

    void pipinha$setContraption(@Nullable SubLevel subLevel);
}
