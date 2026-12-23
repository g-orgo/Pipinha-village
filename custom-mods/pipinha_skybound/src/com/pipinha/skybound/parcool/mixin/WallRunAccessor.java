package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.impl.WallRun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WallRun.class)
public interface WallRunAccessor {
    @Accessor("tickAfterJump")
    int pipinha$getTickAfterJump();
}
