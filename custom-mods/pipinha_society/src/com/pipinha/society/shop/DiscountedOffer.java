package com.pipinha.society.shop;

/** Implemented by the Society Trading offers: the price before the Mercantil discount, or 0 without one. */
public interface DiscountedOffer {
    int society$getFullPrice();

    void society$setFullPrice(int fullPrice);
}
