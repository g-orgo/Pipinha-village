package com.pipinha.curiosfix.mixin;

import com.pipinha.curiosfix.client.TextInputFocus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Same as EditBoxMixin, for fields of several lines. */
@Mixin(MultiLineEditBox.class)
public abstract class MultiLineEditBoxMixin {

    @Inject(method = "renderContents", at = @At("HEAD"))
    private void pipinha$reportTyping(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        MultiLineEditBox self = (MultiLineEditBox) (Object) this;
        if (self.isFocused()) {
            TextInputFocus.onDraw(self, () -> self.visible && self.isFocused());
        }
    }
}
