package com.pipinha.curiosfix.mixin.glide;

import com.pipinha.curiosfix.glide.ShownGlider;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin implements ShownGlider {

    @Unique
    private ItemStack pipinha$glider = ItemStack.EMPTY;

    @Override
    public ItemStack pipinha$shownGlider() {
        return pipinha$glider;
    }

    @Override
    public void pipinha$showGlider(ItemStack stack) {
        pipinha$glider = stack;
    }
}
