package com.pipinha.skybound.hook.mixin;

import com.pipinha.skybound.hook.Grip;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Commands, waystones, pearls and portals all go through these. The position fixes of the server
 * (moved too fast, moved wrongly) call the connection directly, so they do not cost the player the hook.
 */
@Mixin(ServerPlayer.class)
public abstract class PlayerTeleportMixin {
    @Inject(
            method = {
                    "teleportTo(DDD)V",
                    "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V",
                    "teleportRelative(DDD)V"
            },
            at = @At("HEAD"), require = 3)
    private void pipinha$letGo(CallbackInfo ci) {
        Grip.onTeleport((ServerPlayer) (Object) this);
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at = @At("HEAD"))
    private void pipinha$letGoOnCommand(CallbackInfoReturnable<Boolean> cir) {
        Grip.onTeleport((ServerPlayer) (Object) this);
    }

    @Inject(
            method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
            at = @At("HEAD"))
    private void pipinha$letGoOnPortal(CallbackInfoReturnable<Entity> cir) {
        Grip.onTeleport((ServerPlayer) (Object) this);
    }
}
