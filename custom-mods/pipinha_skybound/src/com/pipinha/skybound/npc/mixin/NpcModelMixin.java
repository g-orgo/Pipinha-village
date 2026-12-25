package com.pipinha.skybound.npc.mixin;

import com.pipinha.skybound.npc.client.NpcAvatar;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the NPCs after the game and EasyNPC did. */
@Mixin(PlayerModel.class)
public abstract class NpcModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void skybound$pose(LivingEntity entity, float walk, float amount, float age, float headYaw, float pitch,
            CallbackInfo ci) {
        if (entity instanceof PathfinderMob mob) {
            PlayerModel<?> model = (PlayerModel<?>) (Object) this;
            NpcAvatar avatar = NpcAvatar.of(mob, model);
            if (avatar != null) {
                avatar.pose(model, mob, age, headYaw, pitch);
            }
        }
    }
}
