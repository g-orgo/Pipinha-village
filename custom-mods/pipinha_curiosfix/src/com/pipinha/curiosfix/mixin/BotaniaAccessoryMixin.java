package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.curiosfix.client.AccessoryDepth;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Botania places its cosmetic accessories and coats of arms right on the skin, so any armor or clothing
 * hides them. They now rest on top of whatever is worn.
 */
@Pseudo
@Mixin(targets = {
        "velrondevs.botania.common.item.equipment.bauble.CosmeticBaubleItem$Renderer",
        "velrondevs.botania.module.botaniaextras.item.CoatOfArmsItem$Renderer"
}, remap = false)
public abstract class BotaniaAccessoryMixin {

    @WrapOperation(method = "doRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/geom/ModelPart;translateAndRotate(Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void pipinha$rememberPart(ModelPart part, PoseStack poseStack, Operation<Void> original,
            @Local(argsOnly = true) HumanoidModel<?> model, @Share("onHead") LocalBooleanRef onHead) {
        onHead.set(part == model.head);
        original.call(part, poseStack);
    }

    @WrapOperation(method = "doRender", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V"))
    private void pipinha$restOnClothes(PoseStack poseStack, double x, double y, double z, Operation<Void> original,
            @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) ItemStack stack,
            @Share("onHead") LocalBooleanRef onHead) {
        original.call(poseStack, x, y, AccessoryDepth.outside(entity, onHead.get(), z, stack));
    }
}
