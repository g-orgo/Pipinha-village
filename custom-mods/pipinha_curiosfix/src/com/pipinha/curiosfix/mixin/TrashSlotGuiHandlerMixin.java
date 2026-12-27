package com.pipinha.curiosfix.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.pipinha.curiosfix.client.TextInputFocus;
import net.blay09.mods.balm.api.event.client.screen.ScreenInitEvent;
import net.blay09.mods.trashslot.client.TrashSlotGuiHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Replay Mod port (reforgedplaymod) ships its GUI library, jGui, which initializes a hidden
 * screen right after every real screen. TrashSlot treats that as "a non-container screen was
 * opened" and resets the current screen's settings, so the trash slot is never drawn (inventory,
 * Curios and every other container). TrashSlot already skips com.replaymod screens; this extends
 * the same skip to the jGui package. Same fix as the 1.20.1 pack (sunlit_replayfix).
 */
@Mixin(value = TrashSlotGuiHandler.class, remap = false)
public abstract class TrashSlotGuiHandlerMixin {

    @Unique
    private static boolean pipinha_curiosfix$logged;

    @Inject(method = "onScreenInit", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pipinha_curiosfix$skipJGuiScreens(ScreenInitEvent.Post event, CallbackInfo ci) {
        if (event.getScreen() != null && event.getScreen().getClass().getName().startsWith("de.johni0702.minecraft.gui")) {
            if (!pipinha_curiosfix$logged) {
                pipinha_curiosfix$logged = true;
                LogUtils.getLogger().info("[CuriosFix/TrashSlot] skipping jGui screen {} (first occurrence)", event.getScreen().getClass().getName());
            }
            ci.cancel();
        }
    }

    /** TrashSlot's keys (toggle, delete) never check for a focused text field: typing a "t" hid the slot. */
    @Inject(method = "runKeyBindings", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pipinha_curiosfix$notWhileTyping(Screen screen, InputConstants.Type type, int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (type == InputConstants.Type.KEYSYM && TextInputFocus.isTyping()) {
            cir.setReturnValue(false);
        }
    }
}
