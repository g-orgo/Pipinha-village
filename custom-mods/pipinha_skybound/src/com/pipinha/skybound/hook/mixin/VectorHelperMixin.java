package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.oe.rehooked.utils.VectorHelper;
import com.pipinha.skybound.hook.CreateHooks;
import com.pipinha.skybound.hook.ShipHooks;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Every ray of ReHooked (the flying hook and the obstacles of the pulled player) goes through here. */
@Mixin(VectorHelper.class)
public abstract class VectorHelperMixin {
    @ModifyReturnValue(
            method = "getFromEntityAndAngle(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/ClipContext$Fluid;DLjava/util/function/Function;)Lnet/minecraft/world/phys/BlockHitResult;",
            at = @At("RETURN"))
    private static BlockHitResult pipinha$hitInWorld(BlockHitResult hit, @Local(argsOnly = true) Entity entity,
            @Local(argsOnly = true) Vec3 angle, @Local(argsOnly = true) double range,
            @Local(argsOnly = true) Function<Entity, Vec3> start) {
        // The same two points ReHooked gives to its own ray.
        return CreateHooks.nearest(entity, start.apply(entity), entity.getEyePosition().add(angle.scale(range)),
                ShipHooks.toWorld(entity.level(), hit));
    }
}
