package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.SynchronizedProperty;
import com.alrex.parcool.common.action.impl.HideInBlock;
import com.pipinha.skybound.parcool.PlotAnchored;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(HideInBlock.class)
public abstract class HideInBlockMixin implements PlotAnchored {
    @Shadow
    @Final
    private SynchronizedProperty<Vec3> propertyHidingPoint;

    @Override
    public Vec3 pipinha$getAnchorPoint() {
        return this.propertyHidingPoint.get();
    }
}
