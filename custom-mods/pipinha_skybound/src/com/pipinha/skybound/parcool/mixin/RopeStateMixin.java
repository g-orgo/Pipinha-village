package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.grapple.RopeState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.skybound.hull.HullLevel;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.ContraptionParkour;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The rope only bends around blocks that share its coordinates: a bend elsewhere would be millions of blocks away. */
@Mixin(RopeState.class)
public abstract class RopeStateMixin {
    @WrapOperation(
            method = "wrapOnce",
            at = @At(value = "INVOKE", target = "Lcom/alrex/parcool/common/grapple/RopeState;clip(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult pipinha$bendInSameSpace(Level level, Entity owner, Vec3 from, Vec3 to, Operation<HitResult> original) {
        HitResult hit = original.call(level, owner, from, to);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return hit;
        }
        ContraptionFrame frame = ContraptionFrame.current();
        // The level of a Create contraption has only its own blocks.
        boolean same = frame == null ? ContraptionParkour.hullAt(level, block.getLocation()) == null
                : level instanceof HullLevel || frame.hull.equals(ContraptionParkour.hullAt(level, block.getLocation()));
        return same
                ? hit : BlockHitResult.miss(to, Direction.UP, block.getBlockPos());
    }
}
