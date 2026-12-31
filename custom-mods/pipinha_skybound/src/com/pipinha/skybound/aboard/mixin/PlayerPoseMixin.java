package com.pipinha.skybound.aboard.mixin;

import com.pipinha.skybound.aboard.PoseRoom;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sneaking aboard a moving contraption lowers the eyes too; see PoseRoom. */
@Mixin(Player.class)
public abstract class PlayerPoseMixin {
    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("RETURN"), cancellable = true)
    private void pipinha$fitAboard(Pose pose, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && PoseRoom.fitsAboard((Player) (Object) this, pose)) {
            cir.setReturnValue(true);
        }
    }
}
