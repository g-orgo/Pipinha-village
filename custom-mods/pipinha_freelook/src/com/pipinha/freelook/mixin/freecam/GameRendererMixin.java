package com.pipinha.freelook.mixin.freecam;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.freelook.compat.FreecamCompat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hides the whole HUD, mod layers included, while the free camera is on. Open screens are drawn as usual.
 * The priority keeps these wraps outside Gnetum's (1500), which would otherwise still draw its cached HUD.
 */
@Mixin(value = GameRenderer.class, priority = 2000)
public abstract class GameRendererMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void pipinha$hideHud(Gui gui, GuiGraphics graphics, DeltaTracker delta, Operation<Void> original) {
        if (!FreecamCompat.isSpectating()) {
            original.call(gui, graphics, delta);
        }
    }

    /** Skipped toasts stay queued and show up after leaving the free camera, as with F1. */
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void pipinha$hideToasts(ToastComponent toasts, GuiGraphics graphics, Operation<Void> original) {
        if (!FreecamCompat.isSpectating()) {
            original.call(toasts, graphics);
        }
    }
}
