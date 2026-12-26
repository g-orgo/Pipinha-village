package com.pipinha.eating.mixin.emote;

import com.pipinha.eating.emote.EmoteWheel;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holding the emote key must not count as pressing it again. */
@Mixin(KeyboardHandler.class)
abstract class EmoteKeyRepeatMixin {

    @Inject(method = "keyPress(JIIII)V", at = @At("HEAD"), cancellable = true)
    private void pipinha_eating$dropEmoteKeyRepeat(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) {
        if (EmoteWheel.swallows(key, scan, action)) {
            ci.cancel();
        }
    }
}
