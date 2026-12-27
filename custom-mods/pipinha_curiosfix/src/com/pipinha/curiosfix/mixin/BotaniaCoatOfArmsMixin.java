package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Draws every Botania coat of arms (one shared renderer) at the size of the Witch Pin instead of 0.35. */
@Pseudo
@Mixin(targets = "velrondevs.botania.module.botaniaextras.item.CoatOfArmsItem$Renderer", remap = false)
public abstract class BotaniaCoatOfArmsMixin {

    /** Scale of WITCH_PIN in Botania's CosmeticBaubleItem$Renderer. */
    private static final float PIN_SCALE = 0.2F;

    @WrapOperation(method = "doRender", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void pipinha$pinSize(PoseStack poseStack, float x, float y, float z, Operation<Void> original) {
        original.call(poseStack, Math.copySign(PIN_SCALE, x), Math.copySign(PIN_SCALE, y),
                Math.copySign(PIN_SCALE, z));
    }
}
