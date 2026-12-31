package com.pipinha.skybound.hook.mixin;

import com.pipinha.skybound.hook.client.HangAnimator;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Priority above the last step of Punchy Moves (3000), which would leave its falling pose. */
@Mixin(value = PlayerModel.class, priority = 3200)
public abstract class HangingModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void pipinha$hangPose(LivingEntity entity, float walk, float amount, float age, float headYaw, float pitch,
            CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player) {
            HangAnimator.apply(player, (PlayerModel<?>) (Object) this, age, headYaw, pitch);
        }
    }
}
