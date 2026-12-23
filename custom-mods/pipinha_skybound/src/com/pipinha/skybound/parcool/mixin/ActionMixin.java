package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.pipinha.skybound.parcool.FrameHolder;
import dev.ryanhcode.sable.sublevel.SubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Action.class)
public abstract class ActionMixin implements FrameHolder {
    @Unique
    private SubLevel pipinha$contraption;

    @Override
    public SubLevel pipinha$getContraption() {
        return this.pipinha$contraption;
    }

    @Override
    public void pipinha$setContraption(SubLevel subLevel) {
        this.pipinha$contraption = subLevel;
    }
}
