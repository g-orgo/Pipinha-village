package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.satisfy.wildernature.core.entity.animal.defensive.ElephantEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tamed elephant: no player is a threat, and the herd area does not limit its fights. */
@Mixin(ElephantEntity.class)
public abstract class ElephantEntityMixin {
    @Inject(method = {"canTargetPlayer", "isValidBabyProtectionThreat"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSparesPlayers(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "limitPursuitRange", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedHasNoHerdArea(CallbackInfo ci) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            ci.cancel();
        }
    }
}
