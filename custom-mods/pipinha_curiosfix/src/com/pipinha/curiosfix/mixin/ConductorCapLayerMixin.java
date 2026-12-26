package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.CuriosArmorLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Steam 'n' Rails draws conductor caps from the helmet slot only, in its own layer, so a cap in Curios was
 * invisible. The layer runs again for each one; it ignores anything that is not a cap.
 */
@Pseudo
@Mixin(targets = "com.railwayteam.railways.content.conductor.ConductorCapHumanoidLayer")
public abstract class ConductorCapLayerMixin {

    private static final String RENDER =
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    @WrapMethod(method = RENDER)
    private void pipinha$drawCurios(PoseStack poseStack, MultiBufferSource buffer, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch, Operation<Void> original) {
        original.call(poseStack, buffer, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks,
                netHeadYaw, headPitch);
        int index = entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 0 : 1;
        for (ItemStack piece : CuriosArmorLayer.visiblePieces(entity, EquipmentSlot.HEAD)) {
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
