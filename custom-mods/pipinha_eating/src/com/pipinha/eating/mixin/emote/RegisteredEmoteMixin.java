package com.pipinha.eating.mixin.emote;

import com.pipinha.eating.emote.ChatEmotes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import punchymoves.client.emote.EmoteKeybindManager;

/** Punchy! Moves has no translation for emote names; the chat emotes use the names from Quark. */
@Mixin(value = EmoteKeybindManager.RegisteredEmote.class, remap = false)
abstract class RegisteredEmoteMixin {

    @Shadow
    @Final
    private String id;

    @Inject(method = "displayName", at = @At("RETURN"), cancellable = true)
    private void pipinha_eating$translateChatEmote(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(ChatEmotes.name(this.id, cir.getReturnValue()));
    }
}
