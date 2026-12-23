package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ActionEntry;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.action.impl.HangOn;
import com.alrex.parcool.common.action.impl.WallJump;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jumping while hanging and facing the ledge climbs it, even in a corner. */
@Mixin(WallJump.class)
public abstract class WallJumpMixin extends Action {
    private WallJumpMixin(Parkourability parkourability, ActionEntry<? extends Action> entry) {
        super(parkourability, entry);
    }

    @Inject(method = "canStart", at = @At("HEAD"), cancellable = true)
    private void pipinha$climbInstead(CallbackInfoReturnable<Boolean> cir) {
        HangOn hangOn = this.parkourability.get(ParCoolActions.HANG_ON);
        Vec3 ledge = hangOn.isDoing() ? hangOn.getWallVec(1.0F) : null;
        if (ledge != null && ledge.dot(Vec3.directionFromRotation(0.0F, this.parkourability.player().getYRot())) > Math.sqrt(0.5)) {
            cir.setReturnValue(false);
        }
    }
}
