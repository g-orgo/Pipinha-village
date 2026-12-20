package com.pipinha.cinematictoms.mixin.ship;

import com.pipinha.cinematictoms.ship.ShipDistance;
import dev.dyslexic.cinematic.station.Sessions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = Sessions.class, remap = false)
public abstract class SessionsShipMixin {
    @Redirect(method = {"openWindow", "valid"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private static double pipinha$distanceAboard(ServerPlayer player, Vec3 point) {
        return ShipDistance.toSqr(player, point);
    }
}
