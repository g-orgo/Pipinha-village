package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.impl.Dive;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.skybound.parcool.ContraptionParkour;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The path ahead of a dive must be free of contraption blocks too. */
@Mixin(Dive.class)
public abstract class DiveMixin {
    @WrapOperation(
            method = "checkEnoughSpace",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean pipinha$clearAhead(Level level, Entity entity, AABB box, Operation<Boolean> original) {
        return original.call(level, entity, box) && ContraptionParkour.isClearOutside(level, box);
    }
}
