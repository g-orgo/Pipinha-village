package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Create stock keeper. The first getHoverName of the method is the category title, which is
// drawn on screen, so only the second one (the item being filtered) is changed.
@Mixin(value = StockKeeperRequestScreen.class, remap = false)
public abstract class StockKeeperSearchMixin {
    @ModifyExpressionValue(
        method = "refreshSearchResults",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;",
            ordinal = 1
        )
    )
    private Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
