package com.pipinha.eating.mixin;

import com.pipinha.eating.BlockClickPriority;
import io.github.memorytoame.immersiveeating.neoforge.client.events.GameplayEvents;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Immersive Eating 1.21.1 cancels the use key itself when a food is held, before the block is
// clicked, and only spares blocks with a vanilla menu. Both of its click handlers ask this method.
@Mixin(value = GameplayEvents.class, remap = false)
public abstract class GameplayEventsMixin {
    @Inject(method = "shouldAllowTargetInteraction", at = @At("RETURN"), cancellable = true, remap = false)
    private static void pipinha_eating$blockTakesTheClick(Minecraft minecraft, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && BlockClickPriority.takesClick(minecraft)) {
            cir.setReturnValue(true);
        }
    }
}
