package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.CuriosArmorLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The vanilla head layer draws the equipped head item only. It runs again for each Curios head item that
 * no other renderer draws (see CuriosArmorLayer.visibleHeadItems).
 */
@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerMixin {

    private static final String RENDER =
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    @WrapMethod(method = RENDER)
    private void pipinha$drawCurios(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch, Operation<Void> original) {
        original.call(poseStack, buffer, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks,
                netHeadYaw, headPitch);
        int index = entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 0 : 1;
        for (ItemStack piece : CuriosArmorLayer.visibleHeadItems(entity)) {
            float scale = CuriosArmorLayer.headScale(index++);
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            CuriosArmorLayer.setOverride(entity, EquipmentSlot.HEAD, piece);
            try {
                original.call(poseStack, buffer, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks,
                        netHeadYaw, headPitch);
            } finally {
                CuriosArmorLayer.clearOverride();
                poseStack.popPose();
            }
        }
    }

    @WrapOperation(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack pipinha$curiosPiece(LivingEntity entity, EquipmentSlot slot, Operation<ItemStack> original) {
        ItemStack piece = CuriosArmorLayer.overrideFor(entity, slot);
        return piece != null ? piece : original.call(entity, slot);
    }
}
