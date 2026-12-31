package com.pipinha.skybound.rope.mixin;

import com.pipinha.skybound.rope.RopeHelper;
import dev.simulated_team.simulated.network.packets.RopeBreakPacket;
import foundry.veil.api.network.handler.ServerPacketContext;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RopeBreakPacket.class)
public abstract class RopeBreakPacketMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void pipinha$breakSingleRope(ServerPacketContext ctx, CallbackInfo ci) {
        UUID id = ((RopeBreakPacket) (Object) this).uuid();
        RopeHelper.handleBreakPacket(id, ctx.player());
        ci.cancel();
    }
}
