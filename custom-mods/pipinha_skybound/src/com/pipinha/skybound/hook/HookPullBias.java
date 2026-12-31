package com.pipinha.skybound.hook;

import net.minecraft.world.phys.Vec3;

/** Implemented by the ReHooked client and server hook handlers: W/S offset from the midpoint. */
public interface HookPullBias {
    Vec3 pipinha$pullBias();

    void pipinha$setPullBias(Vec3 bias);
}
