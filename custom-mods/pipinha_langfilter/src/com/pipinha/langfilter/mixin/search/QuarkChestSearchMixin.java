package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.langfilter.search.EnglishNames;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Quark chest search. It accepts "exact" and /regex/, so the English name is tested on its own
// with the same three rules, only when the original search did not match.
@Mixin(targets = "org.violetmoon.quark.content.client.module.ChestSearchingModule$Client", remap = false)
public abstract class QuarkChestSearchMixin {
    @ModifyReturnValue(
        method = "namesMatch(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;)Z",
        at = @At("RETURN")
    )
    private boolean pipinha_langfilter$matchEnglish(boolean matched, ItemStack stack, String search) {
        if (matched || stack.isEmpty()) {
            return matched;
        }
        String name = EnglishNames.lowercase(stack.getHoverName());
        if (name == null) {
            return false;
        }
        String text = search.trim().toLowerCase(Locale.ROOT);
        if (text.length() >= 3 && text.startsWith("\"") && text.endsWith("\"")) {
            return name.equals(text.substring(1, text.length() - 1));
        }
        if (text.length() >= 3 && text.startsWith("/") && text.endsWith("/")) {
            return Pattern.compile(text.substring(1, text.length() - 1)).matcher(name).find();
        }
        return name.contains(text);
    }
}
