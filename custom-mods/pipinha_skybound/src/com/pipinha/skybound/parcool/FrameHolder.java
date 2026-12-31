package com.pipinha.skybound.parcool;

import com.pipinha.skybound.hull.Hull;
import javax.annotation.Nullable;

/** Added to every ParCool action: the contraption it is (or was last) being done on. */
public interface FrameHolder {
    @Nullable
    Hull pipinha$getContraption();

    void pipinha$setContraption(@Nullable Hull hull);
}
