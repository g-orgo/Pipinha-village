package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Same as HoverNameSearchMixin, for classes that also show or sort by the name elsewhere:
// only the search method is touched.
@Mixin(
    targets = {
        "dev.ftb.mods.ftblibrary.config.ui.resource.ModalItemStackSelector$ItemStackButton",
        "dev.ftb.mods.ftblibrary.config.ui.resource.SelectItemStackScreen$ItemStackButton",
        "net.satisfy.foundation.client.gui.recipebook.StationRecipeBook",
        "xyz.apex.forge.fantasyfurniture.client.screen.FurnitureStationMenuScreen"
    },
    remap = false
)
public abstract class HoverNameMethodMixin {
    @ModifyExpressionValue(
        method = {"shouldAdd", "refresh", "isItemValid"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private static Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
