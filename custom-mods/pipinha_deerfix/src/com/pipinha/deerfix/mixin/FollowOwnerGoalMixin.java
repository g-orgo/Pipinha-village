package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.PetFollow;
import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The vanilla follow goal obeys "wander", the whistle and a running fight, like FollowOwner2Goal. */
@Mixin(FollowOwnerGoal.class)
public abstract class FollowOwnerGoalMixin {
    @Shadow
    @Final
    private TamableAnimal tamable;

    @Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$obeyThePetWheel(CallbackInfoReturnable<Boolean> cir) {
        if (PetFollow.isWandering(this.tamable) || PetFollow.isCalled(this.tamable) || WildPet.isFightingNearOwner(this.tamable)) {
            cir.setReturnValue(false);
        }
    }
}
