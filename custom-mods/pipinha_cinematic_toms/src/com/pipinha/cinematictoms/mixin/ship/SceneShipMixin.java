package com.pipinha.cinematictoms.mixin.ship;

import com.pipinha.cinematictoms.ship.ShipScene;
import dev.dyslexic.cinematic.client.Scene;
import dev.dyslexic.cinematic.station.StationKind;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Each entry point runs again inside the plot of the contraption; the second call goes through.
@Mixin(value = Scene.class, remap = false)
public abstract class SceneShipMixin {
    @Inject(method = "begin", at = @At("HEAD"), cancellable = true)
    private static void pipinha$begin(BlockPos pos, StationKind kind, CallbackInfo ci) {
        if (ShipScene.begin(pos, kind)) ci.cancel();
    }

    @Inject(method = "moveOver", at = @At("HEAD"), cancellable = true)
    private static void pipinha$moveOver(CallbackInfo ci) {
        if (ShipScene.run(Scene::moveOver)) ci.cancel();
    }

    @Inject(method = "leave", at = @At("HEAD"), cancellable = true)
    private static void pipinha$leave(CallbackInfo ci) {
        if (ShipScene.run(Scene::leave)) ci.cancel();
    }

    @Inject(method = "frame", at = @At("HEAD"), cancellable = true)
    private static void pipinha$frame(CallbackInfo ci) {
        if (ShipScene.run(Scene::frame)) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void pipinha$tick(CallbackInfo ci) {
        if (ShipScene.run(Scene::tick)) ci.cancel();
    }

    @Inject(method = "updateCursor", at = @At("HEAD"), cancellable = true)
    private static void pipinha$updateCursor(CallbackInfo ci) {
        if (ShipScene.run(Scene::updateCursor)) ci.cancel();
    }

    @Inject(method = "steer", at = @At("HEAD"), cancellable = true)
    private static void pipinha$steer(LocalPlayer player, CallbackInfo ci) {
        if (ShipScene.run(() -> Scene.steer(player))) ci.cancel();
    }

    @Inject(method = "movementInput", at = @At("HEAD"), cancellable = true)
    private static void pipinha$movementInput(Input input, CallbackInfo ci) {
        if (ShipScene.run(() -> Scene.movementInput(input))) ci.cancel();
    }

    // Asked when the scene's screen comes back from a recipe page, outside the entry points above:
    // measured against the far away plot, the player always seemed gone and the scene was left.
    @Redirect(method = "stillAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
    private static double pipinha$stillAboard(Vec3 player, Vec3 block) {
        return ShipScene.distance(player, block);
    }
}
