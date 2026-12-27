package com.pipinha.curiosfix.glide;

import net.minecraft.world.item.ItemStack;

/** Client players: the worn paraglider shown in the hands while gliding with it, or an empty stack. */
public interface ShownGlider {

    ItemStack pipinha$shownGlider();

    void pipinha$showGlider(ItemStack stack);
}
