package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.client.WornPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Windswept's feather cloak and wooden bucket copy the wearer's pose and then overwrite it with a fresh
 * vanilla one, losing Punchy! Moves and emotes. The copied pose is kept.
 */
@Pseudo
@Mixin(targets = {
        "com.rosemods.windswept.client.layer.FeatherCloakLayer",
        "com.rosemods.windswept.client.layer.WoodenBucketHeadLayer"
})
public abstract class WindsweptWornLayerMixin {

    @WrapOperation(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/HumanoidModel;setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"))
    private void pipinha$keepWearerPose(HumanoidModel<?> model, LivingEntity entity, float limbSwing,
            float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Operation<Void> original) {
        WornPose.logOnce(getClass().getSimpleName());
    }
}
