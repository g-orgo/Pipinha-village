package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.satisfy.wildernature.core.entity.animal.defensive.LionEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lion: the warning call has an interval shared by the pride. A tamed lion no longer sees players as
 * a threat (its owner included), is not tied to the pride centre and wakes up to follow.
 */
@Mixin(LionEntity.class)
public abstract class LionEntityMixin {
    @Shadow
    public abstract void setThreatLevel(int level);

    @Shadow
    public abstract void wakeUp();

    @Redirect(
        method = "startWarning",
        at = @At(
            value = "INVOKE",
            target = "Lnet/satisfy/wildernature/core/entity/animal/defensive/LionEntity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"
        )
    )
    private void pipinha$spacedWarning(LionEntity lion, SoundEvent sound, float volume, float pitch) {
        if (WildPet.tryWarnCall(lion)) {
            lion.playSound(sound, volume, pitch);
        }
    }

    @Inject(method = "triggerRoar", at = @At("HEAD"), cancellable = true)
    private void pipinha$spacedRoar(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (WildPet.isTamed(self) || !WildPet.tryWarnCall(self)) {
            ci.cancel();
        }
    }

    @Inject(method = "updateThreatLevel", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSeesNoThreat(CallbackInfo ci) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            this.setThreatLevel(0);
            ci.cancel();
        }
    }

    @Inject(method = {"updateBabyProtection", "limitPursuitRange"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedLeavesPrideDuties(CallbackInfo ci) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = {"canWarnAtPlayer", "canTargetPlayer"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSparesPlayers(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateSleepState", at = @At("HEAD"), cancellable = true)
    private void pipinha$followingStaysAwake(CallbackInfo ci) {
        if (WildPet.isFollowing((Mob) (Object) this)) {
            this.wakeUp();
            ci.cancel();
        }
    }
}
