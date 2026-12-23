package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.impl.Castaway;
import com.alrex.parcool.common.action.impl.ClimbUp;
import com.alrex.parcool.common.action.impl.Dive;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.skybound.parcool.ContraptionParkour;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Room to climb or dive must be free of both contraption and world blocks. */
@Mixin({ClimbUp.class, Castaway.class, Dive.class})
public abstract class ClearSpaceMixin {
    @WrapOperation(
            method = {
                    "canStart(Lcom/alrex/parcool/common/action/impl/ClimbUp$RequestContext;)Z",
                    "canStart(Lcom/alrex/parcool/common/action/impl/Castaway$RequestContext;)Z",
                    "checkEnoughSpaceBelow"
            },
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean pipinha$clearOnBothSides(Level level, AABB box, Operation<Boolean> original) {
        return original.call(level, box) && ContraptionParkour.isClearOutside(level, box);
    }
}
