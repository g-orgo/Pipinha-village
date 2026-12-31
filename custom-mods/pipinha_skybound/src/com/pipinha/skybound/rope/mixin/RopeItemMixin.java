package com.pipinha.skybound.rope.mixin;

import com.pipinha.skybound.rope.MultiRopeHolder;
import com.pipinha.skybound.rope.RopeHelper;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.items.rope.RopeItem.RopeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RopeItem.class)
public abstract class RopeItemMixin {
    @Inject(method = "isValidRopeAttachment", at = @At("HEAD"), cancellable = true)
    private static void pipinha$allowUpToThreeRopes(Level level, BlockPos blockPos, CallbackInfoReturnable<Boolean> cir) {
        boolean valid = false;
        if (level.getBlockEntity(blockPos) instanceof SmartBlockEntity smart) {
            RopeStrandHolderBehavior behavior = smart.getBehaviour(RopeStrandHolderBehavior.TYPE);
            if (behavior != null && RopeHelper.ropeCount(behavior) < MultiRopeHolder.MAX_ROPES) {
                valid = true;
            }
        }
        cir.setReturnValue(valid);
    }
}
