package com.pipinha.curiosfix.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.pipinha.curiosfix.client.QuarkIconRedraw;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.violetmoon.quark.base.client.handler.ClientUtil;
import org.violetmoon.quark.content.management.client.screen.widgets.MiniInventoryButton;

import java.util.function.BooleanSupplier;

/** Lets QuarkButtonsOnTop draw the icon again, with the same sprite choice as renderWidget. */
@Mixin(value = MiniInventoryButton.class, remap = false)
public abstract class QuarkInventoryButtonMixin implements QuarkIconRedraw {

    @Shadow
    @Final
    private int spriteType;

    @Shadow
    private BooleanSupplier shiftTexture;

    @Override
    public void pipinha_curiosfix$redrawIcon(GuiGraphics graphics) {
        Button self = (Button) (Object) this;
        if (!self.visible) {
            return;
        }
        int width = self.getWidth();
        int height = self.getHeight();
        int v = 25 + (self.isHovered() ? height : 0) + (this.shiftTexture.getAsBoolean() ? height * 2 : 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(ClientUtil.GENERAL_ICONS, self.getX(), self.getY(), this.spriteType * width, v, width, height);
    }
}
