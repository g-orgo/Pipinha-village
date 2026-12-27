package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.client.GlideTrunks;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.satisfy.beachparty.client.model.TrunksModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Trunks worn as leggings follow the wearer's legs while gliding. */
@Pseudo
@Mixin(targets = "net.satisfy.beachparty.neoforge.client.renderer.player.layers.TrunksLayer")
public abstract class TrunksLayerMixin {

    @WrapOperation(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/satisfy/beachparty/client/model/TrunksModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void pipinha$glideLegs(TrunksModel<?> trunks, Entity entity, float limbSwing, float limbSwingAmount,
            float ageInTicks, float netHeadYaw, float headPitch, Operation<Void> original) {
        GlideTrunks.rest(trunks);
        original.call(trunks, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        GlideTrunks.follow(trunks, ((RenderLayer<?, ?>) (Object) this).getParentModel(), (LivingEntity) entity,
                ageInTicks);
    }
}
