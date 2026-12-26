package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.satisfy.wildernature.core.entity.animal.defensive.CassowaryEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cassowary: the warning call has an interval; a tamed one sees no player as a threat. */
@Mixin(CassowaryEntity.class)
public abstract class CassowaryEntityMixin {
    @Inject(method = "isValidTargetPlayer", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSparesPlayers(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "playThreatWarningSound", at = @At("HEAD"), cancellable = true)
    private void pipinha$spacedWarning(CallbackInfo ci) {
        if (!WildPet.tryWarnCall((Mob) (Object) this)) {
            ci.cancel();
        }
    }
}
