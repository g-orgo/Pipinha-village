package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Refined Storage autocrafter manager: searches by pattern input and output.
@Mixin(
    targets = "com.refinedmods.refinedstorage.common.autocrafting.autocraftermanager.AutocrafterManagerContainerMenu$SubViewGroup",
    remap = false
)
public abstract class RefinedAutocrafterSearchMixin {
    @ModifyExpressionValue(
        method = "hasResource(Ljava/lang/String;Lcom/refinedmods/refinedstorage/api/resource/ResourceKey;)Z",
        at = @At(
            value = "INVOKE",
            target = "Lcom/refinedmods/refinedstorage/common/api/support/resource/ResourceRendering;getDisplayName(Lcom/refinedmods/refinedstorage/api/resource/ResourceKey;)Lnet/minecraft/network/chat/Component;"
        )
    )
    private static Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
