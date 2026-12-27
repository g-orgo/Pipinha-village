package com.pipinha.curiosfix.mixin;

import com.pipinha.curiosfix.client.GlidePose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Priority above Punchy! Moves' last step (3000), so the glide pose is the one that stays. */
@Mixin(value = PlayerModel.class, priority = 3100)
public abstract class PlayerModelGlideMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void pipinha$glidePose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        GlidePose.apply(entity, (PlayerModel<?>) (Object) this, ageInTicks);
    }
}
