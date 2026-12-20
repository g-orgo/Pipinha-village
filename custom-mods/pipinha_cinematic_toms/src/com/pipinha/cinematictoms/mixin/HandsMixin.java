package com.pipinha.cinematictoms.mixin;

import com.mojang.logging.LogUtils;
import dev.dyslexic.cinematic.client.Anim;
import dev.dyslexic.cinematic.client.Hands;
import dev.dyslexic.cinematic.client.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// On the way out Cinematic lifts the hands off the work and leaves them there while the camera goes
// back to the eyes. That suits a table, with the hands low. On an upright face at eye height (the
// terminal, a crafter on a wall) the eyes end up right behind the hands, so the arms stand up in
// front of the view. There the hands drop out of the view first, before the camera moves.
@Mixin(value = Hands.class, remap = false)
public abstract class HandsMixin {
    @Unique
    private static final Logger pipinha$LOGGER = LogUtils.getLogger();
    @Unique
    private static final double pipinha$NEAR = 0.4;
    @Unique
    private static final double pipinha$HIGH = 0.45;
    @Unique
    private static boolean pipinha$dropFirst;

    @Shadow
    private static Vec3 outroRight;
    @Shadow
    private static Vec3 outroLeft;

    @Shadow
    static Vec3 hidden(boolean right, Vec3 camera, float cameraYaw) {
        throw new AssertionError();
    }

    @Inject(method = "beginOutro", at = @At("TAIL"))
    private static void pipinha$judgeHands(CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        pipinha$dropFirst = false;
        if (player == null || Scene.station == null) {
            return;
        }
        Vec3 eye = player.position().add(0.0, player.getEyeHeight(), 0.0);
        Vec3 forward = Scene.station.forward();
        pipinha$dropFirst = pipinha$inTheFace(outroRight.subtract(eye), forward) || pipinha$inTheFace(outroLeft.subtract(eye), forward);
        pipinha$LOGGER.info("[CinematicExit] {} dropFirst={} right={} left={} (hands from the eyes)", Scene.station.kind(), pipinha$dropFirst,
                outroRight.subtract(eye), outroLeft.subtract(eye));
    }

    @Unique
    private static boolean pipinha$inTheFace(Vec3 fromEye, Vec3 forward) {
        return fromEye.dot(forward) < pipinha$NEAR && fromEye.y > -pipinha$HIGH;
    }

    @Inject(method = "depart", at = @At("HEAD"), cancellable = true)
    private static void pipinha$dropFirst(Vec3 from, boolean right, double u, Vec3 camera, float cameraYaw, CallbackInfoReturnable<Vec3> cir) {
        if (pipinha$dropFirst) {
            cir.setReturnValue(Anim.lerp(from, hidden(right, camera, cameraYaw), Anim.inOutCubic(Anim.window(u, 0.0, 0.4))));
        }
    }
}
