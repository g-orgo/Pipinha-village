package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Rechiseled chisel screen.
@Mixin(targets = "com.supermartijn642.rechiseled.screen.BaseChiselingContainerScreen", remap = false)
public abstract class RechiseledSearchMixin {
    @Shadow
    private static String formattedSearchText;

    @ModifyReturnValue(method = "doesItemMatchSearch", at = @At("RETURN"))
    private boolean pipinha_langfilter$matchEnglish(boolean matched, Item item) {
        if (matched || formattedSearchText.startsWith("@")) {
            return matched;
        }
        String name = EnglishNames.lowercase(item.getDescription());
        return name != null && name.contains(formattedSearchText);
    }
}
