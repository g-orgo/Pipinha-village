package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.common.action.impl.HangDown;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.skybound.parcool.ContraptionParkour;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The animation compares the bar with where the player looks, so the bar goes to world directions first. */
@Mixin(HangDown.class)
public abstract class HangDownMixin {
    @ModifyExpressionValue(
            method = {"getBodyDirection", "getBlendFactorOrthogonalToBar"},
            at = {
                    @At(value = "INVOKE", target = "Lcom/alrex/parcool/common/action/impl/HangDown$BarAxis;getOrthogonalVec()Lnet/minecraft/world/phys/Vec3;"),
                    @At(value = "INVOKE", target = "Lcom/alrex/parcool/common/action/impl/HangDown$BarAxis;getPositiveVec()Lnet/minecraft/world/phys/Vec3;")
            })
    private Vec3 pipinha$barToWorld(Vec3 direction) {
        return ContraptionParkour.directionToWorld((Action) (Object) this, direction);
    }
}
