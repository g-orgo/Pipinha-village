package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import dev.ryanhcode.sable.Sable;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dedicated servers kick who floats for 4 seconds, and hanging from a contraption has no world block around. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerFloatingMixin {
    @Shadow
    private boolean clientIsFloating;
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void pipinha$hangingIsNotFloating(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!this.clientIsFloating || Sable.HELPER.getTrackingSubLevel(this.player) == null) {
            return;
        }
        Parkourability parkourability = Parkourability.get(this.player);
        ContinuableAction[] holds = {
                parkourability.get(ParCoolActions.HANG_ON),
                parkourability.get(ParCoolActions.HANG_DOWN),
                parkourability.get(ParCoolActions.POLE_CLIMB)
        };
        for (ContinuableAction hold : holds) {
            if (hold.isDoing()) {
                this.clientIsFloating = false;
                return;
            }
        }
    }
}
