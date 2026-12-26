package com.pipinha.eating.mixin.emote;

import com.pipinha.eating.emote.ChatEmotes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.violetmoon.quark.content.tweaks.client.emote.EmoteHandler;

/** The chat buttons play the Punchy version of the emote instead of the Quark one. */
@Mixin(value = EmoteHandler.class, remap = false)
abstract class EmoteHandlerMixin {

    @Inject(method = "putEmote(Lnet/minecraft/world/entity/Entity;Ljava/lang/String;I)V", at = @At("HEAD"), cancellable = true)
    private static void pipinha_eating$playPunchyEmote(Entity player, String emoteName, int tier, CallbackInfo ci) {
        if (ChatEmotes.play(player, emoteName)) {
            ci.cancel();
        }
    }
}
