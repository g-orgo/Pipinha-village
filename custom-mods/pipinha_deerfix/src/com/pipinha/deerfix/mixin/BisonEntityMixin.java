package com.pipinha.deerfix.mixin;

import com.pipinha.deerfix.WildPet;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.satisfy.wildernature.core.entity.animal.defensive.BisonEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tamed bison: no player is a threat. */
@Mixin(BisonEntity.class)
public abstract class BisonEntityMixin {
    @Inject(method = "isValidThreat", at = @At("HEAD"), cancellable = true)
    private void pipinha$tamedSparesPlayers(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (WildPet.isTamed((Mob) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
