package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ActionEntry;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.client.input.ParCoolKeyBinds;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.InteractingWallDirection;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.action.impl.SlideDown;
import com.alrex.parcool.common.action.impl.WallRun;
import com.pipinha.skybound.parcool.LedgeSeeker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sliding shares the key with grabbing, so it only starts when there is nothing to climb. */
@Mixin(SlideDown.class)
public abstract class SlideDownMixin extends ContinuableAction {
    @Unique
    private static final int pipinha$LAST_WALL_RUN_TICK = 12;
    @Unique
    private static final int pipinha$WALL_RUN_COOLDOWN = 20;

    private SlideDownMixin(Parkourability parkourability, ActionEntry<? extends Action> entry) {
        super(parkourability, entry);
    }

    // canContinue() calls canStart() too: a slide in progress is only ended by the grab itself.
    @Inject(method = "canStart", at = @At("RETURN"), cancellable = true)
    private void pipinha$climbFirst(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || this.isDoing()) {
            return;
        }
        if (((LedgeSeeker) this.parkourability.get(ParCoolActions.HANG_ON)).pipinha$isAboutToGrab() || this.pipinha$isAboutToRunUp()) {
            cir.setReturnValue(false);
        }
    }

    /** The slide would block the vertical run, which starts up to 12 ticks after the jump. */
    @Unique
    private boolean pipinha$isAboutToRunUp() {
        WallRun wallRun = this.parkourability.get(ParCoolActions.WALL_RUN);
        int sinceLast = wallRun.getTickSinceStarted();
        Player player = this.parkourability.player();
        if (sinceLast >= 0 && sinceLast < pipinha$WALL_RUN_COOLDOWN
                || ((WallRunAccessor) wallRun).pipinha$getTickAfterJump() >= pipinha$LAST_WALL_RUN_TICK
                || !ParCoolKeyBinds.JUMP.state().isDown()
                || player.getLookAngle().y <= 0.0
                || !this.parkourability.permit(ParCoolActions.WALL_RUN)
                || !this.parkourability.get(ParCoolActions.SUPER_SPRINT).isDoing()) {
            return false;
        }
        InteractingWallDirection wall = this.parkourability.getAdditionalProperties().getDefaultWallInteraction();
        return wall != null && wall.asVec().dot(Vec3.directionFromRotation(0.0F, player.getYRot())) > Math.sqrt(0.5);
    }
}
