package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Searches where the stack name is read only to be compared with the typed text.
@Mixin(
    targets = {
        "com.buuz135.functionalstorage.inventory.ArmoryCabinetMenu",
        "com.razz.decocraft.common.containers.DecobenchScreenHandler",
        "com.razz_nature.decocraft.common.containers.DecobenchScreenHandler",
        "de.cristelknight.doapi.client.recipebook.screen.widgets.PrivateRecipeBookWidget",
        "net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase",
        "net.p3pp3rf1y.sophisticatedcore.client.gui.controls.LargeResultSelector",
        "vazkii.patchouli.client.book.BookEntry"
    },
    remap = false
)
public abstract class HoverNameSearchMixin {
    @ModifyExpressionValue(
        method = "*",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private static Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
