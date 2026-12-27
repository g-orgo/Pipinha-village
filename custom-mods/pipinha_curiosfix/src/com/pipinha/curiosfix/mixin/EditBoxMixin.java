package com.pipinha.curiosfix.mixin;

import com.pipinha.curiosfix.client.TextInputFocus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports the text field the player is typing in; see TextInputFocus. */
@Mixin(EditBox.class)
public abstract class EditBoxMixin {

    @Inject(method = "renderWidget", at = @At("HEAD"))
    private void pipinha$reportTyping(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        EditBox self = (EditBox) (Object) this;
        if (self.canConsumeInput()) {
            TextInputFocus.onDraw(self, self::canConsumeInput);
        }
    }
}
