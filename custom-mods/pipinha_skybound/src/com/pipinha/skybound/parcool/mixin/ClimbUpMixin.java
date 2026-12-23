package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.impl.ClimbUp;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ParCool asks for more room than the body takes, so a wall beside the ledge turned the climb into a short hop. */
@Mixin(ClimbUp.class)
public abstract class ClimbUpMixin {
    @WrapOperation(
            method = "canStart(Lcom/alrex/parcool/common/action/impl/ClimbUp$RequestContext;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean pipinha$fitBody(Level level, AABB box, Operation<Boolean> original) {
        // 0.72 wide down to just under the 0.6 of the player.
        return original.call(level, box) || original.call(level, box.deflate(0.065, 0.0, 0.065));
    }
}
