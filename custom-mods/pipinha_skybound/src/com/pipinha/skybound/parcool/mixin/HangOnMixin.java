package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.ActionEntry;
import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.InteractingWallDirection;
import com.alrex.parcool.common.action.impl.HangOn;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.LedgeReach;
import com.pipinha.skybound.parcool.LedgeSeeker;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Grabs the ledges ParCool skips when falling, sliding or standing in a corner. */
@Mixin(HangOn.class)
public abstract class HangOnMixin extends ContinuableAction implements LedgeSeeker {
    @Unique
    private static final Logger pipinha$LOGGER = LogUtils.getLogger();

    @Shadow
    private HangOn.HangState currentHangState;

    private HangOnMixin(Parkourability parkourability, ActionEntry<? extends Action> entry) {
        super(parkourability, entry);
    }

    @WrapMethod(method = "getHangState")
    private HangOn.HangState pipinha$reachLedge(Operation<HangOn.HangState> original) {
        HangOn.HangState state = original.call();
        if (state != null) {
            return state;
        }
        Player player = this.parkourability.player();
        boolean hanging = this.isDoing();
        InteractingWallDirection held = hanging && this.currentHangState != null ? this.currentHangState.direction() : null;
        InteractingWallDirection wall = this.parkourability.getAdditionalProperties().getDefaultWallInteraction();
        state = LedgeReach.find(player, wall, held, LedgeReach.riseFor(player, hanging));
        if (state != null && !hanging) {
            pipinha$LOGGER.info("[parcoolledge] grabbed a ledge ParCool missed: wall {} -> {}, fall {}, move {}, contraption {}",
                    wall, state.direction(), pipinha$round(player.yo - player.getY()),
                    pipinha$round(state.yCollisionDistance()), ContraptionFrame.current() != null);
        }
        return state;
    }

    @Override
    public boolean pipinha$isAboutToGrab() {
        return this.input().isActive()
                && this.parkourability.permit(this.entry)
                && LedgeReach.isLedgeBelowHands(
                        this.parkourability.player(), this.parkourability.getAdditionalProperties().getDefaultWallInteraction());
    }

    @Unique
    private static double pipinha$round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
