package com.pipinha.skybound.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The Portable Engine goggle tooltip passes the fuel's getHoverName() straight to a catnip
 * LangBuilder, which keeps a MutableComponent as is and then appends " xN" and a color to it.
 * In 1.21.1 that component is the item's shared item_name, so every tooltip refresh grows the
 * name of that item everywhere ("Coal x64 x64 ...") and pushes the burn time line off screen.
 * Handing the builder a private copy keeps the item name untouched and the timer readable.
 */
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity", remap = false)
public abstract class PortableEngineFuelNameMixin {

    @Redirect(
            method = "addToGoggleTooltip(Ljava/util/List;Z)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    private Component pipinha$copyFuelName(ItemStack stack) {
        return stack.getHoverName().copy();
    }
}
