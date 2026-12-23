package com.pipinha.curiosfix.client;

import net.minecraft.client.gui.GuiGraphics;

/** Implemented on Quark's MiniInventoryButton by mixin: draws only the icon, without the tooltip. */
public interface QuarkIconRedraw {
    void pipinha_curiosfix$redrawIcon(GuiGraphics graphics);
}
