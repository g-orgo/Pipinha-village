package com.pipinha.skybound.aboard.mixin;

import com.pipinha.skybound.aboard.SteadyTicks;
import me.wesley1808.servercore.common.activation_range.ActivationRange;
import me.wesley1808.servercore.common.config.data.activation_range.ActivationRangeConfig;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** shouldTick is ServerCore's list of entities that never skip a tick. */
@Mixin(value = ActivationRange.class, remap = false)
public abstract class ActivationRangeMixin {
    @Inject(method = "shouldTick", at = @At("HEAD"), cancellable = true)
    private static void pipinha$tickAboard(Entity entity, ActivationRangeConfig config,
            CallbackInfoReturnable<Boolean> cir) {
        if (SteadyTicks.needed(entity)) {
            cir.setReturnValue(true);
        }
    }
}
