package com.pipinha.freelook.mixin.ss;

import com.github.exopandora.shouldersurfing.api.client.world.phys.BlockCollisionPredicate;
import com.github.exopandora.shouldersurfing.api.client.world.phys.IObjectPicker;
import com.github.exopandora.shouldersurfing.api.math.Vec2f;
import com.github.exopandora.shouldersurfing.client.ShoulderSurfing;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.freelook.FreeLookState;
import com.pipinha.freelook.compat.CreateCompat;
import com.pipinha.freelook.compat.SableCompat;
import com.pipinha.freelook.shoulder.CameraTurn;
import com.pipinha.freelook.shoulder.ShoulderRide;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional mixin: while mounted and not free looking in Shoulder Surfing, drops its smooth return of the
 * free look offset and resets it at once. Also turns the camera with the vehicle and stops it at contraptions.
 */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfingCamera", remap = false)
public abstract class ShoulderSurfingCameraMixin implements CameraTurn {

    @Shadow
    private Vec2f rotation;

    @Shadow
    private Vec2f rotationO;

    @Shadow
    private Vec2f renderRotation;

    @Shadow
    private Vec2f rotationOffset;

    @Shadow
    private Vec2f rotationOffsetO;

    @Shadow
    @Final
    private ShoulderSurfing instance;

    @Inject(method = "renderTick(Lnet/minecraft/world/entity/Entity;F)V", at = @At("HEAD"), remap = false)
    private void pipinha$snapOffsetOnRender(Entity entity, float partialTick, CallbackInfo ci) {
        pipinha$snapIfMountedAndNotFreeLooking();
        ShoulderRide.follow();
    }

    /** The vehicle is drawn between two ticks, so the camera gets there together with it. */
    @Inject(method = "renderTick(Lnet/minecraft/world/entity/Entity;F)V", at = @At("TAIL"), remap = false)
    private void pipinha$smoothVehicleTurn(Entity entity, float partialTick, CallbackInfo ci) {
        if (this.instance.isShoulderSurfing()) {
            this.renderRotation = this.renderRotation.subtract(ShoulderRide.pendingTurn(partialTick));
        }
    }

    /** Shoulder Surfing 5.3 looks for blocks by itself and misses the ones of a contraption. */
    @WrapOperation(
            method = "maxZoom",
            at = @At(value = "INVOKE", target = "Lcom/github/exopandora/shouldersurfing/api/client/world/phys/IObjectPicker;clip(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/level/ClipContext;Lcom/github/exopandora/shouldersurfing/api/client/world/phys/BlockCollisionPredicate;)Lnet/minecraft/world/phys/BlockHitResult;"),
            remap = false)
    private static BlockHitResult pipinha$stopAtContraption(
            IObjectPicker picker, BlockGetter level, ClipContext context, BlockCollisionPredicate predicate,
            Operation<BlockHitResult> original, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) float partialTick) {
        BlockHitResult hit = original.call(picker, level, context, predicate);
        Vec3 from = context.getFrom();
        if (SableCompat.isLoaded()) {
            hit = pipinha$nearer(from, hit, SableCompat.clipContraptions(level, entity, from, context.getTo(), partialTick));
        }
        if (CreateCompat.isLoaded()) {
            hit = pipinha$nearer(from, hit, CreateCompat.clipContraptions(entity, from, context.getTo(), partialTick));
        }
        return hit;
    }

    @Unique
    private static BlockHitResult pipinha$nearer(Vec3 from, BlockHitResult hit, BlockHitResult hull) {
        return hull == null || hit.getType() != HitResult.Type.MISS
                && hit.getLocation().distanceToSqr(from) <= hull.getLocation().distanceToSqr(from) ? hit : hull;
    }

    @Override
    public void pipinha$turnBy(float xRot, float yRot) {
        Vec2f turn = new Vec2f(xRot, yRot);
        this.rotation = this.rotation.add(turn).clampX(-90F, 90F);
        this.rotationO = this.rotationO.add(turn).clampX(-90F, 90F);
        this.renderRotation = this.renderRotation.add(turn).clampX(-90F, 90F);
    }

    @Override
    public Vec2f pipinha$rotation() {
        return this.rotation;
    }

    @Override
    public void pipinha$setRotation(Vec2f rotation) {
        this.rotation = rotation;
        this.rotationO = rotation;
        this.renderRotation = rotation;
    }

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void pipinha$snapOffsetOnTick(CallbackInfo ci) {
        pipinha$snapIfMountedAndNotFreeLooking();
    }

    private void pipinha$snapIfMountedAndNotFreeLooking() {
        if (FreeLookState.isMounted() && !this.instance.isFreeLooking()) {
            this.rotationOffset = Vec2f.ZERO;
            this.rotationOffsetO = Vec2f.ZERO;
        }
    }
}
