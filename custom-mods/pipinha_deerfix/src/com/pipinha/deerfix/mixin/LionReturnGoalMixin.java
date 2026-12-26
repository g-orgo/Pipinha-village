package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.satisfy.wildernature.core.entity.ai.goal.animal.LionGoals;
import net.satisfy.wildernature.core.entity.animal.defensive.LionEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A tamed animal stays with its owner instead of walking back to where its group lived. */
@Mixin(LionGoals.ReturnToPrideCenterGoal.class)
public abstract class LionReturnGoalMixin {
    @Shadow
    @Final
    private LionEntity lion;

    @Inject(method = {"canUse", "canContinueToUse"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedHasNoGroup(CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed(this.lion)) {
            cir.setReturnValue(false);
        }
    }
}
