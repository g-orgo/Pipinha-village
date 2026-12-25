package com.pipinha.hudfade.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import sfiomn.legendarysurvivaloverhaul.common.integration.curios.CuriosUtil;

/**
 * Lifts the wetness drop off the temperature symbol below it. The offset in the config of Legendary Survival Overhaul
 * would also lift it when the thermometer takes the place of the symbol, where the drop is right already.
 */
@Mixin(targets = "sfiomn.legendarysurvivaloverhaul.client.render.RenderWetnessGui", remap = false)
public abstract class RenderWetnessGuiMixin {
    @Unique
    private static final int PIPINHA$LIFT = 3;

    @ModifyArg(method = "drawWetness", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private static int pipinha$liftDrop(int y) {
        return CuriosUtil.isThermometerEquipped ? y : y - PIPINHA$LIFT;
    }
}
