package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.pipinha.skybound.parcool.FrameHolder;
import com.pipinha.skybound.hull.Hull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Action.class)
public abstract class ActionMixin implements FrameHolder {
    @Unique
    private Hull pipinha$contraption;

    @Override
    public Hull pipinha$getContraption() {
        return this.pipinha$contraption;
    }

    @Override
    public void pipinha$setContraption(Hull hull) {
        this.pipinha$contraption = hull;
    }
}
