package com.pipinha.emifix.mixin;

import dev.emi.emi.jemi.impl.JemiRecipeSlotBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import org.spongepowered.asm.mixin.Mixin;

/**
 * JEI 19.64 added IRecipeSlotBuilder.setPosition(int, int, int, int, HorizontalAlignment, VerticalAlignment),
 * which EMI's JEI bridge does not implement (AbstractMethodError). The slot is placed in the area with the
 * requested alignment, using the 16 px slot size, then the plain position is applied.
 */
@Mixin(targets = "dev.emi.emi.jemi.impl.JemiRecipeSlotBuilder", remap = false)
public abstract class JemiSlotBuilderMixin {
    public IRecipeSlotBuilder setPosition(int areaX, int areaY, int areaWidth, int areaHeight,
            HorizontalAlignment horizontal, VerticalAlignment vertical) {
        int x = areaX + horizontal.getXPos(areaWidth, 16);
        int y = areaY + vertical.getYPos(areaHeight, 16);
        ((JemiRecipeSlotBuilder) (Object) this).setPosition(x, y);
        return (IRecipeSlotBuilder) (Object) this;
    }
}
