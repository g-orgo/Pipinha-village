package com.pipinha.skybound.hook.mixin;

import com.oe.rehooked.handlers.hook.client.CPlayerHookHandler;
import com.oe.rehooked.handlers.hook.def.ICommonPlayerHookHandler;
import com.oe.rehooked.handlers.hook.server.SPlayerHookHandler;
import com.pipinha.skybound.hook.ShipHooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CPlayerHookHandler.class, SPlayerHookHandler.class})
public abstract class PlayerHookHandlerMixin implements ICommonPlayerHookHandler {
    @Inject(method = "update", at = @At("TAIL"))
    private void pipinha$carryHooked(CallbackInfo ci) {
        Player player = this.getOwner().orElse(null);
        if (player != null) {
            ShipHooks.carry(player, this.getHooks());
        }
    }

    /** Overrides the default of the interface: the jump off the rope must not count the contraption twice. */
    @Override
    public Vec3 actualPlayerPositionChange() {
        Player player = this.getOwner().orElse(null);
        Vec3 last = this.getLastPlayerPosition().orElse(null);
        if (player == null || last == null) {
            return Vec3.ZERO;
        }
        return player.position().subtract(last).subtract(ShipHooks.carriedMotion(player, this.getHooks()));
    }
}
