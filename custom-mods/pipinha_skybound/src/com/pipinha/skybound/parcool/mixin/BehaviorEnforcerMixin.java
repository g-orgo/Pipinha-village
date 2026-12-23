package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.BehaviorEnforcer;
import com.pipinha.skybound.parcool.ContraptionFrame;
import java.util.function.Supplier;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Movement targets set by an action on a contraption move together with it. */
@Mixin(BehaviorEnforcer.class)
public abstract class BehaviorEnforcerMixin {
    @ModifyVariable(
            method = {"setMarkerEnforcingPosition", "setMarkerEnforcingMovePoint"},
            at = @At("HEAD"), argsOnly = true, require = 2)
    private Supplier<Vec3> pipinha$bindPoint(Supplier<Vec3> supplier) {
        return ContraptionFrame.bind(supplier, true);
    }

    @ModifyVariable(method = "setMarkerEnforcingDeltaMovement", at = @At("HEAD"), argsOnly = true)
    private Supplier<Vec3> pipinha$bindMotion(Supplier<Vec3> supplier) {
        return ContraptionFrame.bind(supplier, false);
    }
}
