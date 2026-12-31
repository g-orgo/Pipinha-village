package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Searches that compare the typed text with the bracketed name ("[Rope]").
@Mixin(
    targets = {
        "at.ridgo8.moreoverlays.itemsearch.GuiRenderer",
        "earth.terrarium.chipped.common.menus.WorkbenchMenu",
        "io.github.chakyl.societytrading.util.ShopData",
        "jagm.classicpipes.inventory.menu.RequestMenu",
        "net.blay09.mods.farmingforblockheads.menu.MarketMenu",
        "net.mehvahdjukaar.sawmill.FilterableRecipe"
    },
    remap = false
)
public abstract class DisplayNameSearchMixin {
    @ModifyExpressionValue(
        method = "*",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getDisplayName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private static Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
