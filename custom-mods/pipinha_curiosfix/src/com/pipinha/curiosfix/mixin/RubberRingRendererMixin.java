package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.WornPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Beachparty's rubber rings in the Curios belt slot only knew "standing" and "crouching". They are drawn in
 * the torso's frame now, which already carries the crouch, so the mod's own crouch offset is skipped.
 */
@Pseudo
@Mixin(targets = {
        "net.satisfy.beachparty.neoforge.client.integration.CuriosRubberRingRenderer",
        "net.satisfy.beachparty.neoforge.client.integration.CuriosRubberRingAxolotlRenderer",
        "net.satisfy.beachparty.neoforge.client.integration.CuriosRubberRingPelicanRenderer"
})
public abstract class RubberRingRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void pipinha$pushBody(ItemStack stack, SlotContext slotContext, PoseStack poseStack,
            RenderLayerParent<?, ?> parent, MultiBufferSource buffer, int light, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
            CallbackInfo ci) {
        WornPose.pushBody(poseStack, parent.getModel(), "RubberRing (Curios)");
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void pipinha$popBody(ItemStack stack, SlotContext slotContext, PoseStack poseStack,
            RenderLayerParent<?, ?> parent, MultiBufferSource buffer, int light, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
            CallbackInfo ci) {
        poseStack.popPose();
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isCrouching()Z"))
    private boolean pipinha$crouchComesFromBody(boolean crouching) {
        return false;
    }
}
