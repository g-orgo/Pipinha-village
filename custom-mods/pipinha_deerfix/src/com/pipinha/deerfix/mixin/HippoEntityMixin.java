package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.satisfy.wildernature.core.entity.animal.defensive.HippoEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tamed hippo: no player is a threat, so it does not yawn at them either. */
@Mixin(HippoEntity.class)
public abstract class HippoEntityMixin {
    @Inject(method = "canTargetPlayer", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSparesPlayers(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updateThreatLevel", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSeesNoThreat(CallbackInfo ci) {
        HippoEntity self = (HippoEntity) (Object) this;
        if (WildPet.isTamed(self)) {
            // Its melee goal only bites at full threat, so a pet sent after a target needs it.
            LivingEntity target = self.getTarget();
            self.setThreatLevel(target != null && target.isAlive() ? 100 : 0);
            ci.cancel();
        }
    }
}
