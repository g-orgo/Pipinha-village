package com.pipinha.society.mixin.compat;

import com.pipinha.society.shop.DiscountedOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

/** Lets a discounted Society Trading offer remember its full price, see ShopDiscounts. */
@Pseudo
@Mixin(targets = "io.github.chakyl.societytrading.trading.ShopOffer", remap = false)
public abstract class ShopOfferMixin implements DiscountedOffer {
    @Unique
    private int society$fullPrice;

    @Override
    public int society$getFullPrice() {
        return this.society$fullPrice;
    }

    @Override
    public void society$setFullPrice(int fullPrice) {
        this.society$fullPrice = fullPrice;
    }
}
