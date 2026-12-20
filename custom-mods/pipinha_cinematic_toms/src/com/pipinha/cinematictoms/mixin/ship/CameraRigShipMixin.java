package com.pipinha.cinematictoms.mixin.ship;

import com.pipinha.cinematictoms.ship.ShipScene;
import dev.dyslexic.cinematic.client.CameraRig;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CameraRig.class, remap = false)
public abstract class CameraRigShipMixin {
    @Inject(method = "override", at = @At("HEAD"), cancellable = true)
    private static void pipinha$aboard(Vec3 pos, float yaw, float pitch, CallbackInfoReturnable<CameraRig.Pose> cir) {
        CameraRig.Pose pose = ShipScene.camera(pos, yaw, pitch);
        if (pose != null) cir.setReturnValue(pose);
    }
}
