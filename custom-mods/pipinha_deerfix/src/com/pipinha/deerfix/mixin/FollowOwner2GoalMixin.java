package com.pipinha.deerfix.mixin;

import com.evandev.redomesticate.content.entity.ai.goal.FollowOwner2Goal;
import com.pipinha.deerfix.PetFollow;
import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Redomesticate gives the follow goal a priority equal to or above the melee goal of most animals, so a
 * following pet dropped its fight to walk back to the owner. Vanilla wolves fight first, then follow.
 */
@Mixin(FollowOwner2Goal.class)
public abstract class FollowOwner2GoalMixin {
    @Shadow
    @Final
    private Mob tamable;

    @Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$fightBeforeFollowing(CallbackInfoReturnable<Boolean> cir) {
        if (PetFollow.isCalled(this.tamable) || WildPet.isFightingNearOwner(this.tamable)) {
            cir.setReturnValue(false);
        }
    }
}
