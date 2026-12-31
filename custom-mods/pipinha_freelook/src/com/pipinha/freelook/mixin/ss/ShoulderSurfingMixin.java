package com.pipinha.freelook.mixin.ss;

import com.github.exopandora.shouldersurfing.client.ShoulderSurfing;
import com.pipinha.freelook.compat.SableCompat;
import com.pipinha.freelook.shoulder.ShoulderRide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turning the body to the crosshair: right from a tilted seat, and never taken for a turn of the vehicle. */
@Mixin(value = ShoulderSurfing.class, remap = false)
public abstract class ShoulderSurfingMixin {

    @ModifyVariable(method = "lookAtPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 pipinha$lookFromSeat(Vec3 position) {
        LocalPlayer player = Minecraft.getInstance().player;
        return SableCompat.isLoaded() && player != null && player.isPassenger()
                ? SableCompat.targetForRider(player, position) : position;
    }

    @Inject(method = "lookAtPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"))
    private void pipinha$followBeforeLooking(Vec3 position, CallbackInfo ci) {
        ShoulderRide.follow();
    }

    @Inject(method = "lookAtPosition(Lnet/minecraft/world/phys/Vec3;)V", at = @At("TAIL"))
    private void pipinha$rememberLook(Vec3 position, CallbackInfo ci) {
        ShoulderRide.remember();
    }
}
