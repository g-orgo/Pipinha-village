package com.pipinha.langfilter.mixin.search;

import com.pipinha.langfilter.search.EnglishNames;
import java.util.List;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Loads the English names right after the current language and before the reload callback,
// which already rebuilds the creative search with them.
@Mixin(value = LanguageManager.class, remap = false)
public abstract class LanguageNamesMixin {
    @Shadow
    private String currentCode;

    @Inject(
        method = "onResourceManagerReload",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;inject(Lnet/minecraft/locale/Language;)V",
            shift = At.Shift.AFTER
        )
    )
    private void pipinha_langfilter$loadEnglish(ResourceManager resources, CallbackInfo ci) {
        if ("en_us".equals(this.currentCode)) {
            EnglishNames.clear();
            return;
        }
        ClientLanguage texts = ClientLanguage.loadFrom(resources, List.of("en_us"), false);
        EnglishNames.load(texts.getLanguageData(), Language.getInstance().getLanguageData());
    }
}
